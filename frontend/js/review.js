// Retrieve Forms

const itemForm = $("itemForm");

const evidenceForm = $("evidenceForm");

// Store Current Reviewer Data

let documents = [];

let current = null;

let editingEvidence = null;

let busy = false;

// Retrieve URL Parameters

const params = new URLSearchParams(
    window.location.search
);

// Get Selected Meeting

function selectedMeeting() {

    return String($("meeting").value);
}

// Disable Controls During Requests

function lock(value) {

    busy = value;

    $("saveItem").disabled = value;

    $("publish").disabled =
        value ||
        !current ||
        current.publicationState === "published";

    $("evidenceFields").disabled =
        value || !current;

    $("itemSelect").disabled = value;

    $("newItem").disabled = value;

    $("meeting").disabled =
        !!current || value;

    for (const field of itemForm.elements) {

        if (field.name && field.name !== "meetingId") {

            field.disabled = value;
        }
    }
}

// Display Selected Document Source

function updateSource() {

    const selectedDocument = documents.find(
        function (document) {

            return String(document.id) ===
                $("documentSelect").value;
        }
    );

    const link = safeLink(

        selectedDocument?.officialUrl,

        "Open Original Source"
    );

    $("original").hidden = !link;

    if (link) {

        $("original").href = link.href;

    } else {

        $("original").removeAttribute("href");
    }

    evidenceForm.elements.sourceType.value =
        selectedDocument?.documentType || "";
}

// Reset Evidence Form

function resetEvidence() {

    editingEvidence = null;

    evidenceForm.reset();

    $("saveEvidence").textContent =
        "Add Evidence";

    clearPages($("pages"));

    updateSource();
}

// Filter Documents by Meeting

function refreshSources() {

    $("documentSelect").replaceChildren(

        option("", "Select Source Document")
    );

    // Cross-meeting sources are allowed; show provenance for reviewer verification.
    const meetingDocuments = documents;

    for (const document of meetingDocuments) {

        $("documentSelect").append(

            option(

                document.id,

                "Meeting #" + document.meetingId + " - " +
                (document.city ? document.city + " " : "") +
                (document.meetingDate ? document.meetingDate + " - " : "") +
                label(document.documentType) + " - " + document.officialUrl
            )
        );
    }

    updateSource();
}

// Display Supporting Evidence

function renderEvidence() {

    const list = $("evidenceList");

    list.replaceChildren();

    const evidence = current?.evidence || [];

    for (const item of evidence) {

        const article = node("article");

        const title = node(

            "strong",

            label(item.sourceType) +
            " - " +
            item.pageOrSection
        );

        const excerpt = node(
            "p",
            item.excerpt
        );

        article.append(title, excerpt);

        const source = safeLink(

            item.officialUrl,

            "Official Source"
        );

        if (source) {

            article.append(source);
        }

        const actions = node(
            "div",
            null,
            "actions"
        );

        // Edit Evidence Button

        const edit = node(

            "button",

            "Edit",

            "secondary"
        );

        edit.type = "button";

        edit.addEventListener("click", function () {

            if (busy) {

                return;
            }

            editingEvidence = item.id;

            clearPages($("pages"));

            evidenceForm.elements.documentId.value =
                item.documentId;

            evidenceForm.elements.pageOrSection.value =
                item.pageOrSection;

            evidenceForm.elements.excerpt.value =
                item.excerpt;

            updateSource();

            evidenceForm.elements.sourceType.value =
                item.sourceType;

            $("saveEvidence").textContent =
                "Update Evidence";
        });

        // Remove Evidence Button

        const remove = node(

            "button",

            "Remove",

            "secondary"
        );

        remove.type = "button";

        remove.addEventListener("click", function () {

            if (busy) {

                return;
            }

            const confirmed = confirm(
                "Remove this evidence?"
            );

            if (!confirmed) {

                return;
            }

            run(async function () {

                await api(

                    "/reviewer/items/" +
                    current.id +
                    "/evidence/" +
                    item.id,

                    {
                        method: "DELETE"
                    }
                );

                await loadItem(current.id);

                await loadItems();

                message(
                    "Evidence removed. Review the decision " +
                    "status before publishing."
                );
            });
        });

        actions.append(edit, remove);

        article.append(actions);

        list.append(article);
    }

    if (evidence.length === 0) {

        list.append(

            node(
                "p",
                "No evidence added.",
                "muted"
            )
        );
    }
}

// Display Selected Item

