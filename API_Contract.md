# Backend and Database Integration Guide

## Project: Computer Basics Class Recap

This guide outlines the data fields, result values,
API endpoints and JSON structures already implemented
in the front-end JavaScript.

## Michael - Database

### Required Data Fields

| Field | Data Type | Example |
| --- | --- | --- |
| classDate | Date | 2026-12-04 |
| learnerId | Integer | 1-10 |
| result | String | independent |

### Result Values

Use the following exact values:

- independent
- with_help
- skipped

### Database Responsibilities

- Design the database structure.
- Store the class date and learner results.
- Assign a unique ID to each saved recap.
- Calculate the total count for each result category.
- Support retrieving the latest saved recap.
- Coordinate the database connection with Edward.

## Edward - Backend API

### API Endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /api/recaps | Save a recap |
| GET | /api/recaps/latest | Retrieve the latest recap |

### POST Request

The front end sends the class date and an array
containing all 10 learner results.

Example JSON:

```json
{
    "classDate": "2026-12-04",
    "results": [
        {"learnerId": 1, "result": "independent"},
        {"learnerId": 2, "result": "independent"},
        {"learnerId": 3, "result": "independent"},
        {"learnerId": 4, "result": "independent"},
        {"learnerId": 5, "result": "independent"},
        {"learnerId": 6, "result": "with_help"},
        {"learnerId": 7, "result": "with_help"},
        {"learnerId": 8, "result": "with_help"},
        {"learnerId": 9, "result": "skipped"},
        {"learnerId": 10, "result": "skipped"}
    ]
}
```

### POST Response

After successfully saving the recap, return:

```json
{
    "success": true,
    "recapId": 1,
    "totals": {
        "independent": 5,
        "withHelp": 3,
        "skipped": 2
    }
}
```

### GET Response

When retrieving the latest recap, return:

```json
{
    "recapId": 1,
    "classDate": "2026-12-04",
    "results": [
        {"learnerId": 1, "result": "independent"},
        {"learnerId": 2, "result": "independent"},
        {"learnerId": 3, "result": "independent"},
        {"learnerId": 4, "result": "independent"},
        {"learnerId": 5, "result": "independent"},
        {"learnerId": 6, "result": "with_help"},
        {"learnerId": 7, "result": "with_help"},
        {"learnerId": 8, "result": "with_help"},
        {"learnerId": 9, "result": "skipped"},
        {"learnerId": 10, "result": "skipped"}
    ],
    "totals": {
        "independent": 5,
        "withHelp": 3,
        "skipped": 2
    }
}
```

### Important Naming Conventions

- with_help is the individual learner result value.
- withHelp is the calculated total field.
- Use the exact field names and capitalization.
- Return HTTP 404 if no saved recap exists.
- Return an appropriate HTTP error if a request fails.

### Backend Responsibilities

- Set up the Node.js backend.
- Create the API endpoints.
- Connect the API to Michael's database.
- Validate incoming requests.
- Return saved results and calculated totals.
- Serve the front-end files from the public folder.
- Provide instructions for running the server locally.

## Sam - Front End

- Build the instructor form.
- Collect and validate learner results.
- Send JSON data using the Fetch API.
- Display the totals returned by the API.
- Restore saved results when the page refreshes.
- Test the form with a first-time user.

## Front-End Testing Mode

The front end currently uses localStorage for
independent testing.

In public/script.js:

    const useAPI = false;

Once the backend is ready, change this to:

    const useAPI = true;

Run the application through the Node.js server
when testing the backend integration.

## GitHub Collaboration

- Sam: frontend branch
- Edward: backend branch
- Michael: database branch

Each team member should work on their own branch,
commit their changes and create a pull request
before merging into main.

## Week 1 Goal

- Agree on the data model and API structure.
- Develop the front end, backend and database.
- Connect the instructor form to the API.
- Test communication between components.

## Week 2 Goal

- Test saving and retrieving database records.
- Verify the three calculated totals.
- Test persistence after refreshing the page.
- Complete user testing.
- Prepare the final demonstration.

## Acceptance Test

Enter 10 fictional learner results:

- 5 Independent
- 3 With help
- 2 Skipped

Save the recap and refresh the page.

The saved results and totals must remain available.