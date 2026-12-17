// Retrieve Published Item Details

async function load() {
    if (!ITEM_API_AVAILABLE) {
        message("Published decision details are awaiting the backend API.");
        return;
    }

    try {

        // Get Item ID from URL

        const params = new URLSearchParams(
            window.location.search
        );

        const id = params.get("id");

        if (!id) {

            throw new Error(
                "No item selected."
            );
        }

        message("Loading item...");


        // Retrieve Published Item

        const item = await api(
            "/items/" +
            encodeURIComponent(id)
        );


        // Check Publication State

        if (item.publicationState !== "published") {

            throw new Error(
                "This record is not published."
            );
        }


        // Display Item Title

        $("itemTitle").textContent =
            item.title;


        // Display Meeting and Item Information

        $("metadata").textContent = [

            item.city,

            "Item # " + item.officialItemNumber,

            item.meetingDate,

            item.topic

        ].join(" | ");


        // Display Decision Status

        $("decision").replaceChildren(

            badge(item.decisionStatus)
        );


        // Display Decision Summary

        $("decisionSummary").textContent =
            item.decisionSummary ||
            "No decision summary provided.";


        // Track Unique Source URLs

        const sources = new Set();


        // Display Supporting Evidence

        for (const evidence of item.evidence || []) {

            const row = node("tr");

            const sourceCell = node("td");

            const sourceLink = safeLink(

                evidence.officialUrl,

                label(evidence.sourceType)
            );

            if (sourceLink) {

                sourceCell.append(sourceLink);

            } else {

                sourceCell.textContent =
                    label(evidence.sourceType);
            }

            row.append(

                sourceCell,

                node(
                    "td",
                    evidence.pageOrSection
                ),

                node(
                    "td",
                    evidence.excerpt
                )
            );

            $("evidence").append(row);


            // Display Unique Official Source Links

            if (!sources.has(evidence.officialUrl)) {

                const link = safeLink(

                    evidence.officialUrl,

                    label(evidence.sourceType) +
                    " - Official Document"
                );

                if (link) {

                    const listItem = node("li");

                    listItem.append(link);

                    $("sources").append(listItem);

                    sources.add(
                        evidence.officialUrl
                    );
                }
            }
        }


        // Handle Missing Evidence

        if (!item.evidence?.length) {

            const row = node("tr");

            const cell = node(
                "td",
                "No evidence listed."
            );

            cell.colSpan = 3;

            row.append(cell);

            $("evidence").append(row);
        }


        // Handle Missing Source Links

        if (sources.size === 0) {

            $("sources").append(

                node(
                    "li",
                    "No official source links available."
                )
            );
        }


        // Display Separate Resident Guidance

        const guidance = safeLink(

            item.residentGuidanceUrl,

            "Official Resident Guidance"
        );

        if (guidance) {

            $("guidance").append(guidance);

        } else {

            $("guidance").append(

                node(
                    "p",
                    "No resident guidance provided."
                )
            );
        }


        // Display Completed Record

        $("detail").hidden = false;

        message("");

    } catch (error) {

        fail(error);
    }
}


// Load Item When Page Opens

load();