function displayItem(item) {

    current = item;

    itemForm.reset();

    if (item) {

        const fields = [

            "meetingId",
            "officialItemNumber",
            "title",
            "topic",
            "decisionStatus",
            "decisionSummary",
            "residentGuidanceUrl"
        ];

        for (const field of fields) {

            itemForm.elements[field].value =
                item[field] ?? "";
        }

        $("itemSelect").value = String(item.id);

    } else {

        $("meeting").value =
            params.get("meetingId") || "";

        itemForm.elements.decisionStatus.value =
            "not_verified";

        $("itemSelect").value = "";
    }

    // Display Publication Status

    const status = badge(

        item?.publicationState || "draft"
    );

    status.id = "state";

    $("state").replaceWith(status);

    refreshSources();

    resetEvidence();

    // Select Recently Uploaded Document

    if (!item && params.get("documentId")) {

        $("documentSelect").value =
            params.get("documentId");

        updateSource();
    }

    renderEvidence();

    lock(busy);
}

// Retrieve a Single Item

async function loadItem(id) {

    const item = await api(

        "/reviewer/items/" +
        encodeURIComponent(id)
    );

    displayItem(item);
}

// Retrieve Existing Items

async function loadItems() {

    const data = await api("/reviewer/items");

    $("itemSelect").replaceChildren(

        option("", "New Draft")
    );

    for (const item of data.items || []) {

        $("itemSelect").append(

            option(

                item.id,

                item.title +
                " - " +
                label(item.publicationState)
            )
        );
    }

    if (current) {

        $("itemSelect").value =
            String(current.id);
    }
}

// Handle API Operations

async function run(action) {

    if (busy) {

        return;
    }

    lock(true);

    try {

        await action();

    } catch (error) {

        fail(error);

    } finally {

        lock(false);
    }
}

// Retrieve Item Form Values

function payload() {

    return {

        meetingId:
            Number($("meeting").value),

        officialItemNumber:
            itemForm.elements.officialItemNumber.value.trim(),

        title:
            itemForm.elements.title.value.trim(),

        topic:
            itemForm.elements.topic.value.trim(),

        decisionStatus:
            itemForm.elements.decisionStatus.value,

        decisionSummary:
            itemForm.elements.decisionSummary.value.trim()
            || null,

        residentGuidanceUrl:
            itemForm.elements.residentGuidanceUrl.value.trim()
            || null
    };
}

// Validate Item Information

function validateItem(data) {

    if (!data.meetingId) {

        throw new Error(
            "Select a meeting before creating a draft."
        );
    }

    if (!data.officialItemNumber ||
        !data.title ||
        !data.topic) {

        throw new Error(
            "Item number, title and topic are required."
        );
    }

    if (!STATUSES.includes(data.decisionStatus)) {

        throw new Error(
            "Select a valid decision status."
        );
    }

    if (!current &&
        data.decisionStatus !== "not_verified") {

        throw new Error(

            "Create the draft as Not Verified first, " +
            "then add qualifying evidence."
        );
    }

    if (data.residentGuidanceUrl &&
        !safeLink(data.residentGuidanceUrl, "Guidance")) {

        throw new Error(
            "Enter a valid resident guidance URL."
        );
    }

// Validate Decision Summary Length

    if (data.decisionSummary &&
        data.decisionSummary.length > 2000) {

        throw new Error(
            "Decision summary cannot exceed 2000 characters."
        );
    }
}

// Create or Update an Item

async function saveItem(data) {

    validateItem(data);

    let path = "/reviewer/items";

    let method = "POST";

    if (current) {

        path += "/" + current.id;

        method = "PUT";
    }

    const result = await api(path, {

        method: method,

        body: data
    });

    await loadItem(result.id);

    await loadItems();
}

// Change Meeting

$("meeting").addEventListener(
    "change",
    function () {

        refreshSources();

        resetEvidence();
    }
);

// Change Evidence Document

$("documentSelect").addEventListener(
    "change",
    function () {

        clearPages($("pages"));

        updateSource();
    }
);

// Inspect Extracted PDF Pages

$("inspect").addEventListener(
    "click",
    function () {

        const documentId =
            $("documentSelect").value;

        if (documentId) {

            showPages(
                $("pages"),
                documentId
            );

        } else {

            message(
                "Select a source document first.",
                true
            );
        }
    }
);

// Clear Evidence Form

$("cancelEvidence").addEventListener(
    "click",
    resetEvidence
);

// Create New Draft

$("newItem").addEventListener(
    "click",
    function () {

        if (busy) {

            return;
        }

        displayItem(null);

        message("");
    }
);

// Select Existing Item

$("itemSelect").addEventListener(
    "change",
    function () {

        const itemId = $("itemSelect").value;

        run(async function () {

            if (itemId) {

                await loadItem(itemId);

            } else {

                displayItem(null);
            }

            message("");
        });
    }
);

