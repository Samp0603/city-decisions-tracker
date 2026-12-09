
# City Decisions Tracker — API Contract (Proposed)

Frontend (Sam) | Backend (Edward) | Database (Michael)

## 1. Purpose and Scope

This document defines the proposed API endpoints, data structures,
accepted values, request and response formats, validation rules,
and authentication requirements for the City Decisions Tracker.

The purpose of this contract is to establish a consistent
communication standard between the frontend, backend and
database before integration.

The application supports:

- Official PDF document uploads.
- Document metadata collection.
- PDF text extraction by page.
- Duplicate document detection.
- Decision record creation and editing.
- Multiple evidence sources per decision.
- Manual evidence entry.
- Draft and publication management.
- Public search and filtering.
- Published decision details.
- Official source links.
- Separate resident guidance links.
- JSON export.
- Private reviewer authentication.

## 2. Environment and Configuration

| Configuration | Specification |
| --- | --- |
| Frontend (Sam) | HTML, CSS, JavaScript |
| Backend (Edward) | Spring Boot, Java 21 |
| Database (Michael) | PostgreSQL 17.12 |
| Database Name | city_decisions_tracker |
| Backend Server | http://localhost:8080 |
| API Base URL | http://localhost:8080/api |
| Database Server | localhost:5432 |
| Communication | REST API |
| Data Format | JSON |
| File Upload | multipart/form-data |
| Authentication | Spring Security, session-based |
| Frontend Hosting | Spring Boot static resources |
| Date Format | YYYY-MM-DD |
| Maximum PDF Size | 25 MB |

## 3. System Architecture

Frontend — Sam
- HTML
- CSS
- JavaScript
- Fetch API
- FormData
- JSON

Communication: HTTP / REST API

Backend — Edward
- Spring Boot
- Java 21
- Spring Security
- REST Controllers
- Business Logic
- PDF Processing
- SHA-256 Duplicate Detection
- Spring Data JPA

Communication: JDBC

Database — Michael
- PostgreSQL
- Meeting
- Item
- Document
- Evidence

The frontend communicates with the backend through REST API
requests. The frontend does not connect directly to PostgreSQL.

## 4. Team Responsibilities

### Sam — Frontend

- Develop the document upload screen.
- Develop the review and publish screen.
- Develop the public search screen.
- Develop the item detail screen.
- Implement form validation and error handling.
- Connect frontend functionality to the REST API.
- Conduct first-time user and workflow testing.

### Edward — Backend

- Develop the Spring Boot application.
- Implement REST API endpoints.
- Implement reviewer authentication and authorization.
- Process uploaded PDF documents.
- Extract PDF text by page.
- Generate SHA-256 file hashes.
- Implement duplicate detection.
- Enforce decision status and publication rules.
- Connect the backend to PostgreSQL.
- Complete backend integration and staging deployment.

### Michael — Database

- Develop the PostgreSQL database.
- Create database schemas and migrations.
- Establish entity relationships.
- Enforce uniqueness and data constraints.
- Develop search queries.
- Support database integration testing.

## 5. Data Model

### Meeting

| Field | Type | Requirement |
| --- | --- | --- |
| id | Long | Backend generated |
| city | String | Required |
| meetingDate | Date | Required |
| stableSourceId | String | Optional |

### Item

| Field | Type | Requirement |
| --- | --- | --- |
| id | Long | Backend generated |
| meetingId | Long | Required |
| officialItemNumber | String | Required |
| title | String | Required |
| topic | String | Required |
| decisionStatus | Enum | Required |
| publicationState | Enum | Backend controlled |
| residentGuidanceUrl | String | Optional |

### Document

| Field | Type | Requirement |
| --- | --- | --- |
| id | Long | Backend generated |
| meetingId | Long | Required |
| officialUrl | String | Required |
| documentType | Enum | Required |
| fileHash | String (64 characters) | Backend generated |
| extractionState | Enum | Backend controlled |

### Evidence

| Field | Type | Requirement |
| --- | --- | --- |
| id | Long | Backend generated |
| itemId | Long | Required |
| documentId | Long | Required |
| pageOrSection | String | Required |
| excerpt | String | Required |
| sourceType | Enum | Required |

