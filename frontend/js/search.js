// Retrieve Search Form

const form = $("searchForm");

let appliedFilters = {};

let searchVersion = 0;

// Search Published Decisions

async function search() {

    if (!ITEM_API_AVAILABLE) {
        $("export").disabled = true;
        message("Public decision search and export are awaiting backend APIs.");
        return;
    }
    const version = ++searchVersion;

    const filters = Object.fromEntries(
        new FormData(form)
    );

    message("Searching...");

    $("export").disabled = true;

    $("results").replaceChildren();

    $("count").textContent = "Search Results";

    try {

        // Retrieve published records

        const data = await api(

            "/items" + query(filters)
        );

        // Ignore outdated search responses

        if (version !== searchVersion) {

            return;
        }

        appliedFilters = filters;

        // Additional frontend publication check

        const items = (data.items || []).filter(

            item => item.publicationState === "published"
        );

        $("count").textContent =
            "Search Results (" + items.length + ")";

        // Display Search Results

        for (const item of items) {

            const row = node("tr");

            const itemNumber = node(
                "td",
                item.officialItemNumber
            );

            const titleCell = node("td");

            const titleLink = node(
                "a",
                item.title
            );

            titleLink.href =
                "details.html?id=" +
                encodeURIComponent(item.id);

            titleCell.append(titleLink);

            const city = node(
                "td",
                item.city
            );

            const meetingDate = node(
                "td",
                item.meetingDate
            );

            const statusCell = node("td");

            statusCell.append(
                badge(item.decisionStatus)
            );

            row.append(

                itemNumber,

                titleCell,

                city,

                meetingDate,

                statusCell
            );

            $("results").append(row);
        }

        if (items.length === 0) {

            message("No published records found.");

        } else {

            message("");
        }

        $("export").disabled = false;

    } catch (error) {

        if (version === searchVersion) {

            fail(error);
        }
    }
}

// Search Button

form.addEventListener("submit", function (event) {

    event.preventDefault();

    search();
});

// Clear Search Filters

form.addEventListener("reset", function () {

    setTimeout(search, 0);
});

// Export Published Records as JSON

$("export").addEventListener("click", async function () {

    try {

        const data = await api(

            "/items/export" + query(appliedFilters)
        );

        // Do not download unexpected unpublished records

        if (!Array.isArray(data.items) ||
            data.items.some(
                item => item.publicationState !== "published"
            )) {

            throw new Error(
                "Unexpected export response. " +
                "Check the backend publication rules."
            );
        }

        const json = JSON.stringify(data, null, 2);

        const file = new Blob([json], {

            type: "application/json"
        });

        const url = URL.createObjectURL(file);

        const link = document.createElement("a");

        link.href = url;

        link.download = "city-decisions.json";

        link.click();

        setTimeout(function () {

            URL.revokeObjectURL(url);

        }, 1000);

    } catch (error) {

        fail(error);
    }
});

// Load Results When Page Opens

search();
