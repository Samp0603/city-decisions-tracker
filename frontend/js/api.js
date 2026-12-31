// API Configuration

const API_BASE_URL = "/api";

const LOGIN_URL = "login.html";

// Maximum PDF upload size (25 MiB)

const MAX_PDF_SIZE = 25 * 1024 * 1024;

// Accepted Decision Statuses

const STATUSES = [
    "scheduled",
    "recommended",
    "discussed",
    "approved",
    "not_verified"
];

// Accepted Document and Source Types

const TYPES = [
    "agenda",
    "staff_report",
    "minutes",
    "official_discussion_record",
    "official_action_record"
];

let csrf = null;
let csrfRequest = null;

// Retrieve an HTML element by ID

function $(id) {

    return document.getElementById(id);
}

// Convert API values to readable labels

function label(value) {

    return String(value ?? "")
        .replaceAll("_", " ")
        .replace(/\b\w/g, character => character.toUpperCase());
}

// Shared API Request Function

async function api(path, options = {}, retryCsrf = true) {

    const method = (options.method || "GET").toUpperCase();

    const headers = new Headers(options.headers || {});

    headers.set("Accept", "application/json");

    // Add CSRF protection to modifying requests

    if (method !== "GET" && method !== "HEAD") {

        if (!csrf) {
            if (!csrfRequest) {
                csrfRequest = api("/auth/csrf").finally(() => {
                    csrfRequest = null;
                });
            }
            csrf = await csrfRequest;
        }

        headers.set(csrf.headerName, csrf.token);
    }

    let body = options.body;

    // Convert regular request objects to JSON

    if (body && !(body instanceof FormData)) {

        headers.set("Content-Type", "application/json");

        body = JSON.stringify(body);
    }

    const response = await fetch(API_BASE_URL + path, {

        method: method,

        headers: headers,

        body: body,

        credentials: "same-origin",
        cache: "no-store"
    });

    // Detect authentication and authorization errors

    if (response.status === 401 || response.status === 403) {
        csrf = null;
    }

    // Read the backend response

    const raw = await response.text();

    let data = null;

    try {

        data = raw ? JSON.parse(raw) : null;

    } catch {

        const error = new Error(
            "The server did not return JSON (HTTP " + response.status + "). " +
            "Check the backend connection or authentication."
        );
        error.status = response.status;
        throw error;
    }

    // A CSRF rejection happens before the controller runs, so retry once only
    // for this explicit code. Never replay permission failures or HTTP 500s.
    if (retryCsrf && method !== "GET" && method !== "HEAD" &&
        response.status === 403 && data?.code === "CSRF_INVALID") {
        csrf = null;
        return api(path, options, false);
    }

    // Handle unsuccessful requests

    if (!response.ok) {

        let errorMessage =
            data?.message ||
            "Request failed. HTTP " + response.status;

        if (data?.errors) {

            errorMessage += " " +
                Object.values(data.errors).join(" ");
        }

        const error = new Error(errorMessage);

        error.status = response.status;
        error.code = data?.code;

        throw error;
    }

    return data;
}

// Display Feedback Messages

function message(text, error = false) {

    $("message").textContent = text;

    $("message").classList.toggle("error", error);
}

// Display Errors

function fail(error) {

    if (error.status === 401 && $("privateContent")) {
        $("reviewerAccess").hidden = false;
        message("Your session has ended. Sign in again before retrying.", true);
        return;
    }
    message(error.message || String(error), true);
}

// Create an HTML Element

function node(tag, text, className) {

    const element = document.createElement(tag);

    if (text != null) {

        element.textContent = text;
    }

    if (className) {

        element.className = className;
    }

    return element;
}

// Create a Dropdown Option

function option(value, text) {

    const element = document.createElement("option");

    element.value = value;

    element.textContent = text;

    return element;
}

// Create Status Labels