### Entity Relationships

| Relationship | Type |
| --- | --- |
| Meeting to Item | One-to-many |
| Meeting to Document | One-to-many |
| Item to Evidence | One-to-many |
| Document to Evidence | One-to-many |

For the initial sprint, each document is associated with
one meeting using meetingId.

The backend should find or create the associated meeting
when a document is uploaded.

Extracted PDF text must be stored or otherwise made available
by page.

Each agenda item must be unique within its meeting using
meetingId and officialItemNumber.

Multiple evidence records may be associated with one item.

## 6. Accepted Values (Enums)

Use the exact values and capitalization listed below.

### documentType

- agenda
- staff_report
- minutes
- official_discussion_record
- official_action_record

### decisionStatus

- scheduled
- recommended
- discussed
- approved
- not_verified

### publicationState

- draft
- published

### extractionState

- pending
- extracted
- manual_required

### sourceType

- agenda
- staff_report
- minutes
- official_discussion_record
- official_action_record

### Default Values

- decisionStatus: not_verified
- publicationState: draft
- extractionState: pending

The frontend may display user-friendly labels while
sending the exact enum values to the backend.

## 7. API Endpoints

All endpoints below are relative to the API base URL:

http://localhost:8080/api

### Private Reviewer — Document Management

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /documents | Upload PDF document |
| GET | /documents | Retrieve uploaded documents |
| GET | /documents/{id} | Retrieve document information |
| GET | /documents/{id}/pages | Retrieve extracted PDF text by page |

### Private Reviewer — Item Management

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /reviewer/items | Retrieve records for review |
| POST | /reviewer/items | Create draft item |
| GET | /reviewer/items/{id} | Retrieve individual item |
| PUT | /reviewer/items/{id} | Update item |
| POST | /reviewer/items/{id}/publish | Publish item |

### Private Reviewer — Evidence Management

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /reviewer/items/{id}/evidence | Add evidence |
| PUT | /reviewer/items/{id}/evidence/{evidenceId} | Update evidence |
| DELETE | /reviewer/items/{id}/evidence/{evidenceId} | Remove evidence |

### Public Endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /items | Search published records |
| GET | /items/{id} | Retrieve published item details |
| GET | /items/export | Export published records as JSON |

### Authentication Endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /auth/login | Establish reviewer session |
| POST | /auth/logout | End reviewer session |
| GET | /auth/session | Check authentication status |
| GET | /auth/csrf | Retrieve CSRF token |

All document and reviewer endpoints require authorized
reviewer access.

Public endpoints must only expose published records.

## 8. Document Upload

Endpoint:

POST /api/documents

Content-Type:

multipart/form-data

### Request Fields

| Field | Type | Requirement |
| --- | --- | --- |
| city | String | Required |
| meetingDate | Date | Required |
| officialUrl | String | Required |
| documentType | Enum | Required |
| file | PDF | Required |
| stableSourceId | String | Optional |

### Example FormData Values

    city: Dublin
    meetingDate: 2026-12-01
    officialUrl: https://example.com/agenda.pdf
    documentType: agenda
    file: agenda.pdf

### Successful Upload Response — HTTP 201

```json
{
    "success": true,
    "documentId": 1,
    "meetingId": 1,
    "extractionState": "extracted",
    "duplicate": false,
    "message": "Document uploaded successfully."
}
```

### Duplicate Upload Response — HTTP 200

```json
{
    "success": true,
    "documentId": 1,
    "meetingId": 1,
    "extractionState": "extracted",
    "duplicate": true,
    "message": "Existing document reused."
}
```

The backend must detect repeated uploads using SHA-256
and reuse existing stored content.

Repeated uploads must not create duplicate agenda items.

If an identical file is submitted with conflicting meeting
metadata, the backend should return a conflict response
rather than silently associate it with an incorrect meeting.

### Extraction Failure Response — HTTP 201

```json
{
    "success": true,
    "documentId": 2,
    "meetingId": 1,
    "extractionState": "manual_required",
    "duplicate": false,
    "message": "Manual evidence entry is required."
}
```

If PDF extraction fails, the uploaded document remains
available for manual evidence entry.