// Save Draft or Item Changes

itemForm.addEventListener(
    "submit",
    function (event) {

        event.preventDefault();

        if (busy) {

            return;
        }

        const data = payload();

        run(async function () {

            await saveItem(data);

            message("Item saved successfully.");
        });
    }
);

// Add or Update Evidence

evidenceForm.addEventListener(
    "submit",
    function (event) {

        event.preventDefault();

        if (!current || busy) {

            return;
        }

        const data = Object.fromEntries(

            new FormData(evidenceForm)
        );

        data.documentId = Number(
            data.documentId
        );

        data.pageOrSection =
            data.pageOrSection.trim();

        data.excerpt =
            data.excerpt.trim();

// Validate Numeric Page References

const pageReference = data.pageOrSection.match(
    /^(?:page\s+)?(-?\d+(?:\.\d+)?)$/i
);

if (pageReference) {

    const pageNumber = Number(pageReference[1]);

    if (!Number.isSafeInteger(pageNumber) ||
        pageNumber < 1) {

        message(
            "Page numbers must be positive whole numbers.",
            true
        );

        return;
    }
}
        // Validate Evidence Information

        if (!data.documentId ||
            !data.pageOrSection ||
            !data.excerpt ||
            !TYPES.includes(data.sourceType)) {

            message(
                "Complete all required evidence fields.",
                true
            );

            return;
        }

        const selectedDocument = documents.find(

            document =>
                String(document.id) === String(data.documentId)
        );

        // Cross-meeting evidence is permitted; the association must exist.
        if (!selectedDocument) {
            message("Select an existing evidence document.", true);
            return;
        }

        run(async function () {

            let path =

                "/reviewer/items/" +
                current.id +
                "/evidence";

            let method = "POST";

            // Update Existing Evidence

            if (editingEvidence) {

                path += "/" + editingEvidence;

                method = "PUT";
            }

            await api(path, {

                method: method,

                body: data
            });

            await loadItem(current.id);

            await loadItems();

            message("Evidence saved successfully.");
        });
    }
);

// Publish Item

$("publish").addEventListener(
    "click",
    function () {

        if (busy || !current) {

            return;
        }

        if (!itemForm.reportValidity()) {

            return;
        }

        if (editingEvidence ||
            evidenceForm.elements.excerpt.value.trim() ||
            evidenceForm.elements.pageOrSection.value.trim()) {

            message(
                "Save or clear the current evidence form " +
                "before publishing.",
                true
            );

            return;
        }

        const confirmed = confirm(
            "Publish this decision record?"
        );

        if (!confirmed) {

            return;
        }

        const data = payload();

        run(async function () {

            // Save Current Item Information

            await saveItem(data);

            // Publish Using the Backend

            await api(

                "/reviewer/items/" +
                current.id +
                "/publish",

                {
                    method: "POST"
                }
            );

            await loadItem(current.id);

            await loadItems();

            message("Item published successfully.");
        });
    }
);

// Initialize Review Screen

async function start() {

    const authorized = await requireReviewer();

    if (!authorized) {

        return;
    }

    if (!ITEM_API_AVAILABLE) {
        $("documentPreview").hidden = false;
        const input = $("previewDocumentId");
        const retrieve = () => {
            const id = input.valueAsNumber;
            if (Number.isSafeInteger(id) && id > 0) showPages($("previewPages"), id);
        };
        $("documentPreviewForm").addEventListener("submit", event => {
            event.preventDefault();
            retrieve();
        });
        input.value = params.get("documentId") || "";
        retrieve();
        return;
    }
    $("itemWorkflow").hidden = false;

    await run(async function () {

        // Retrieve Uploaded Documents

        const data = await api("/documents");

        documents = data.documents || [];

        // Identify Available Meetings

        const meetings = new Map();

        for (const document of documents) {

            if (!meetings.has(document.meetingId)) {

                meetings.set(

                    document.meetingId,

                    document
                );
            }
        }

        // Populate Meeting Dropdown

        $("meeting").replaceChildren(

            option("", "Select Meeting")
        );

        for (const [id, document] of meetings) {

            let description =

                "Meeting #" +
                id +
                " - " +
                label(document.documentType);

            if (document.city && document.meetingDate) {

                description =

                    document.city +
                    " - " +
                    document.meetingDate;
            }

            $("meeting").append(

                option(id, description)
            );
        }

        await loadItems();

        displayItem(null);

        // Open Existing Item from URL

        if (params.get("id")) {

            await loadItem(params.get("id"));
        }

        if (documents.length === 0) {

            message(

                "Upload an official PDF before " +
                "creating a draft."
            );
        }
    });
}

// Run When Page Loads

start();