function badge(value) {

    const element = node(
        "span",
        label(value),
        "status"
    );

    const acceptedValues = [
        ...STATUSES,
        "draft",
        "published"
    ];

    if (acceptedValues.includes(value)) {

        element.classList.add(value);
    }

    return element;
}

// Validate External Source URLs

function safeLink(url, text) {

    try {

        const parsed = new URL(url);

        if ((parsed.protocol !== "http:" &&
            parsed.protocol !== "https:") || !parsed.hostname ||
            parsed.username || parsed.password || parsed.port === "0") {

            return null;
        }

        const link = node("a", text);

        link.href = parsed.href;

        link.target = "_blank";

        link.rel = "noopener noreferrer";

        return link;

    } catch {

        return null;
    }
}

// Convert Search Filters to Query Parameters

function query(values) {

    const params = new URLSearchParams();

    for (const [key, value] of Object.entries(values)) {

        if (String(value).trim()) {

            params.set(key, String(value).trim());
        }
    }

    const result = params.toString();

    return result ? "?" + result : "";
}

// Check Reviewer Session

async function initNav() {

    $("reviewerAccess").href = LOGIN_URL;

    try {

        const session = await api("/auth/session");

        const reviewer =
            session.authenticated &&
            session.roles?.includes("ROLE_REVIEWER");

        document.querySelectorAll("[data-private]")
            .forEach(function (element) {

                element.hidden = !reviewer;
            });

        $("logout").hidden = !session.authenticated;

        $("reviewerAccess").hidden = !!reviewer;

        return !!reviewer;

    } catch {

        return false;
    }
}

// Require Authorized Reviewer Access

async function requireReviewer() {

    const reviewer = await navReady;

    if (!reviewer) {

        message(
            "Authorized reviewer access is required. " +
            "Use Reviewer Access to sign in.",
            true
        );

        return false;
    }

    $("privateContent").hidden = false;

    return true;
}

// Retrieve and Display Extracted PDF Pages

async function showPages(container, documentId, onLoaded) {

    const requestId = Symbol();

    container.pageRequest = requestId;

    container.replaceChildren(
        node("p", "Loading extracted pages...")
    );

    try {

        const data = await api(

            "/documents/" +
            encodeURIComponent(documentId) +
            "/pages"
        );

        if (container.pageRequest !== requestId) {

            return;
        }

        if (String(data.documentId) !== String(documentId)) {
            throw new Error("Unexpected document ID in page response.");
        }

        container.replaceChildren(
            node("p", label(data.extractionState))
        );
        if (onLoaded) onLoaded(data);

        if (!data.pages?.length) {

            let text = "No extracted pages available.";

            if (data.extractionState === "manual_required") {

                text =
                    "Page text requires manual review. Inspect the original " +
                    "document and enter evidence manually.";
            }

            container.append(node("p", text));
        }

        for (const page of data.pages || []) {

            const details = node("details");

            const summary = node(
                "summary",
                "Page " + page.pageNumber
            );

            const text = node("pre", page.text);

            details.append(summary, text);

            container.append(details);
        }

    } catch (error) {

        if (container.pageRequest === requestId) {

            container.replaceChildren(
                node("p", error.message)
            );
        }
    }
}

// Clear Extracted Pages

function clearPages(container) {

    container.pageRequest = null;

    container.replaceChildren();
}

// Populate Decision Status Dropdowns

document.querySelectorAll(".statuses")
    .forEach(function (select) {

        STATUSES.forEach(function (value) {

            select.append(
                option(value, label(value))
            );
        });
    });

// Populate Document Type Dropdowns

document.querySelectorAll(".types")
    .forEach(function (select) {

        TYPES.forEach(function (value) {

            select.append(
                option(value, label(value))
            );
        });
    });

// Initialize Navigation

const navReady = initNav();

// Reviewer Logout

$("logout").addEventListener("click", async function () {

    try {

        await api("/auth/logout", {

            method: "POST"
        });

        csrf = null;

        window.location.href = "index.html";

    } catch (error) {

        fail(error);
    }
});