OCR and automated web crawling are outside the project scope.

## 9. Document Information and PDF Extraction

### Retrieve Uploaded Documents

GET /api/documents

Optional query parameter:

    meetingId

Example response:

```json
{
    "totalResults": 1,
    "documents": [
        {
            "id": 1,
            "meetingId": 1,
            "officialUrl": "https://example.com/agenda.pdf",
            "documentType": "agenda",
            "extractionState": "extracted"
        }
    ]
}
```

### Retrieve Document Information

GET /api/documents/1

Example response:

```json
{
    "id": 1,
    "meetingId": 1,
    "officialUrl": "https://example.com/agenda.pdf",
    "documentType": "agenda",
    "extractionState": "extracted"
}
```

### Retrieve Extracted PDF Text

GET /api/documents/1/pages

Example response:

```json
{
    "documentId": 1,
    "extractionState": "extracted",
    "pages": [
        {
            "pageNumber": 1,
            "text": "Extracted text from page 1."
        },
        {
            "pageNumber": 2,
            "text": "Extracted text from page 2."
        }
    ]
}
```

### Manual Evidence Required

```json
{
    "documentId": 1,
    "extractionState": "manual_required",
    "pages": []
}
```

### Extraction Pending

```json
{
    "documentId": 1,
    "extractionState": "pending",
    "pages": []
}
```

The frontend will display the extraction status and
allow reviewers to inspect extracted text by page.

When extraction is pending, the frontend may retrieve
the document information again to check its status.

## 10. Item Creation and Updates

### Create Draft Item

POST /api/reviewer/items

### Update Item

PUT /api/reviewer/items/1

### JSON Request

```json
{
    "meetingId": 1,
    "officialItemNumber": "5.1",
    "title": "Winter Storm Preparation",
    "topic": "Emergency Preparedness",
    "decisionStatus": "not_verified",
    "residentGuidanceUrl": null
}
```

### JSON Response

```json
{
    "id": 1,
    "meetingId": 1,
    "city": "Dublin",
    "meetingDate": "2026-12-01",
    "officialItemNumber": "5.1",
    "title": "Winter Storm Preparation",
    "topic": "Emergency Preparedness",
    "decisionStatus": "not_verified",
    "publicationState": "draft",
    "residentGuidanceUrl": null,
    "evidence": []
}
```

Creating an item returns HTTP 201.

Updating an item returns HTTP 200.

New items must be created as drafts by default.

The publicationState field is controlled by the backend.

An item cannot be published through the general update
endpoint.

A proposed approach for this sprint is to return a published
item to draft when its decision information or evidence is
edited, requiring the reviewer to publish it again.

The backend must reject unsupported decision statuses.

## 11. Retrieve Items for Review

GET /api/reviewer/items

Optional query parameters:

- publicationState
- meetingId

Example response:

```json
{
    "totalResults": 1,
    "items": [
        {
            "id": 1,
            "meetingId": 1,
            "city": "Dublin",
            "meetingDate": "2026-12-01",
            "officialItemNumber": "5.1",
            "title": "Winter Storm Preparation",
            "topic": "Emergency Preparedness",
            "decisionStatus": "not_verified",
            "publicationState": "draft"
        }
    ]
}
```

### Retrieve Individual Item

GET /api/reviewer/items/1

The response must include all item information,
meeting information, resident guidance and linked evidence.

Use the complete item response structure defined in
Sections 10 and 15.

## 12. Evidence Management

### Add Evidence

POST /api/reviewer/items/1/evidence

### Update Evidence

PUT /api/reviewer/items/1/evidence/1

### JSON Request

```json
{
    "documentId": 1,
    "pageOrSection": "Page 3",
    "excerpt": "Relevant excerpt from the official document.",
    "sourceType": "agenda"
}
```

### JSON Response

```json
{
    "id": 1,
    "itemId": 1,
    "documentId": 1,
    "officialUrl": "https://example.com/agenda.pdf",
    "pageOrSection": "Page 3",
    "excerpt": "Relevant excerpt from the official document.",
    "sourceType": "agenda"
}
```

Adding evidence returns HTTP 201.

