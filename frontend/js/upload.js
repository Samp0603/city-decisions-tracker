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

    $("refresh").hidden = false;

    $("reviewLink").hidden = false;

    $("reviewLink").href =
        "review.html?meetingId=" +
        encodeURIComponent(data.meetingId) +
        "&documentId=" +
        encodeURIComponent(data.documentId);

    await showPages(

        $("pages"),

        data.documentId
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

        $("extraction").textContent = "Uploading...";

        message("Uploading document...");

        try {

            // Send Multipart FormData

            const result = await api("/documents", {

                method: "POST",

                body: formData
            });

            message(

                result.message ||
                "Document uploaded successfully."
            );

            await displayUpload(result);

        } catch (error) {

            $("extraction").textContent = "Upload failed.";

            fail(error);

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

            const data = await api(

                "/documents/" +
                encodeURIComponent(previousUpload.documentId)
            );

            if (uploaded !== previousUpload) {

                return;
            }

            await displayUpload({

                ...previousUpload,

                extractionState: data.extractionState
            });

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