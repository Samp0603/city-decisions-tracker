let uploaded = null;

// Display Upload Results

async function displayUpload(data) {

    uploaded = data;

    let status = label(data.extractionState);

    // Display Duplicate PDF Information

    if (data.duplicate) {

        status += " - Duplicate PDF content detected";
    }

    $("extraction").textContent = status;
    $("uploadIdentity").textContent = "Document #" + data.documentId + " · Meeting #" + data.meetingId;
    $("uploadIdentity").hidden = false;

    $("refresh").hidden = false;

    $("reviewLink").hidden = false;

    $("reviewLink").href =
        "review.html?meetingId=" +
        encodeURIComponent(data.meetingId) +
        "&documentId=" +
        encodeURIComponent(data.documentId);

    await showPages(

        $("pages"),

        data.documentId,
        pages => {
            if (uploaded === data) {
                data.extractionState = pages.extractionState;
                $("extraction").textContent = label(pages.extractionState) +
                    (data.duplicate ? " - Duplicate PDF content detected" : "");
            }
        }
    );
}

// Handle Document Upload

$("uploadForm").addEventListener(
    "submit",
    async function (event) {

        event.preventDefault();

        const form = event.currentTarget;

        const formData = new FormData(form);

        const file = formData.get("file");

        // Remove unnecessary whitespace

        formData.set(
            "city",
            formData.get("city").trim()
        );

        formData.set(
            "officialUrl",
            formData.get("officialUrl").trim()
        );

        for (const field of ["stableSourceId", "meetingSourceUrl"]) {
            const value = String(formData.get(field) || "").trim();
            if (value) formData.set(field, value);
            else formData.delete(field);
        }
        if (!formData.has("stableSourceId") && !formData.has("meetingSourceUrl")) {
            message("Enter a stable source ID or meeting source URL.", true);
            return;
        }
        if (formData.has("meetingSourceUrl") && !safeLink(formData.get("meetingSourceUrl"), "Meeting")) {
            message("Enter a valid official meeting source URL.", true);
            return;
        }

        // Validate City

        if (!formData.get("city")) {

            message("Please enter a city.", true);

            return;
        }

        // Validate PDF

        if (!file ||
            !file.size ||
            !file.name.toLowerCase().endsWith(".pdf")) {

            message(
                "Please select a PDF document.",
                true
            );

            return;
        }

        // Validate File Size

        if (file.size > MAX_PDF_SIZE) {

            message(
                "Maximum PDF size is 25 MiB.",
                true
            );

            return;
        }

        // Validate Official Source URL

        if (!safeLink(formData.get("officialUrl"), "Source")) {

            message(
                "Enter a valid HTTP or HTTPS URL.",
                true
            );

            return;
        }

        const buttons = form.querySelectorAll("button");

        buttons.forEach(button => button.disabled = true);

        $("refresh").hidden = true;

        $("reviewLink").hidden = true;

        clearPages($("pages"));

        uploaded = null;
        $("uploadIdentity").hidden = true;

        $("extraction").textContent = "Uploading...";

        message("Uploading document...");

        try {

            // Send Multipart FormData

            const result = await api("/documents", {

                method: "POST",

                body: formData
            });

            if (result?.success !== true || !Number.isSafeInteger(result.documentId) || result.documentId < 1 ||
                !Number.isSafeInteger(result.meetingId) || result.meetingId < 1) {
                throw new Error("Unexpected upload response. Check the API contract.");
            }
            message(result.message || "Document uploaded successfully.");

            await displayUpload(result);

        } catch (error) {

            $("extraction").textContent = "Upload failed.";

            if (error.code === "DOCUMENT_CONTENT_CONFLICT") {
                message("This official document association already has different PDF content. Existing evidence and PDF are unchanged.", true);
            } else if (error.code === "MEETING_IDENTITY_CONFLICT") {
                message("The meeting ID and source URL conflict. Verify both before retrying.", true);
            } else {
                fail(error);
            }

        } finally {

            buttons.forEach(button => button.disabled = false);
        }
    }
);

// Refresh Extraction Status

$("refresh").addEventListener(
    "click",
    async function () {

        if (!uploaded) {

            return;
        }

        const previousUpload = uploaded;

        $("refresh").disabled = true;

        try {

            await displayUpload(previousUpload);

        } catch (error) {

            if (uploaded === previousUpload) {

                fail(error);
            }

        } finally {

            $("refresh").disabled = false;
        }
    }
);

// Clear Upload Form

$("uploadForm").addEventListener(
    "reset",
    function () {

        uploaded = null;
        $("uploadIdentity").hidden = true;

        $("extraction").textContent =
            "No document uploaded.";

        $("refresh").hidden = true;

        $("reviewLink").hidden = true;

        clearPages($("pages"));

        message("");
    }
);

// Check Reviewer Access

requireReviewer();