Updating evidence returns HTTP 200.

The officialUrl must be obtained from the associated
Document record and included in the evidence response.

### Remove Evidence

DELETE /api/reviewer/items/1/evidence/1

Example response — HTTP 200:

```json
{
    "success": true,
    "message": "Evidence removed successfully."
}
```

Each item may contain multiple evidence records.

Reviewers must be able to:

- Add evidence.
- Edit evidence.
- Remove evidence.
- Inspect excerpts against original documents.
- Enter evidence manually when extraction fails.
- Open official source URLs.

Evidence changes must not leave an unsupported
decision status in a published record.

Resident guidance must remain separate from
evidence supporting a decision.

## 13. Decision Status Rules

| Status | Required Supporting Evidence |
| --- | --- |
| scheduled | Official meeting agenda |
| recommended | Official staff report |
| discussed | Official record of discussion |
| approved | Official action record documenting approval |
| not_verified | Outcome unknown or not confirmed |

### Backend Enforcement

- An agenda alone cannot establish approval.
- A staff report alone cannot establish approval.
- Approved requires an official action record, such as
  meeting minutes documenting the approval or vote.
- Selecting a sourceType alone is insufficient.
  The reviewer must verify that the evidence supports
  the actual decision.
- Decision status must be validated when creating,
  updating and publishing records.
- Evidence changes must trigger revalidation where
  applicable.
- The backend must reject unsupported decision statuses.
- AI must never determine decision status or publish records.
- Publication requires a human reviewer.

### Insufficient Evidence Response — HTTP 400

```json
{
    "success": false,
    "status": 400,
    "code": "INSUFFICIENT_EVIDENCE",
    "message": "Approval requires an official action record documenting approval.",
    "errors": {
        "decisionStatus": "Qualifying evidence is required."
    }
}
```

## 14. Publish Item

POST /api/reviewer/items/1/publish

No JSON request body is required.

The backend must validate the item information,
supporting evidence and reviewer authorization
before publishing.

### Successful Response — HTTP 200

```json
{
    "success": true,
    "itemId": 1,
    "publicationState": "published",
    "message": "Item published successfully."
}
```

If validation fails, the item must remain unpublished
and the API must return the appropriate error response.

A verified record may have a not_verified decision status
when the available official evidence does not establish
the outcome.

Published does not automatically mean Approved.

## 15. Public Item Details

GET /api/items/1

Example response:

```json
{
    "id": 1,
    "meetingId": 1,
    "city": "Dublin",
    "meetingDate": "2026-12-01",
    "officialItemNumber": "5.1",
    "title": "Winter Storm Preparation",
    "topic": "Emergency Preparedness",
    "decisionStatus": "not_verified",
    "publicationState": "published",
    "residentGuidanceUrl": null,
    "evidence": [
        {
            "id": 1,
            "documentId": 1,
            "officialUrl": "https://example.com/agenda.pdf",
            "pageOrSection": "Page 3",
            "excerpt": "Relevant excerpt from the official document.",
            "sourceType": "agenda"
        }
    ]
}
```

The public item detail screen will display:

- City.
- Meeting date.
- Official item number.
- Item title.
- Topic.
- Decision status.
- Evidence excerpts.
- Page or section references.
- Official source links.
- Separate resident guidance link, when available.

Draft items must not be accessible through this endpoint.

Return HTTP 404 for nonexistent or unpublished items.

## 16. Public Search

GET /api/items

### Search Parameters

| Parameter | Type | Purpose |
| --- | --- | --- |
| keyword | String | Search title, topic or evidence excerpt |
| city | String | Filter by city |
| topic | String | Filter by topic |
| meetingDate | Date | Filter by meeting date |
| decisionStatus | Enum | Filter by decision status |

All search parameters are optional.

When no filters are provided, return all published records.

Keyword searches should be case-insensitive.

Multiple filters should be combined using AND conditions.

### Example Request

    GET /api/items?city=Dublin&decisionStatus=not_verified

### Example Response

```json
{
    "totalResults": 1,
    "items": [
        {
            "id": 1,
            "city": "Dublin",
            "meetingDate": "2026-12-01",
            "officialItemNumber": "5.1",
            "title": "Winter Storm Preparation",
            "topic": "Emergency Preparedness",
            "decisionStatus": "not_verified",
            "publicationState": "published"
        }
    ]
}
```

### No Results Response — HTTP 200

```json
{
    "totalResults": 0,
    "items": []
}
```

Draft records must never appear in public search results.

For the initial sprint, pagination is not required.

## 17. JSON Export

GET /api/items/export

Content-Type:

application/json

Suggested download filename:

    city-decisions.json

The export should accept the same optional search
parameters as the public search endpoint.

When no filters are supplied, export all published records.

### Example Export Response

```json
{
    "totalResults": 1,
    "items": [
        {
            "id": 1,
            "meetingId": 1,
            "city": "Dublin",
            "meetingDate": "2026-12-01",
            "officialItemNumber": "5.1",
            "title": "Winter Storm Preparation",
            "topic": "Emergency Preparedness",
            "decisionStatus": "not_verified",
            "publicationState": "published",
            "residentGuidanceUrl": null,
            "evidence": [
                {
                    "id": 1,
                    "documentId": 1,
                    "officialUrl": "https://example.com/agenda.pdf",
                    "pageOrSection": "Page 3",
                    "excerpt": "Relevant evidence excerpt.",
                    "sourceType": "agenda"
                }
            ]
        }
    ]
}
```

Public search and JSON export must use the same
published-record eligibility rules.

Draft records must never appear in either response.

## 18. Authentication and Security

### Proposed Configuration

| Configuration | Value |
| --- | --- |
| Authentication | Spring Security |
| Authentication Type | Session-based |
| Session Cookie | JSESSIONID |
| Reviewer Role | ROLE_REVIEWER |
| CSRF Endpoint | GET /api/auth/csrf |
| CSRF Header | X-CSRF-TOKEN |
| Fetch Credentials | same-origin |
| Frontend Hosting | Spring Boot static resources |

### Login

POST /api/auth/login

Proposed Content-Type:

application/json

Example request:

```json
{
    "username": "reviewer",
    "password": "example-password"
}
```

Example successful response — HTTP 200:

```json
{
    "authenticated": true,
    "username": "reviewer",
    "roles": [
        "ROLE_REVIEWER"
    ]
}
```

The backend must configure Spring Security to support
the agreed JSON login request.

Actual credentials must not be included in frontend
source code or committed to GitHub.

### Check Authentication Status

GET /api/auth/session

Authenticated response:

```json
{
    "authenticated": true,
    "username": "reviewer",
    "roles": [
        "ROLE_REVIEWER"
    ]
}
```

Unauthenticated response:

```json
{
    "authenticated": false,
    "username": null,
    "roles": []
}
```

### Logout

POST /api/auth/logout

Example response:

```json
{
    "authenticated": false,
    "message": "Logged out successfully."
}
```

### Access Restrictions

Private reviewer access:

- Document upload.
- Document retrieval and extracted text.
- Draft creation.
- Item editing.
- Evidence management.
- Publishing.

Public access:

- Published record search.
- Published item details.
- Published JSON export.

The backend must enforce authorization independently
of frontend navigation or visibility.

## 19. CSRF Protection

GET /api/auth/csrf

Example response:

```json
{
    "headerName": "X-CSRF-TOKEN",
    "token": "generated-csrf-token"
}
```

The frontend must include the CSRF token in
state-changing requests, including:

- POST
- PUT
- DELETE

Obtain a CSRF token before login and other protected
state-changing requests.

Retrieve a fresh token after authentication changes
when required by the Spring Security configuration.

### JavaScript Request Example

```javascript
const response = await fetch("/api/auth/csrf");

const csrf = await response.json();

await fetch("/api/reviewer/items/1/publish", {
    method: "POST",
    credentials: "same-origin",
    headers: {
        [csrf.headerName]: csrf.token
    }
});
```

## 20. Validation Requirements

| Field or Operation | Validation |
| --- | --- |
| city | Required, non-empty |
| meetingDate | Valid YYYY-MM-DD date |
| officialUrl | Valid official HTTP or HTTPS URL |
| documentType | Accepted enum value |
| file | Required, valid PDF |
| File Size | Maximum 25 MB |
| meetingId | Existing meeting |
| officialItemNumber | Required, unique within meeting |
| title | Required, non-empty |
| topic | Required, non-empty |
| decisionStatus | Accepted enum and qualifying evidence |
| documentId | Existing document |
| pageOrSection | Required, non-empty |
| excerpt | Required, non-empty |
| sourceType | Accepted value consistent with source |
| residentGuidanceUrl | Optional official HTTP or HTTPS URL |
| Duplicate Upload | SHA-256 detection and content reuse |
| Publication | Authorized reviewer and valid record |
| Public Search | Published records only |
| Public Item Details | Published records only |
| JSON Export | Published records only |

The frontend should validate user inputs before submission.

The backend must independently validate all requests
and remain authoritative.

The reviewer must inspect official source evidence
before publishing records.

## 21. HTTP Status Codes

| HTTP Status | Meaning |
| --- | --- |
| 200 | Successful request |
| 201 | Resource successfully created |
| 400 | Invalid input or insufficient evidence |
| 401 | Authentication required |
| 403 | Access denied or invalid CSRF token |
| 404 | Resource not found |
| 409 | Data conflict or duplicate item |
| 413 | File exceeds maximum upload size |
| 415 | Unsupported file type |
| 500 | Internal server error |

Repeated valid PDF uploads should return HTTP 200
with duplicate set to true.

Duplicate agenda item creation should return HTTP 409.

## 22. Standard Error Response

All unsuccessful API requests should return a
consistent JSON error structure.

```json
{
    "success": false,
    "status": 400,
    "code": "VALIDATION_ERROR",
    "message": "Please correct the required fields.",
    "errors": {
        "title": "Title is required."
    }
}
```

The errors object may be empty when the error is not
associated with a specific input field.

### Application Error Codes

| HTTP Status | Error Code |
| --- | --- |
| 400 | VALIDATION_ERROR |
| 400 | INVALID_DECISION_STATUS |
| 400 | INSUFFICIENT_EVIDENCE |
| 401 | AUTHENTICATION_REQUIRED |
| 403 | ACCESS_DENIED |
| 403 | INVALID_CSRF_TOKEN |
| 404 | NOT_FOUND |
| 409 | DUPLICATE_ITEM |
| 409 | DOCUMENT_METADATA_CONFLICT |
| 413 | FILE_TOO_LARGE |
| 415 | INVALID_FILE_TYPE |
| 500 | INTERNAL_SERVER_ERROR |

The frontend will use the returned message and
field errors to display user-friendly feedback.

## 23. Frontend Integration

The frontend will use the Fetch API for communication
with the Spring Boot backend.

### API Configuration

```javascript
const API_BASE_URL = "/api";
```

Using relative API paths allows the frontend to work
through the same Spring Boot server locally and on staging.

### PDF Upload Example

```javascript
const formData = new FormData();

formData.append("city", city);
formData.append("meetingDate", meetingDate);
formData.append("officialUrl", officialUrl);
formData.append("documentType", documentType);
formData.append("file", pdfFile);

const response = await fetch(
    API_BASE_URL + "/documents",
    {
        method: "POST",
        credentials: "same-origin",
        headers: {
            [csrf.headerName]: csrf.token
        },
        body: formData
    }
);

const data = await response.json();
```

The browser will automatically set the multipart
Content-Type and boundary when using FormData.

Do not manually set the Content-Type header
for FormData uploads.

### JSON Request Example

```javascript
const response = await fetch(
    API_BASE_URL + "/reviewer/items",
    {
        method: "POST",
        credentials: "same-origin",
        headers: {
            "Content-Type": "application/json",
            [csrf.headerName]: csrf.token
        },
        body: JSON.stringify(item)
    }
);

const data = await response.json();
```

The frontend must check response.ok and handle
unsuccessful responses appropriately.

## 24. Frontend Screen Integration

### Upload Screen — Private Reviewer

- Upload PDF documents.
- Collect city, meeting date, document type and official URL.
- Validate form inputs.
- Display upload results.
- Display extraction status.
- Display duplicate document feedback.
- Provide access to the review workflow.

### Review Screen — Private Reviewer

- Retrieve items and documents.
- Create and edit decision records.
- Inspect extracted PDF text.
- Add, update and remove evidence.
- Support manual evidence entry.
- Display official source links.
- Set decision status.
- Enter separate resident guidance URLs.
- Save drafts.
- Publish records.
- Display validation and publication errors.

### Search Screen — Public

- Search published decision records.
- Apply city, topic, date and status filters.
- Display search results.
- Open individual decision records.
- Export published records as JSON.
- Display empty results and API errors.

### Item Detail Screen — Public

- Display meeting and item information.
- Display decision status.
- Display multiple evidence sources.
- Display page or section references.
- Display official source URLs.
- Display separate resident guidance.
- Navigate back to search.

## 25. Application Workflow

1. Reviewer authenticates.
2. Reviewer uploads an official PDF and document metadata.
3. Backend generates the file hash.
4. Backend checks for duplicate content.
5. Backend extracts PDF text by page.
6. Document information is stored.
7. Reviewer creates or retrieves an agenda item.
8. Reviewer inspects the original document and evidence.
9. Reviewer adds or edits evidence.
10. Reviewer selects the appropriate decision status.
11. Reviewer saves the item as a draft.
12. Backend validates the item and qualifying evidence.
13. Reviewer publishes the record.
14. Published records become available in public search.
15. Public users view decision details and official sources.
16. Published records become available through JSON export.

If extraction fails, the reviewer enters evidence manually.

If qualifying evidence is missing, the backend
rejects the unsupported decision status.

## 26. Testing and Acceptance Criteria

The application must demonstrate the following:

- Three real Dublin agenda items from two council meetings.
- Winter storm preparation item from the December 1 meeting.
- Official Storm Preparedness resident guidance link.
- Successful PDF upload and text extraction.
- SHA-256 duplicate detection.
- Repeated imports do not create duplicate items.
- Manual evidence entry when extraction fails.
- Multiple linked evidence sources.
- Official source links are accessible.
- An item with an unverified outcome.
- An approved item supported by official meeting minutes.
- Unsupported approval is rejected by the API.
- Private reviewer endpoints are protected.
- Published records appear in public search.
- Published records appear in JSON export.
- Draft records are excluded from public search.
- Draft records are excluded from JSON export.
- Draft records cannot be accessed through public details.
- First-time user testing.
- Complete workflow testing.
- Automated integration tests.
- Working staging deployment.

## 27. Two-Week Sprint

### Week 1

- Agree on data fields and decision status rules.
- Establish the API contract.
- Develop the initial frontend and backend components.
- Connect document upload to backend storage.
- Prepare real Dublin public-source fixtures.

### Week 2

- Complete review and publishing functionality.
- Complete public search and item details.
- Complete JSON export.
- Test decision status enforcement.
- Conduct first-time user and workflow testing.
- Deploy the application to staging.
- Prepare final demonstration and contribution evidence.

## 28. Project Handoff

Required deliverables:

- Shared GitHub repository.
- README with setup and deployment instructions.
- API_Contract.md.
- Public-source fixtures.
- Automated tests.
- Staging link or demonstration recording.
- Individual contribution evidence.
- User and workflow testing evidence.

Required evidence must be uploaded to NexGenKlick
for supervisor review.

## 29. Project Exclusions

The following are outside the project scope:

- Live alerts.
- Real resident data.
- Chatbot functionality.
- Automatic publication.
- Multi-city rollout.
- NexGenKlick integration.
- Automated web crawling.
- OCR.

## 30. Contract Approval

Status: Proposed

This contract establishes the recommended specifications
for frontend, backend and database integration.

The proposed endpoints, field names, data types, accepted
values, document relationships, security configuration,
validation rules and response structures must be agreed
upon before final integration.

- Sam — Frontend approval: Pending
- Edward — Backend approval: Pending
- Michael — Database approval: Pending

Once approved, these specifications will become the
shared development standard for the City Decisions Tracker.

All example IDs, agenda item numbers, URLs and evidence
excerpts in this document are illustrative placeholders.
Actual demonstration records must use verified official
Dublin council documents.


