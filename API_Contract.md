# City Decisions Tracker — API Contract

Frontend (Sam) | Backend (Edward) | Database (Michael)

Version: 1.7
Last Updated: December 28, 2026
Status: Integrated application locally verified; isolated Flyway V3 and V4 migration verification completed; coordinated team acceptance and live database upgrade approval pending
---

This documentation revision consolidates the Database V2 foundation, frontend integration, backend API implementation through Phase 17, Phase 18 local system integration verification, and Phase 19 database migration verification and application branch consolidation.

The integrated reviewer workflow, evidence management, decision status validation, publication, public search, item details, JSON export and access control have been locally verified.

The original integration document provenance investigation has been completed in Phase 19.5.3. Authorized corrective data operations, coordinated team acceptance and final deployment verification remain pending.

## 1. Purpose and Scope

This API contract establishes the communication standards,
data models, endpoints, validation rules and security
requirements for the City Decisions Tracker.

The application converts official council documents into
searchable decision records supported by official evidence.

The application supports:

- Official PDF document uploads.
- Document metadata collection.
- PDF text extraction by page.
- SHA-256 duplicate PDF detection.
- Preservation of official source URLs and meeting associations.
- Decision record creation and editing.
- Decision summaries.
- Multiple evidence sources per item.
- Manual evidence entry.
- Draft and publication management.
- Public search and filtering.
- Published decision details.
- Official source links.
- Separate resident guidance links.
- JSON export.
- Private reviewer authentication.

---

## 2. Environment and Configuration

| Configuration | Specification |
| --- | --- |
| Frontend | HTML, CSS, Vanilla JavaScript |
| Backend | Spring Boot |
| Java Version | Java 21 |
| Build Tool | Maven |
| Database | PostgreSQL 17.12 |
| Database Name | city_decisions_tracker |
| Database Port | 5432 |
| Backend Server | http://localhost:8080 |
| API Base URL | /api |
| Communication | REST API |
| Data Format | JSON |
| File Upload | multipart/form-data |
| PDF Processing | Apache PDFBox |
| Duplicate Detection | SHA-256 |
| Authentication | Spring Security, session-based |
| CSRF Protection | Required |
| Frontend Hosting | Spring Boot static resources |
| Date Format | YYYY-MM-DD |
| Maximum PDF Size | 25 MiB (26,214,400 bytes) |

The proposed deployment uses the same origin for the
frontend and backend.

The frontend does not connect directly to PostgreSQL.

---

## 3. System Architecture

Frontend — Sam

- HTML
- CSS
- Vanilla JavaScript
- Fetch API
- FormData
- JSON
- Responsive user interface

Communication: HTTP / REST API

Backend — Edward

- Java 21
- Spring Boot
- Maven
- Spring Security
- REST Controllers
- Business Logic
- Apache PDFBox
- SHA-256 Hashing
- Spring Data JPA
- Server-side validation

Communication: JDBC

Database — Michael

- PostgreSQL 17.12
- Meetings
- Items
- Meeting-specific document associations
- Shared `pdf_contents` keyed by SHA-256
- Canonical `pdf_content_pages` shared by PDF content
- Evidence
- Database constraints
- Database migrations

The frontend communicates with the backend through REST
API requests.

The backend processes requests, enforces business rules
and communicates with PostgreSQL.

The database maintains persistent records and enforces
data integrity.

---

## 4. Team Responsibilities

### Sam — Frontend

- Develop the public search screen.
- Develop the reviewer login screen.
- Develop the document upload screen.
- Develop the review and publishing screen.
- Develop the public item detail screen.
- Implement responsive desktop and mobile layouts.
- Implement frontend validation.
- Implement API request handling.
- Implement user-friendly error messages.
- Display PDF extraction results.
- Display duplicate PDF feedback.
- Implement decision summary input and display.
- Implement evidence document selection and source provenance; allow relevant cross-meeting evidence.
- Conduct first-time user testing.
- Conduct frontend and workflow testing.
- Maintain frontend documentation.

### Edward — Backend

- Initialize the Spring Boot application.
- Develop REST API endpoints.
- Implement authentication and authorization.
- Implement CSRF protection.
- Process uploaded PDF documents.
- Extract PDF text using Apache PDFBox.
- Generate SHA-256 file hashes.
- Implement duplicate PDF detection.
- Preserve document source and meeting associations.
- Implement item and evidence management.
- Implement decision summary processing.
- Enforce decision status and publication rules.
- Implement server-side validation.
- Connect the backend to PostgreSQL.
- Return consistent API responses.
- Support integration testing and staging deployment.

### Michael — Database

- Develop the PostgreSQL database schema.
- Create database migrations.
- Establish entity relationships.
- Model shared `pdf_contents` and `pdf_content_pages` while preserving document-ID page retrieval.
- Include the decision_summary column.
- Enforce primary and foreign key constraints.
- Enforce mandatory NOT NULL constraints.
- Enforce uniqueness and field length restrictions.
- Support duplicate PDF content reuse.
- Preserve official source URLs and meeting associations.
- Permit cross-meeting evidence at database level and support reviewer verification.
- Support search queries.
- Support database integration testing.

---

## 5. Data Models

JSON field names use camelCase.

Database column names use snake_case.

Backend-generated identifiers use positive Long values.

### 5.1 Meeting

| JSON Field | Database Column | Type | Required |
| --- | --- | --- | --- |
| id | id | Long | Generated |
| city | city | String | Yes |
| meetingDate | meeting_date | Date | Yes |
| stableSourceId | stable_source_id | String | No |
| meetingSourceUrl | meeting_source_url | URL | Required for fallback identity; retain original when supplied |

Meeting identity is `(city, stableSourceId)` when a stable source ID is
available, falling back to `(city, normalized meetingSourceUrl)`. `meetingDate`
is descriptive metadata, not an identity field. Keep `meetingSourceUrl`
separate from document `officialUrl`; no mandatory `sourceSystem` field is
required.

### 5.2 Item

| JSON Field | Database Column | Type | Required |
| --- | --- | --- | --- |
| id | id | Long | Generated |
| meetingId | meeting_id | Long | Yes |
| officialItemNumber | official_item_number | String | Yes |
| title | title | String | Yes |
| topic | topic | String | Yes |
| decisionStatus | decision_status | Enum | Yes |
| publicationState | publication_state | Enum | Backend controlled |
| decisionSummary | decision_summary | String | No |
| residentGuidanceUrl | resident_guidance_url | String | No |

### 5.3 Document

The Document model represents a meeting-specific official document
association. Preserve its existing ID, meeting relationship, original official
URL, and document type.

| API Field | Database Owner/Column | Type | Required |
| --- | --- | --- | --- |
| id | `documents.id` | Long | Generated |
| meetingId | `documents.meeting_id` | Long | Yes |
| city | Related `meetings.city` | String | Yes |
| meetingDate | Related `meetings.meeting_date` | Date | Yes |
| officialUrl | `documents.official_url` | String | Yes; preserve original |
| documentType | `documents.document_type` | Enum | Yes |
| extractionState | `pdf_contents.extraction_state` | Enum | Backend controlled; projected through the document response |

The association links to shared content through the internal
`documents.pdf_content_id` foreign key. `fileHash` is not a Document field:
the SHA-256 belongs to `pdf_contents.sha256`. The public Document response
does not expose the hash, `pdf_content_id`, or a storage key. Extraction state
is owned by shared PDF content and projected in the existing document API
response.

### 5.4 Document Pages

Page retrieval remains document-oriented: the caller requests a `documentId`,
and the response identifies that same document association. A page object
contains only its page number and extracted text.

| JSON Field | Type | Required | Meaning |
| --- | --- | --- | --- |
| documentId | Long | Yes | Requested `documents.id`; remains association-specific. |
| extractionState | Enum | Yes | Public extraction state for the requested document's shared PDF content. |
| pages | Array | Yes | Ordered page objects; empty unless extraction is complete. |
| pages[].pageNumber | Integer | Yes | One-based page number. |
| pages[].text | String | Yes | Extracted text for that canonical page. |

The page object has no public `id` field. The Java `DocumentPageResponse`
contains only `pageNumber` and `text`, and the frontend page renderer uses
those fields; no page-row ID consumer was found. The `id` shown in the earlier
DocumentPage table was therefore not part of the implemented response
contract and is removed here.

For storage, shared canonical pages belong to `pdf_content_pages`, keyed by
`(pdf_content_id, page_number)`, rather than being copied per meeting-specific
document association. Retrieval resolves the requested document to its shared
PDF content and returns the existing document-oriented response shape. Do not
expose `pdf_content_id` or a storage key in this response.

### 5.5 Evidence

| JSON Field | Database Column | Type | Required |
| --- | --- | --- | --- |
| id | id | Long | Generated |
| itemId | item_id | Long | Yes |
| documentId | document_id | Long | Yes |
| pageOrSection | page_or_section | String | Yes |
| excerpt | excerpt | String | Yes |
| sourceType | source_type | Enum | Yes |

The officialUrl included in an evidence API response
is retrieved from the associated Document record.

The reviewer does not need to submit a separate
officialUrl when adding evidence.

### 5.6 Shared PDF Content Models

`pdf_contents` stores one record for each unique PDF byte sequence.

| Database Column | Type | Meaning |
| --- | --- | --- |
| id | Long | Internal content identifier; not a public document identifier. |
| sha256 | CHAR(64) | Backend-calculated, canonical SHA-256 of the PDF bytes. |
| byte_size | BIGINT | PDF byte size. |
| storage_key | Internal string | Relative content-addressed storage location; never expose through the API. |
| storage_state | Enum/string | Physical storage state, separate from extraction state. |
| extraction_state | Enum | Shared extraction state projected through associated document responses. |

Require `UNIQUE (sha256)`. Do not place a unique hash on `documents`; distinct
meeting-specific associations may reference the same content. Keep internal
storage keys out of public responses.

`pdf_content_pages` stores each extracted page once per shared PDF content:

| Database Column | Type | Meaning |
| --- | --- | --- |
| pdf_content_id | Long | Foreign key to `pdf_contents.id`. |
| page_number | Integer | One-based page number. |
| text | TEXT | Canonical extracted text for that page. |

Require `UNIQUE (pdf_content_id, page_number)` and a positive page-number
constraint. Resolve page retrieval from the requested document association to
its shared content, while preserving the existing response `documentId` and
page-object shape.

---

## 6. Entity Relationships and Constraints

| Relationship | Type |
| --- | --- |
| Meeting to Item | One-to-many |
| Meeting to Document | One-to-many |
| Document to pages | One-to-many logical retrieval relationship through its shared PDF content |
| Item to Evidence | One-to-many |
| Document to Evidence | One-to-many |

Implementation requirements:

- Primary keys must be unique.
- Mandatory foreign keys must use NOT NULL.
- Every item must reference an existing meeting.
- Every document must retain its meeting association.
- Every evidence record must reference an existing item
  and document.
- Every item may contain multiple evidence records.
- Each item must be unique within its meeting.

Required item uniqueness constraint:

    UNIQUE (meeting_id, official_item_number)

Canonical page rows are stored in `pdf_content_pages`. Their uniqueness
constraint is:

    UNIQUE (pdf_content_id, page_number)

Required page number constraint:

    CHECK (page_number > 0)

The database implementation must preserve official
source relationships when duplicate PDF content is reused.

A shared file hash must not prevent the same PDF content
from being associated with different valid official
source URLs or meetings.

Shared PDF content is stored once by SHA-256 in `pdf_contents`; a document
association retains its meeting-specific identity and links to that shared
content. Preserve the original document URL while using the approved
conservative normalized URL for association uniqueness.

---

## 7. Accepted Enum Values

The frontend, backend and database must use the
following exact enum values.

### documentType

- agenda
- staff_report
- minutes
- official_discussion_record
- official_action_record

### sourceType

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

### Default Values

| Field | Default |
| --- | --- |
| decisionStatus | not_verified |
| publicationState | draft |
| `pdf_contents.extraction_state` | pending; projected through document responses |
| decisionSummary | null |
| residentGuidanceUrl | null |

The frontend may display readable labels, such as
"Not Verified", while sending not_verified to the API.

---

## 8. Field Lengths and Data Types

| Field | Proposed Database Type | Maximum Length |
| --- | --- | --- |
| city | VARCHAR(100) | 100 |
| officialItemNumber | VARCHAR(50) | 50 |
| title | VARCHAR(500) | 500 |
| topic | VARCHAR(100) | 100 |
| officialUrl | VARCHAR(2048) | 2048 |
| residentGuidanceUrl | VARCHAR(2048) | 2048 |
| stableSourceId | TEXT | No application limit specified |
| meetingSourceUrl | TEXT | No application limit specified |
| pageOrSection | VARCHAR(50) | 50 |
| decisionSummary | VARCHAR(2000) | 2000 |
| `pdf_contents.sha256` | CHAR(64) | 64 |
| excerpt | TEXT | To be finalized |
| `pdf_content_pages.text` | TEXT | No application limit specified |

`sha256` belongs to `pdf_contents`, where it is unique. It is not a
`documents` column or public Document response field. The shared
`extraction_state` is also owned by `pdf_contents` and projected through
document responses. Internal storage keys are not public fields.

The V2 schema uses TEXT for both meeting identity fields; the upload DTO does not impose a length limit.

Validation must remain consistent across the
frontend, backend and database.

Required strings must not contain only whitespace.

Optional empty values should be represented as null
where applicable.

The team agreed that decisionSummary is optional, VARCHAR(2000), with NULL as the default.

---

## 9. Decision Summary Specification

JSON Field: decisionSummary

Database Column: decision_summary

Java Data Type: String

Agreed PostgreSQL Data Type: VARCHAR(2000)

Agreed Maximum Length: 2000 characters

Required: No

Default Value: NULL

The decisionSummary field allows authorized reviewers
to enter a concise explanation of the decision based
on official supporting evidence.

Requirements:

- Editable by authorized reviewers.
- Stored separately from decisionStatus.
- Stored separately from evidence excerpts.
- Must accurately reflect official evidence.
- Must not independently determine decisionStatus.
- Must not imply approval without qualifying evidence.
- Displayed publicly only for published records.
- Included in published JSON exports.
- Displayed as plain text in the frontend.

The frontend will submit null when the summary
field is left empty.

The agreed field is supported by the integrated item APIs:

- POST /api/reviewer/items
- PUT /api/reviewer/items/{id}
- GET /api/reviewer/items/{id}
- GET /api/items/{id}
- GET /api/items/export

The summary may also be returned in item list
responses if agreed upon during integration.

---

## 10. API Endpoint Overview

All endpoint paths below are relative to /api.


**Implementation snapshot (branch `feature/backend-workflow`):** `AuthController` implements all four authentication endpoints. `DocumentController` implements PDF upload, document listing, individual document metadata retrieval and extracted page retrieval. `ReviewerItemController` implements reviewer item listing, individual item retrieval, draft creation and item updates.

Document and reviewer item endpoints require reviewer authentication. State-changing requests require valid CSRF tokens.

Evidence management and publication endpoints are implemented and tested.
Public search, public item detail and JSON export endpoints are implemented and locally verified.

### Authentication

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /auth/csrf | Retrieve CSRF token (implemented) |
| POST | /auth/login | Establish reviewer session (implemented) |
| GET | /auth/session | Retrieve authentication status (implemented) |
| POST | /auth/logout | End reviewer session (implemented) |

### Private Reviewer — Documents

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /documents | Upload PDF (implemented) |
| GET | /documents | Retrieve documents (implemented) |
| GET | /documents/{id} | Retrieve document information (implemented) |
| GET | /documents/{id}/pages | Retrieve extracted PDF pages (implemented) |


### Private Reviewer — Items

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /reviewer/items | Retrieve reviewer records (implemented) |
| POST | /reviewer/items | Create draft (implemented) |
| GET | /reviewer/items/{id} | Retrieve individual record (implemented) |
| PUT | /reviewer/items/{id} | Update record (implemented) |
| POST | /reviewer/items/{id}/publish | Publish record (implemented and tested) |

Reviewer item listing supports optional `meetingId` and `publicationState` filters, individually or together.

New items default to `draft` publication state and `not_verified` decision status when no decision status is supplied.

Duplicate official item numbers within the same meeting return HTTP 409 with error code `ITEM_CONFLICT`.

General item updates cannot publish records. The current implementation returns modified published records to draft while preserving the publication state of unchanged records. This behaviour remains subject to team confirmation.

### Private Reviewer — Evidence

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | /reviewer/items/{id}/evidence | Add evidence (implemented) |
| PUT | /reviewer/items/{id}/evidence/{evidenceId} | Update evidence (implemented) |
| DELETE | /reviewer/items/{id}/evidence/{evidenceId} | Remove evidence (implemented) |

### Public

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | /items | Search published records (implemented) |
| GET | /items/{id} | Retrieve published item details (implemented) |
| GET | /items/export | Export published records (implemented) |

All document and reviewer endpoints require
authorized reviewer access.

Public endpoints must only expose published records.

---

## 11. PDF Document Upload

Endpoint:

    POST /api/documents

Content-Type:

    multipart/form-data

### Request Fields

| Field | Type | Required |
| --- | --- | --- |
| city | String | Yes |
| meetingDate | Date | Yes; descriptive metadata |
| stableSourceId | String | Conditionally required: use as the primary identity with city when available |
| meetingSourceUrl | URL | Conditionally required: use as fallback identity with city when no stable ID is available |
| officialUrl | String | Yes |
| documentType | Enum | Yes |
| file | PDF | Yes |

The request must include `city` and at least one of `stableSourceId` or
`meetingSourceUrl`. Meeting identity is `(city, stableSourceId)` when a stable
source ID is provided. Otherwise it is `(city, normalized meetingSourceUrl)`.
Meeting date is descriptive metadata and is not part of the identity key.
Normalize URLs using the conservative URL rules in the approved Database
Design Decisions; preserve the submitted URL values.

`meetingSourceUrl` identifies the meeting's official source page. `officialUrl`
identifies the uploaded document. Keep these separate; do not substitute one
for the other. Do not require a `sourceSystem` field.

When both meeting identity fields are supplied, `stableSourceId` remains the
primary identity and the original `meetingSourceUrl` is retained separately.
If the stable ID and normalized source URL resolve to different existing
meeting records, return HTTP 409 using the standard error envelope. Do not
create or change a document association. The recommended error code is
`MEETING_IDENTITY_CONFLICT` (§28).

Example using the primary identity:

    city: Dublin
    meetingDate: 2026-12-01
    stableSourceId: DUB-CC-2026-12-01
    officialUrl: https://example.com/agenda.pdf
    documentType: agenda
    file: agenda.pdf

Example using the fallback identity when no stable source ID is available:

    city: Dublin
    meetingDate: 2026-12-01
    meetingSourceUrl: https://www.dublin.ca.gov/m/calendar/event/detail/7876
    officialUrl: https://example.com/agenda.pdf
    documentType: agenda
    file: agenda.pdf

### Successful Upload — HTTP 201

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

### Extraction Pending — HTTP 201

```json
{
    "success": true,
    "documentId": 2,
    "meetingId": 1,
    "extractionState": "pending",
    "duplicate": false,
    "message": "Document uploaded. Extraction pending."
}
```

### Extraction Failure — HTTP 201

```json
{
    "success": true,
    "documentId": 3,
    "meetingId": 1,
    "extractionState": "manual_required",
    "duplicate": false,
    "message": "Manual evidence entry is required."
}
```

When extraction fails, the uploaded document must
remain available for manual evidence entry.

The backend must validate the uploaded file rather
than relying only on its extension or browser MIME type.

---

## 12. Duplicate PDF Handling

The backend will calculate a SHA-256 hash for the
uploaded PDF content.

Identical PDF content should not require unnecessary
repeated storage or extraction.

Requirements:

- Generate a SHA-256 hash on the backend.
- Store unique PDF bytes once in shared `pdf_contents`, keyed by SHA-256.
- Store canonical extracted pages once in `pdf_content_pages`, keyed by content and page number.
- Keep each meeting-specific document association and its existing `documentId`, meeting, original `officialUrl`, and document type.
- Match document associations by `(meeting_id, normalized official_url, document_type)`, preserving the original `officialUrl`.
- Reuse shared PDF content and extracted pages when another association has the same SHA-256.
- Prevent accidental duplicate item creation.
- Return the documentId and meetingId associated
  with the submitted document.

The same PDF content may legitimately be referenced
by different official URLs or meetings.

A matching hash alone must not cause the backend
to discard a valid source or meeting association.

| Upload case | Required behavior | Contract response |
| --- | --- | --- |
| Same association and same PDF bytes | Reuse the existing association and `documentId`; do not create another row. | HTTP 200; `duplicate: true`. |
| New association and PDF bytes already stored | Create a distinct association and `documentId` that points to shared content/pages. | HTTP 201; `duplicate: true`. |
| New association and new PDF bytes | Create a distinct association and new shared PDF content. | HTTP 201; `duplicate: false` for previously unseen bytes. |
| Existing association receives different PDF bytes | Return HTTP 409. Do not overwrite content, change the association's content, or modify evidence. | `DOCUMENT_CONTENT_CONFLICT` code using the standard error response in §28. |

The existing association is identified by meeting, normalized official URL,
and document type. A changed PDF at that key is an immutable-content conflict;
it does not create a new version. A `document_versions` table and revision
approval workflow are deferred until after the immediate end-to-end workflow.

### Existing Document Association — HTTP 200

```json
{
    "success": true,
    "documentId": 1,
    "meetingId": 1,
    "extractionState": "extracted",
    "duplicate": true,
    "message": "Duplicate PDF content detected."
}
```

### New Association Using Existing Content

HTTP 201:

```json
{
    "success": true,
    "documentId": 4,
    "meetingId": 2,
    "extractionState": "extracted",
    "duplicate": true,
    "message": "Existing PDF content reused for a new document association."
}
```

In this example, the PDF content is reused but a
different valid document association is retained.

The duplicate field indicates matching PDF content.
It does not necessarily indicate that the same
Document record was returned.

The frontend will display duplicate PDF feedback
and use the returned documentId and meetingId.

The implementation returns 200 for an existing association and 201 for a new association. `duplicate` is true when the association, database content or verified stored bytes were reused. It does not mean that the returned document ID is necessarily an existing association. Both conflict mappings are implemented in GlobalExceptionHandler and covered by backend tests. Duplicate and conflict handling have also been verified through local runtime API checks. The official Dublin agenda and minutes were verified in an isolated reconciliation environment, including physical PDF storage and persistence of all 11 extracted pages.

---

## 13. Document Retrieval


**Implemented:** document-list and document-detail GET routes are available to authenticated reviewers.

- `GET /api/documents` retrieves all documents, ordered by document ID.
- `GET /api/documents?meetingId={meetingId}` retrieves documents associated with a specific meeting.
- `GET /api/documents/{documentId}` retrieves individual document metadata.
- `GET /api/documents/{documentId}/pages` retrieves extracted PDF pages and extraction status.

Document listing returns HTTP 200 with `totalResults` and `documents`. If no matching documents exist, an empty list is returned.

Individual document retrieval returns HTTP 200 for an existing document and HTTP 404 with error code `NOT_FOUND` for a nonexistent document.

Unauthenticated requests return HTTP 401.

Document metadata responses do not expose internal storage paths or PDF content hashes.


### Retrieve Documents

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
            "city": "Dublin",
            "meetingDate": "2026-12-01",
            "officialUrl": "https://example.com/agenda.pdf",
            "documentType": "agenda",
            "extractionState": "extracted"
        }
    ]
}
```

City and meetingDate are included so the frontend
can display meeting information and populate the
reviewer meeting selection.

### Retrieve Individual Document

    GET /api/documents/1

Example response:

```json
{
    "id": 1,
    "meetingId": 1,
    "city": "Dublin",
    "meetingDate": "2026-12-01",
    "officialUrl": "https://example.com/agenda.pdf",
    "documentType": "agenda",
    "extractionState": "extracted"
}
```

---

## 14. PDF Text Extraction

Apache PDFBox will be used by the backend to
extract text from PDF documents by page.

Extracted PDF pages will be stored once per shared PDF content in
`pdf_content_pages`, keyed by `(pdf_content_id, page_number)`. The API continues
to retrieve them through the requested document association's `documentId`.

Requirements:

- Page numbering begins at 1.
- Page numbers must be positive integers.
- Page numbers must be unique within a shared PDF content record.
- Extracted text must be associated with its page.
- Extracted pages should be returned in ascending order.
- Extraction failures must support manual evidence entry.

Endpoint:

    GET /api/documents/1/pages

### Successful Extraction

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

### Pending Extraction

```json
{
    "documentId": 1,
    "extractionState": "pending",
    "pages": []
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

The frontend displays extraction status and
allows reviewers to inspect text by page.

OCR and automated web crawling are outside
the project scope.

---

## 15. Item Creation and Updates

### Create Draft Item

    POST /api/reviewer/items

### Update Existing Item

    PUT /api/reviewer/items/1

Content-Type:

    application/json

### Request Structure

```json
{
    "meetingId": 1,
    "officialItemNumber": "5.1",
    "title": "Winter Storm Preparation",
    "topic": "Emergency Preparedness",
    "decisionStatus": "not_verified",
    "decisionSummary": "The available official documents do not establish the final outcome.",
    "residentGuidanceUrl": null
}
```

### Response Structure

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
    "decisionSummary": "The available official documents do not establish the final outcome.",
    "residentGuidanceUrl": null,
    "evidence": []
}
```

Expected status codes:

- Create item: HTTP 201.
- Update item: HTTP 200.

Requirements:

- New items default to draft.
- New items default to not_verified when no status
  is supplied.
- Duplicate item numbers within the same meeting
  must be rejected.
- publicationState is controlled by the backend.
- General item updates must not publish a record.
- Decision status must be supported by official evidence.
- Optional decisionSummary values may be null.
- The agreed summary limit is 2000 characters.

The proposed editing workflow returns a published
record to draft when its item information or
evidence is modified.

The reviewer must publish the record again after
validation.

This editing behaviour must be confirmed during
backend integration.

---

## 16. Retrieve Reviewer Items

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

### Retrieve Individual Reviewer Item

    GET /api/reviewer/items/1

The response must include:

- Item information.
- Meeting information.
- Decision status.
- Publication state.
- Decision summary.
- Resident guidance URL.
- Linked evidence.

Use the complete item response structure defined
in Section 15.

Authorized reviewers may retrieve both draft
and published records.

---

## 17. Evidence Management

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

Expected status codes:

- Add evidence: HTTP 201.
- Update evidence: HTTP 200.

The officialUrl must be retrieved from the
associated Document record.

### Remove Evidence

    DELETE /api/reviewer/items/1/evidence/1

Expected response — HTTP 200:

```json
{
    "success": true,
    "message": "Evidence removed successfully."
}
```

Evidence requirements:

- Each item may have multiple evidence records.
- Evidence must reference an existing document.
- Evidence must include a page or section reference.
- Evidence must include a relevant excerpt.
- sourceType must accurately represent the source.
- Reviewers must be able to inspect original sources.
- Manual evidence entry must remain available.
- Resident guidance must remain separate from
  decision evidence.

Evidence changes must not leave a published item
with an unsupported decision status.

The backend must revalidate affected records.


### Evidence Management — Backend Implementation Status

Implementation branch: `feature/backend-workflow`

Implementation date: December 23, 2026

Status: Implemented and verified through focused API
and service-level unit testing.

#### Implemented Endpoints

| Method | Endpoint | Success Status |
| --- | --- | --- |
| POST | /api/reviewer/items/{id}/evidence | 201 |
| PUT | /api/reviewer/items/{id}/evidence/{evidenceId} | 200 |
| DELETE | /api/reviewer/items/{id}/evidence/{evidenceId} | 200 |

#### Implemented Backend Components

- SourceType enum
- EvidenceRequest DTO
- EvidenceResponse DTO (existing)
- EvidenceRepository ownership-aware queries
- ReviewerEvidenceService
- ReviewerEvidenceController
- EvidenceNotFoundException
- InvalidEvidenceRequestException
- GlobalExceptionHandler extensions
- ReviewerEvidenceServiceTest

#### Request Validation

- documentId is mandatory and must be positive.
- pageOrSection is mandatory and limited to 50 characters.
- excerpt is mandatory and must not be blank.
- sourceType is mandatory and must contain a supported value.
- Leading and trailing whitespace is removed from
  pageOrSection and excerpt.
- officialUrl is derived from the associated Document record.
- itemId is obtained from the endpoint path.

Supported sourceType values:

- agenda
- staff_report
- minutes
- official_discussion_record
- official_action_record

#### Evidence Integrity and Ownership

- The referenced item must exist.
- The referenced document must exist.
- Evidence ownership is verified before update or deletion.
- Evidence belonging to another item returns HTTP 404.
- Multiple evidence records per item are supported.
- Cross-meeting evidence references are permitted.
- Manual evidence entry remains supported.
- Evidence and associated item changes execute within
  the same database transaction.

#### Decision Status Revalidation

Actual evidence modifications trigger decision status
revalidation.

The current implementation checks whether potentially
qualifying evidence remains, using the following
source-type eligibility rules:

| Decision Status | Potentially Qualifying Source Types |
| --- | --- |
| scheduled | agenda |
| recommended | staff_report |
| discussed | minutes, official_discussion_record |
| approved | minutes, official_action_record |
| not_verified | No specific source type required |

If no potentially qualifying evidence remains, the
decision status is downgraded to not_verified.

Adding evidence does not automatically promote a
decision status.

Published items return to draft when their evidence
is added, modified or removed.

An unchanged evidence update preserves the existing
publication state.

Source-type eligibility does not establish the accuracy,
relevance or meaning of an evidence excerpt.

Human reviewer verification remains mandatory before
publication.

The automatic downgrade and return-to-draft policies
are implemented and remain subject to team confirmation.

#### Error Handling

| Scenario | HTTP Status | Error Code |
| --- | --- | --- |
| Invalid evidence request | 400 | VALIDATION_ERROR |
| Invalid source type | 400 | VALIDATION_ERROR |
| Invalid resource identifier | 400 | VALIDATION_ERROR |
| Item not found | 404 | NOT_FOUND |
| Document not found | 404 | NOT_FOUND |
| Evidence not found | 404 | NOT_FOUND |
| Incorrect evidence ownership | 404 | NOT_FOUND |

Existing reviewer authentication and CSRF protection
apply to all evidence management endpoints.

#### Verification Results

Verification date: December 23, 2026

Environment:

- Java 21
- Spring Boot
- PostgreSQL 17
- Local integration backend on port 8080
- Database: city_decisions_tracker_integration

Results:

| Verification | Result |
| --- | --- |
| Production compilation | 75 source files compiled |
| Manual API checks | 20/20 passed |
| Evidence service unit tests | 14/14 passed |
| Total focused checks | 34/34 passed |
| Failures | 0 |
| Errors | 0 |
| Skipped unit tests | 0 |
| Temporary test items remaining | 0 |
| Temporary test evidence remaining | 0 |

Verified functionality includes evidence creation,
modification, deletion, ownership protection,
cross-meeting references, request validation,
missing-resource handling, decision status downgrading,
prevention of automatic status promotion and
published-to-draft transitions at the service level.

#### Remaining Work and Limitations

- Frontend evidence management integration.
- Human reviewer verification workflow.
- Complete publication validation.
- INSUFFICIENT_EVIDENCE error enforcement.
- Decision status validation when items are created
  or updated through the reviewer item APIs.
- Evidence source classification and semantic accuracy.
- Concurrent evidence modification protection.
- Database-level transaction rollback verification.
- Full regression testing against the latest branch.

The current implementation performs preliminary
evidence eligibility checks and does not independently
verify the meaning or accuracy of official evidence.

The successful focused tests do not constitute full
publication enforcement or complete regression testing.

---

## 18. Evidence Consistency

Evidence may reference a document associated with a different meeting.
Cross-meeting evidence is permitted at the database level, subject to reviewer
verification of the cited source and its relevance to the item.

Frontend requirements:

- Allow reviewers to select relevant evidence documents across meetings.
- Display the associated meeting and official source URL so reviewers can
  verify provenance.
- Allow multiple evidence sources.
- Allow manual evidence entry.

Backend requirements:

- Verify that itemId exists.
- Verify that documentId exists.
- Verify evidence ownership before update or deletion.
- Do not reject a valid evidence reference solely because the document belongs
  to another meeting.
- Support reviewer verification of cross-meeting sources.
- Revalidate decision status when evidence changes.

Database requirements:

- Enforce mandatory foreign keys.
- Prevent invalid item and document references.
- Do not add a same-meeting constraint between an evidence item and its
  document association.

---

## 19. Decision Status Rules

| Status | Supporting Evidence |
| --- | --- |
| scheduled | Official agenda showing the scheduled item |
| recommended | Official staff report containing a recommendation |
| discussed | Official record showing that discussion occurred |
| approved | Official action record documenting approval |
| not_verified | Outcome is unknown or not established |

### Enforcement Rules

- An agenda alone does not establish approval.
- A staff report alone does not establish approval.
- Approval requires an official action record,
  such as minutes documenting the approval or vote.
- Selecting sourceType alone does not verify a decision.
- Reviewers must inspect the actual evidence.
- Decision summaries do not determine decision status.
- Resident guidance does not establish approval.
- The backend must enforce decision status rules.
- Evidence modifications must trigger revalidation
  where applicable.
- Publication requires a human reviewer.
- AI must not independently determine decision status.
- AI must not automatically publish records.

### Insufficient Evidence — HTTP 400

```json
{
    "success": false,
    "status": 400,
    "code": "INSUFFICIENT_EVIDENCE",
    "message": "Approval requires qualifying official evidence.",
    "errors": {
        "decisionStatus": "An official action record documenting approval is required."
    }
}
```

Recommended creation workflow:

1. Create the item as not_verified.
2. Add official supporting evidence.
3. Review the evidence.
4. Update the decision status when supported.
5. Publish the validated record.

---

## 20. Publish Item

Endpoint:

    POST /api/reviewer/items/1/publish

No JSON request body is required.

The backend must validate:

- Reviewer authorization.
- Item information.
- Required fields.
- Evidence relationships.
- Decision status.
- Supporting evidence.
- Decision summary length, if supplied.

### Successful Publication — HTTP 200

```json
{
    "success": true,
    "itemId": 1,
    "publicationState": "published",
    "message": "Item published successfully."
}
```

If validation fails, the item must remain unpublished.

A record may be published with a not_verified
decision status when official evidence does not
establish the outcome and the reviewer has
verified the record's accuracy.

Published does not mean Approved.

Publication state and decision status are
independent fields.

---

## 21. Public Search

Endpoint:

    GET /api/items

### Search Parameters

| Parameter | Type | Required |
| --- | --- | --- |
| keyword | String | No |
| city | String | No |
| topic | String | No |
| meetingDate | Date | No |
| decisionStatus | Enum | No |

Example request:

    GET /api/items?city=Dublin&decisionStatus=not_verified

### Response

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

### No Results — HTTP 200

```json
{
    "totalResults": 0,
    "items": []
}
```

Requirements:

- Only published records are returned.
- All filters are optional.
- Multiple filters use AND conditions.
- Keyword searches are case-insensitive.
- Keyword searches include title, topic and evidence.
- Searching decisionSummary may be added if agreed.
- No pagination is required for the initial sprint.
- No filters returns all published records.
- Draft records must never appear in public results.

---

## 22. Public Item Details

Endpoint:

    GET /api/items/1

### Response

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
    "decisionSummary": "The available official documents do not establish the final outcome.",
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

The frontend displays:

- Item title.
- Official item number.
- City.
- Meeting date.
- Topic.
- Decision status.
- Decision summary.
- Supporting evidence.
- Page or section references.
- Official source links.
- Separate resident guidance link.

If decisionSummary is null, the frontend displays:

    No decision summary provided.

If the item does not exist or is unpublished,
the backend must return HTTP 404.

---

## 23. JSON Export

Endpoint:

    GET /api/items/export

Content-Type:

    application/json

Suggested filename:

    city-decisions.json

The export accepts the same optional filters
as the public search endpoint.

Example:

    GET /api/items/export?city=Dublin

### Response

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
            "decisionSummary": "The available official documents do not establish the final outcome.",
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

Requirements:

- Export only published records.
- Include complete published item information.
- Include decisionSummary.
- Include linked official evidence.
- Include resident guidance separately.
- Apply the same filters as public search.
- Exclude draft records.
- Exclude private reviewer information.
- Exclude credentials and internal storage paths.

---

## 24. Authentication and Authorization

Authentication uses Spring Security with session-based access in the inspected implementation.

### Implemented Configuration

| Configuration | Value |
| --- | --- |
| Authentication | Spring Security |
| Authentication Type | Session-based |
| Session Cookie | JSESSIONID |
| Reviewer Role | ROLE_REVIEWER |
| Login Endpoint | /api/auth/login |
| Logout Endpoint | /api/auth/logout |
| Session Endpoint | /api/auth/session |
| CSRF Endpoint | /api/auth/csrf |
| Fetch Credentials | same-origin |

### Reviewer Login

    POST /api/auth/login

Content-Type:

    application/json

Example request:

```json
{
    "username": "reviewer",
    "password": "example-password"
}
```

Successful response — HTTP 200:

```json
{
    "authenticated": true,
    "username": "reviewer",
    "roles": [
        "ROLE_REVIEWER"
    ]
}
```

The implemented login accepts the JSON credentials and establishes a session. Fetch a fresh CSRF token after successful login; the token is invalidated by the authentication strategy.

Actual passwords must not be committed to GitHub.

### Check Session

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

Logout must invalidate the authenticated session.

### Private Reviewer Access

- Document upload.
- Document retrieval.
- PDF page extraction results.
- Item creation.
- Item editing.
- Evidence management.
- Publishing.

### Public Access

- Published record search.
- Published item details.
- Published JSON export.
- Reviewer login entry point.

The backend must independently enforce all
authorization requirements.

Hiding private frontend navigation does not
replace backend security.

---

## 25. CSRF Protection

Endpoint:

    GET /api/auth/csrf

Example response:

```json
{
    "headerName": "X-CSRF-TOKEN",
    "token": "generated-csrf-token"
}
```

The frontend must include the CSRF token in
state-changing requests:

- POST
- PUT
- DELETE

A CSRF token must be retrieved before login
and protected modifying requests.

The frontend must retrieve a fresh token after
authentication changes when required by
Spring Security.

Example:

```javascript
const response = await fetch("/api/auth/csrf", {
    credentials: "same-origin"
});

const csrf = await response.json();

await fetch("/api/reviewer/items/1/publish", {
    method: "POST",
    credentials: "same-origin",
    headers: {
        [csrf.headerName]: csrf.token
    }
});
```

Invalid or missing required CSRF tokens must
be rejected by the backend.

---

## 26. Validation Requirements

| Field or Operation | Validation |
| --- | --- |
| city | Required, maximum 100 characters |
| meetingDate | Valid YYYY-MM-DD date |
| stableSourceId / meetingSourceUrl | At least one nonblank identity value; optional URL must be absolute HTTP(S), no user-info credentials |
| officialUrl | Required HTTP or HTTPS URL, maximum 2048 characters |
| documentType | Accepted enum |
| file | Valid PDF |
| File Size | Maximum 25 MiB |
| meetingId | Existing meeting |
| officialItemNumber | Required, maximum 50 characters, unique within meeting |
| title | Required, maximum 500 characters |
| topic | Required, maximum 100 characters |
| decisionStatus | Accepted enum and qualifying evidence |
| decisionSummary | Optional, maximum 2000 characters |
| residentGuidanceUrl | Optional HTTP or HTTPS URL, maximum 2048 characters |
| documentId | Existing document |
| pageNumber | Positive integer |
| pageOrSection | Required, maximum 50 characters |
| excerpt | Required, non-empty |
| sourceType | Accepted enum consistent with official source |
| Duplicate Upload | SHA-256 content detection |
| Evidence Consistency | Valid item and document relationships |
| Publication | Authorized reviewer and validated record |
| Public Search | Published records only |
| Public Details | Published records only |
| JSON Export | Published records only |

The pageOrSection field supports both page
numbers and named sections.

Examples:

- Page 3
- 3
- Section 2.1
- Appendix A

The frontend may reject invalid standalone numeric
page references such as zero, negative numbers
or fractional page numbers.

Named sections must remain supported.

The backend remains authoritative for validation.

---

## 27. HTTP Status Codes

| Status | Meaning |
| --- | --- |
| 200 | Successful request |
| 201 | Resource created |
| 400 | Invalid input or insufficient evidence |
| 401 | Authentication required or invalid login |
| 403 | Access denied or invalid CSRF token |
| 404 | Resource not found |
| 409 | Data conflict or duplicate item |
| 413 | File exceeds upload limit |
| 415 | Unsupported file type |
| 500 | Internal server error |

PDF content reuse and replacement conflicts follow §12. The implemented code returns HTTP 200 for an existing association, HTTP 201 for a new association and HTTP 409 for changed bytes at an existing association.

Duplicate item creation within the same meeting
must return HTTP 409.


Reviewer item error handling is implemented:

- HTTP 400 — `VALIDATION_ERROR` for invalid request values.
- HTTP 404 — `NOT_FOUND` for nonexistent items or meetings.
- HTTP 409 — `ITEM_CONFLICT` for duplicate official item numbers within the same meeting.

Sequential duplicate rejection has been verified. Concurrent duplicate submissions still require database constraint exception handling verification.

Evidence-specific error handling has been implemented and locally verified in Phase 14.

---

## 28. Standard Error Response

Unsuccessful requests should return a consistent
JSON structure.

Example:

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

### Application Error Codes

| HTTP Status | Error Code |
| --- | --- |
| 400 | VALIDATION_ERROR |
| 400 | INVALID_DECISION_STATUS |
| 400 | INSUFFICIENT_EVIDENCE |
| 401 | UNAUTHORIZED (authentication required or invalid login) |
| 403 | FORBIDDEN (access denied or invalid CSRF token) |
| 404 | NOT_FOUND |
| 409 | DUPLICATE_ITEM |
| 409 | DOCUMENT_METADATA_CONFLICT |
| 409 | DOCUMENT_CONTENT_CONFLICT |
| 409 | MEETING_IDENTITY_CONFLICT |
| 413 | FILE_TOO_LARGE |
| 415 | INVALID_FILE_TYPE |
| 500 | INTERNAL_SERVER_ERROR |

The errors object may be empty when an error
is not associated with a particular field.

When an upload attempts to replace the PDF bytes for an existing document
association, the implemented handler returns HTTP 409 with the standard error envelope. Code: `DOCUMENT_CONTENT_CONFLICT`, which distinguishes immutable PDF-content
conflicts from document metadata conflicts. Example:

```json
{
    "success": false,
    "status": 409,
    "code": "DOCUMENT_CONTENT_CONFLICT",
    "message": "This document association already has different PDF content."
}
```

The response must not imply that the existing PDF or evidence was changed.

When `stableSourceId` and `meetingSourceUrl` resolve to different existing
meetings, return HTTP 409 using this same error envelope with code
`MEETING_IDENTITY_CONFLICT`. The response must not imply a document association
was created or changed.

The backend must not expose stack traces,
database credentials or sensitive internal
information in public error responses.

---

## 29. Frontend Integration

For local integration, serve the existing `frontend/` directory through Spring Boot using the README startup command. Use `http://localhost:8080/index.html`, not Live Server, so relative `/api` requests, session cookies and CSRF share the same origin.


Current browser workflow: sign in → upload with stableSourceId or meetingSourceUrl → display returned association IDs and duplicate/extraction status → inspect/refresh pages using the returned `documentId` → inspect in Review.

Document listing, document metadata retrieval, reviewer item listing, individual item retrieval, draft creation and item updates are implemented and verified at the backend API level.

The frontend is integrated with these additional endpoints. Backend API behavior has been verified through automated tests and runtime API checks. Local browser verification has covered reviewer authentication, document workflows, draft creation, evidence management, publication, public search, item details and JSON export. Coordinated team acceptance remains pending.

Evidence management and publication endpoints are implemented and tested.

Public search, public item details and JSON export have been implemented and locally verified.

The frontend uses the integrated backend routes directly. No sample data is substituted for backend results.


The frontend uses the Fetch API and relative
same-origin REST endpoints.

### API Configuration

```javascript
const API_BASE_URL = "/api";
```

### JSON Requests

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

if (!response.ok) {
    throw new Error(data.message);
}
```

### PDF Upload Requests

```javascript
const formData = new FormData();

formData.append("city", city);
formData.append("meetingDate", meetingDate);
// At least one identity value is required. Include meetingSourceUrl when
// available, including alongside stableSourceId so it is retained separately.
if (stableSourceId) {
    formData.append("stableSourceId", stableSourceId);
}
if (meetingSourceUrl) {
    formData.append("meetingSourceUrl", meetingSourceUrl);
}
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

if (!response.ok) {
    throw new Error(data.message);
}
```

The browser automatically generates the
multipart Content-Type and boundary.

Do not manually assign the Content-Type header
when sending FormData.

---

## 30. Frontend Screens

### Public Search — search.html

- Search published items.
- Filter by keyword.
- Filter by city.
- Filter by topic.
- Filter by meeting date.
- Filter by decision status.
- Display published results.
- Navigate to item details.
- Export published JSON records.

### Reviewer Login — login.html

- Collect reviewer credentials.
- Retrieve CSRF token.
- Submit authentication request.
- Verify reviewer session.
- Redirect authorized reviewers.
- Display authentication errors.

### Document Upload — upload.html

- Collect document metadata.
- Upload PDF files.
- Validate PDF size and type.
- Display extraction status.
- Display duplicate content feedback.
- Display extracted pages.
- Navigate to the review screen.

### Review and Publish — review.html

- Retrieve existing items.
- Create draft records.
- Edit item information.
- Enter decision summaries.
- Select decision status.
- Filter available evidence documents.
- Inspect extracted PDF pages.
- Add, edit and remove evidence.
- Open official documents.
- Enter resident guidance URLs.
- Save drafts.
- Publish validated records.

### Public Item Details — details.html

- Display published item information.
- Display decision status.
- Display decision summary.
- Display supporting evidence.
- Display official source links.
- Display resident guidance separately.

---

## 31. Application Workflow

1. Reviewer opens the login page.
2. Frontend retrieves a CSRF token.
3. Reviewer submits valid credentials.
4. Backend establishes the reviewer session.
5. Reviewer uploads an official PDF.
6. Backend validates the file.
7. Backend calculates the SHA-256 hash.
8. Backend checks for existing PDF content.
9. Backend preserves the official source association.
10. Backend extracts or reuses PDF page text.
11. Backend returns document and meeting identifiers.
12. Frontend displays upload and extraction results.
13. Reviewer creates a draft item.
14. Reviewer inspects official supporting evidence.
15. Reviewer adds evidence records.
16. Reviewer enters an optional decision summary.
17. Reviewer selects the supported decision status.
18. Reviewer saves changes.
19. Backend validates the record.
20. Reviewer publishes the validated item.
21. Published records appear in public search.
22. Residents view published item details.
23. Residents export published JSON records.

Manual evidence entry remains available if
automatic PDF extraction fails.

---

## 32. Testing and Acceptance Criteria

### Frontend Testing

- JavaScript files load correctly.
- Responsive desktop and mobile layouts.
- Navigation functions correctly.
- Form validation works.
- Field length restrictions work.
- Error messages are readable.
- First-time users can navigate the application.

### Authentication Testing

- Valid reviewer login succeeds.
- Invalid credentials are rejected.
- Unauthorized reviewer requests are rejected.
- Invalid CSRF requests are rejected.
- Logout invalidates the session.

### Document Testing

- Valid PDF upload succeeds.
- Invalid file types are rejected.
- Oversized files are rejected.
- SHA-256 detects identical content.
- Duplicate content does not require unnecessary extraction.
- Different official URLs are preserved.
- Different valid meeting associations are preserved.
- Extracted pages have positive page numbers.
- Extraction failure supports manual evidence entry.

### Item and Evidence Testing

- New records default to draft.
- New records default to not_verified.
- Duplicate item numbers within a meeting are rejected.
- Decision summaries can be saved and retrieved.
- Summary length validation works.
- Multiple evidence sources can be linked.
- Evidence can be edited and removed.
- Official source links remain accessible.
- Valid cross-meeting evidence is accepted when the item and document
  references exist; the API and database do not reject it solely because the
  document belongs to another meeting.
- Reviewers can verify a cross-meeting evidence source using its associated
  meeting, original official URL, page/section and excerpt.
- Unsupported approval is rejected.
- Published records remain valid after modifications.

### Public Access Testing

- Published records appear in public search.
- Search filters return relevant results.
- Published item details are accessible.
- Decision summaries display correctly.
- Resident guidance remains separate.
- JSON export includes published records only.
- Draft records are excluded from public search.
- Draft records are excluded from JSON export.
- Draft records are inaccessible through public details.

### Project Acceptance Requirements

- Three real Dublin council items from two meetings.
- Winter storm preparation item from the December 1 meeting.
- Official Storm Preparedness resident guidance link.
- An item with an unverified outcome.
- An approved item supported by official meeting minutes.
- Multiple supporting evidence sources.
- First-time user testing.
- Complete workflow testing.
- Automated tests.
- Working staging deployment.

Actual demonstration records must use verified
official Dublin council sources.

---

## 33. Two-Week Sprint

### Week 1 — Upload-to-storage milestone

Official scope: agree on data fields and decision status rules, wire source upload through to storage, and seed the Dublin fixtures.

- Agreed: API fields, decision status rules and Database V2 design.
- Implemented: frontend reviewer login, document upload with meeting identity, duplicate feedback and extracted-page retrieval.
- Included in Database V2: schema/migrations, PDF upload and storage APIs, reviewer authentication and V2-compatible Dublin seed SQL. Michael confirmed that the database/backend foundation is ready.
- Frontend verification: six mocked frontend tests passed. These do not exercise real PDF storage or PostgreSQL.

**Remaining Week 1 verification:** coordinate a live frontend-to-backend-to-database test together using an agreed disposable test environment.

| Team member | Assigned role in live testing |
| --- | --- |
| Edward — Backend | Verify Spring Boot API communication, reviewer authentication, upload and page retrieval responses. |
| Michael — Database | Verify database persistence and the Dublin fixture/association records in the agreed test environment. |
| Sam — Frontend | Perform PDF upload, page retrieval and duplicate feedback through the frontend and capture supporting evidence. |

Use the same-origin Spring Boot setup and browser smoke-test procedure in [README.md](README.md). Firebase is a static frontend preview and is not connected to Spring Boot. After successful live verification, review the integrated changes before merging into main.

### Week 2 — Complete the workflow

- Add reviewer item and evidence management, decision summary handling and publication rules.
- Implement and integrate document list/detail routes, public published search and details, and JSON export.
- Perform first-time user and complete workflow testing, including published-only access and unsupported approval rejection.
- Deploy the demo to staging and prepare the final demonstration.

---

## 34. Repository and Development Workflow

Repository:

https://github.com/Samp0603/city-decisions-tracker

### Branches

| Branch | Purpose |
| --- | --- |
| main | Shared stable City Decisions Tracker application |
| computer-basics-recap | Preserved previous internship project |
| feature/frontend | Sam's frontend development |
| feature/backend-initialization | Backend foundation |
| feature/document-upload | Backend document upload development |
| feature/database-completion | Database V2 and document/authentication API foundation |

Backend and database branch names may be adjusted
by their respective developers.

### Development Workflow

1. Create a feature branch from main.
2. Develop assigned components independently.
3. Test changes locally.
4. Commit changes to the feature branch.
5. Push the feature branch to GitHub.
6. Create a pull request.
7. Review affected API and database changes.
8. Complete integration testing.
9. Merge approved changes into main.

Developers must communicate changes affecting
shared endpoints, field names, validation rules
or response structures.

Avoid direct changes to main during feature
development.

Do not force-push shared branches.

---

## 35. Project Handoff

Required deliverables:

- Shared GitHub repository.
- README with setup and deployment instructions.
- Updated API_Contract.md.
- Frontend source code.
- Backend source code.
- Database schema and migrations.
- Official public-source fixtures.
- Automated tests.
- User and workflow testing evidence.
- Staging deployment link or demonstration recording.
- Individual contribution evidence.

Required contribution evidence must be submitted
through NexGenKlick for supervisor review.

---

## 36. Project Exclusions

The following are outside the initial project scope:

- Live alerts.
- Real resident data.
- Chatbot functionality.
- Automatic publication.
- Multi-city rollout.
- NexGenKlick application integration.
- Automated web crawling.
- Optical character recognition (OCR).

---

## 37. Contract Approval and Outstanding Decisions

Implementation status reflects the Database V2 foundation at commit `5439ec0`, frontend integration at commit `5f0f1b6`, Windows PDF storage compatibility at commit `c2eed67`, backend workflow implementation through commit `5bf37c5`, and local system integration verification at commit `bce67c5`. Database V3 and V4 migrations were incorporated from Michael's verified commit `52701d7`.

Backend Phases 12–17 have been implemented and locally verified through targeted automated tests and runtime API checks. Phase 18 regression verification passed 317 distinct backend tests across two runs, with zero failures and zero errors. All six frontend automated integration tests passed. Michael subsequently reported a separate successful regression run of 317 tests with zero failures, errors or skips.

Local browser workflow verification and isolated Dublin fixture reconciliation have been completed. Phase 19.3 independently verified Flyway V3 and V4 against a restored copy of the existing V2 integration database. All four migrations succeeded, application health was UP, and all four populated table fingerprints matched the original database. Phase 19.5.3 completed the original integration document provenance investigation, confirming one incorrect document association and matching extracted text fingerprints for the November 17 minutes despite a binary fingerprint discrepancy. Controlled cleanup of the incorrect document association, approval to upgrade the original integration database, and coordinated team acceptance remain outstanding.

### Agreed Design Directions

- Shared `pdf_contents` and canonical `pdf_content_pages` keyed by SHA-256.
- Preservation of distinct document associations, original official URLs,
  meeting associations, and existing document IDs.
- Document association uniqueness by meeting, normalized official URL, and
  document type.
- Meeting identity by `(city, stableSourceId)`, falling back to
  `(city, normalized meetingSourceUrl)`; meeting date is descriptive.
- Separate meeting `meetingSourceUrl` and document `officialUrl`; no mandatory
  `sourceSystem` field.
- Document-based page retrieval with shared canonical pages and no public
  page-row ID.
- Immutable PDF content; HTTP 409 when an existing association receives
  different bytes; document versioning deferred.
- Cross-meeting evidence permitted at database level, subject to reviewer
  verification.
- Positive PDF page numbers.
- Consistent enum values.
- Mandatory foreign key constraints.
- snake_case database naming.
- camelCase JSON naming.
- Default publication state of draft.
- Default decision status of not_verified.
- Consistent validation and field lengths.
- Consistent API error structures.
- Session-based Spring Security authentication.
- CSRF protection.
- Separate feature branches and pull requests.

### Implemented and Agreed Details

- Apache PDFBox text extraction, SHA-256 duplicate handling and reviewer session authentication are implemented.
- decisionSummary is agreed as optional VARCHAR(2000) with a NULL default; reviewer item APIs have been implemented and locally verified in Phase 13.
- Same-origin local frontend hosting through Spring Boot and a 25 MiB PDF upload limit.
- Remaining published-record editing policy: confirm whether editing returns a record to draft.

### Outstanding Confirmations

- Complete coordinated team browser verification of reviewer authentication, CSRF protection, PDF upload, 200/201 duplicate outcomes, 409 conflict feedback, PDF extraction and page retrieval using the agreed isolated test environment.
- Verify actual database persistence, physical PDF storage integrity and supporting evidence as part of the coordinated workflow.
- Document listing/detail, reviewer item management, reviewer evidence management, decision status validation, publication, public search/detail and JSON export backend APIs have been implemented and locally verified through Phases 12–17.
- Reviewer Item Management verification completed: 20 successful runtime API checks and 14 successful automated service unit tests.
- Integrate and verify the implemented backend APIs with the frontend, including document selection, reviewer item management, evidence management, publication, public search, item details and JSON export.
- Confirm cross-meeting evidence selection, official source provenance and evidence accuracy throughout the complete reviewer workflow.
- Confirm published-record editing behaviour, automatic return to draft and decision status revalidation through the integrated frontend.
- Verify concurrent duplicate handling and execute the complete backend regression suite in an isolated test environment.
- Verify that document page retrieval through `documentId` returns shared PDF pages without requiring a page-row ID.
- Verify public JSON export through the browser, including filter consistency, download behaviour and exclusion of draft records.
- Evaluate large-export performance and document any remaining implementation limitations.
- Complete coordinated team acceptance testing and record supporting verification evidence before final integration approval.

### Final Approval

Database architecture decisions are approved by Michael on 2026-12-16 and recorded in `docs/DATABASE_DESIGN_DECISIONS.md`. Authentication, document, reviewer item and evidence management, publication, public search, item details and JSON export endpoints are implemented and locally verified. Isolated Flyway V3 and V4 migration verification was successfully completed on December 28, 2026. Coordinated team acceptance and explicit approval to upgrade the original integration database remain pending. This documentation revision does not authorize changes to the original database.

The team has agreed on the overall design direction.

Final approval requires confirmation of the remaining
implementation details and successful integration testing.

All example IDs, item numbers, URLs, summaries and
evidence excerpts in this document are illustrative.

Actual published demonstration records must use
verified official Dublin council documents.


---

## Phase 15 - Decision Status Validation and Publication

### Implementation Status

- Status: Implemented and tested
- Branch: feature/backend-workflow
- Verification date: December 24, 2026

### Backend Components

- DecisionStatusValidationService
- InsufficientEvidenceException
- GlobalExceptionHandler
- ReviewerItemService
- ReviewerEvidenceService
- ItemPublicationService
- ItemPublicationResponse
- ReviewerItemController

### Centralized Decision Status Validation

Decision status validation is centralized in
DecisionStatusValidationService and reused by reviewer
item management, evidence management and publication.

| Decision Status | Eligible Supporting Evidence |
|---|---|
| scheduled | agenda |
| recommended | staff_report |
| discussed | minutes or official_discussion_record |
| approved | minutes or official_action_record |
| not_verified | No specific source type required |

Source-type eligibility does not establish factual accuracy.
Reviewers must inspect the actual evidence before assigning
a decision status or publishing an item.

An agenda or staff report alone cannot establish approval.

### Reviewer Item Creation

POST /api/reviewer/items

New items must initially have the decision status
not_verified because no evidence has been attached.

New items are created with publicationState set to draft.

Requests containing unsupported decision statuses
are rejected with HTTP 400 and the error code
INSUFFICIENT_EVIDENCE.

### Reviewer Item Updates

PUT /api/reviewer/items/{id}

The requested decision status is validated against
the item's existing evidence before changes are saved.

Unsupported decision statuses are rejected without
saving the requested changes.

Material changes to published items return them to draft
for further reviewer verification.

### Evidence Revalidation

Adding, modifying or removing evidence triggers
decision status revalidation.

If the current decision status is no longer supported,
it is automatically downgraded to not_verified.

Evidence changes to published items return them to draft.

An unchanged evidence update does not alter the
publication state.

Evidence attachment does not automatically promote
the decision status.

Cross-meeting evidence remains permitted, subject
to reviewer verification.

### Publication Endpoint

POST /api/reviewer/items/{id}/publish

Implementation status: Implemented and tested.

Authentication: Reviewer session required.

CSRF protection: Required.

Request body: None.

### Publication Requirements

Before publication, the backend validates:

- Positive item ID.
- Existing item and associated meeting.
- Required official item number, title and topic.
- Valid decision status and publication state.
- Decision summary length of at most 2000 characters.
- Valid resident guidance URL, when supplied.
- At least one evidence record.
- Valid evidence ownership and document relationship.
- Required evidence page or section and excerpt.
- Valid evidence source type.
- Valid evidence official URL.
- Supporting evidence eligibility for the decision status.

An item with decisionStatus set to not_verified may
be published if the reviewer has verified its information
and evidence, even when the final decision outcome
remains unknown.

Publication does not automatically change the
decision status to approved.

### Successful Publication Response

HTTP 200 OK

```json
{
  "success": true,
  "itemId": 1,
  "publicationState": "published",
  "message": "Item published successfully."
}
```

Repeated valid publication requests return HTTP 200
without unnecessarily saving the item again.

### Insufficient Evidence Response

HTTP 400 Bad Request

```json
{
  "success": false,
  "status": 400,
  "code": "INSUFFICIENT_EVIDENCE",
  "message": "Insufficient supporting evidence for decision status: approved.",
  "errors": {
    "decisionStatus": "Supporting evidence is required for status: approved"
  }
}
```

### Publication HTTP Status Codes

| HTTP Status | Description |
|---|---|
| 200 | Successful or repeated valid publication |
| 400 | Invalid item information or insufficient evidence |
| 401 | Unauthenticated request |
| 403 | Unauthorized access or invalid CSRF token |
| 404 | Item not found |

Authentication and authorization failure responses
require additional runtime verification.

### Recommended Reviewer Workflow

1. Create an item with decisionStatus set to not_verified.
2. Attach supporting evidence.
3. Inspect and verify the evidence.
4. Update the decision status when supported.
5. Review the item information and evidence.
6. Explicitly request publication.
7. Revalidate and republish after material changes.

### Verification Results

| Test Class | Passed | Failed |
|---|---:|---:|
| DecisionStatusValidationServiceTest | 15 | 0 |
| ItemPublicationServiceTest | 17 | 0 |
| ReviewerEvidenceServiceTest | 14 | 0 |
| ReviewerItemServiceTest | 14 | 0 |
| Total | 60 | 0 |

Consolidated runtime API verification:

- Tests passed: 15
- Tests failed: 0
- Temporary test data removed: Yes
- Remaining temporary test items: 0
- Remaining temporary test evidence: 0

Backend compilation:

- Production source files: 79
- Test source files: 27
- Build status: BUILD SUCCESS

### Outstanding Integration Considerations

- Frontend publication workflow integration.
- Explicit reviewer verification tracking.
- Semantic accuracy and relevance of supporting evidence.
- Concurrent modification and publication protection.
- Alignment with the shared URL validator.
- Additional authentication and authorization testing.
- Full backend regression testing.
- Team confirmation of automatic downgrade and
  return-to-draft policies.

### Next Development Phase

Phase 16 - Public Search and Item Details.

Only published items will be exposed through the
public item search and detail endpoints.

---

---

## Phase 16 - Public Search and Public Item Detail Implementation

Implementation date: December 24, 2026

Implementation status: Completed and locally verified.

### 1. Implemented Endpoints

| Method | Endpoint | Access | Success Status |
|---|---|---|---|
| GET | /api/items | Public | 200 OK |
| GET | /api/items/{id} | Public | 200 OK |

Both endpoints are accessible without reviewer authentication.

Only items with publicationState equal to published
are exposed through the public APIs.

### 2. Public Search Filters

GET /api/items supports the following optional query parameters:

| Parameter | Type | Matching Behaviour |
|---|---|---|
| keyword | String | Case-insensitive substring matching |
| city | String | Case-insensitive exact matching |
| topic | String | Case-insensitive exact matching |
| meetingDate | LocalDate | Exact date matching (YYYY-MM-DD) |
| decisionStatus | String | Exact decision status matching |

Search behaviour:

- All supplied filters are combined using AND logic.
- Keyword searches match item titles, topics and evidence excerpts.
- Decision summaries are not included in keyword matching.
- Blank string filters are treated as absent.
- Leading and trailing whitespace is removed.
- Percent and underscore characters are treated as literal characters.
- Multiple matching evidence records do not produce duplicate items.
- Results are ordered by meeting date descending, then item ID ascending.
- Searches with no matching records return HTTP 200 with
  totalResults equal to 0 and an empty items array.
- Pagination is not implemented in the current phase.

Supported decisionStatus values:

- scheduled
- recommended
- discussed
- approved
- not_verified

### 3. Public Search Response

The public search endpoint returns:

- totalResults
- items

Each item contains:

- id
- city
- meetingDate
- officialItemNumber
- title
- topic
- decisionStatus
- publicationState

Detailed evidence and internal storage information
are excluded from search summaries.

### 4. Public Item Detail Response

GET /api/items/{id} returns:

- id
- meetingId
- city
- meetingDate
- officialItemNumber
- title
- topic
- decisionStatus
- publicationState
- decisionSummary
- residentGuidanceUrl
- evidence

Each evidence record contains:

- id
- documentId
- officialUrl
- pageOrSection
- excerpt
- sourceType

Optional decisionSummary and residentGuidanceUrl
values may be null.

Missing items and unpublished items return HTTP 404.

Internal PDF storage paths, storage keys and file
hashes are not exposed.

### 5. Input Validation

- Item IDs must be positive.
- Keyword length must not exceed 500 characters.
- City length must not exceed 100 characters.
- Topic length must not exceed 100 characters.
- Meeting dates must use YYYY-MM-DD format.
- Decision status must be one of the supported values.
- Invalid input returns HTTP 400 using the existing
  API error response structure.

### 6. Backend Implementation

Implemented components:

- PublicItemController
- PublicItemService
- PublicItemSpecification
- PublicSearchFilter
- PublicItemSummaryResponse
- PublicItemListResponse
- PublicItemDetailResponse
- PublicEvidenceResponse

ItemRepository now extends JpaSpecificationExecutor<Item>.

Dynamic JPA Specifications construct query predicates
only for supplied filters.

This implementation replaces the original
nullable-parameter JPQL search query, which caused
PostgreSQL parameter-type errors.

An EXISTS subquery is used for evidence keyword
matching to prevent duplicate item results.

Public item detail retrieval uses a
publication-restricted repository query.

The service operates within read-only transactions.

### 7. Security and Database Compatibility

- Public search and detail endpoints do not
  require authentication.
- Draft items remain inaccessible through public endpoints.
- Existing reviewer authentication and authorization
  remain unchanged.
- No database schema migration was required.
- Existing document storage and extraction workflows
  remain unchanged.

### 8. Verification Results

Verification date: December 24, 2026.

| Verification | Result |
|---|---|
| Production compilation | 87 source files compiled successfully |
| PublicSearchFilterTest | 12 passed |
| PublicItemServiceTest | 11 passed |
| Consolidated public search runtime verification | 16 passed |
| Public item detail retrieval | Passed during initial runtime verification |
| Draft item access restriction | Passed |
| Invalid input handling | Passed |
| Anonymous reviewer endpoint restriction | Passed |
| PostgreSQL parameter-binding correction | Verified |
| Temporary test data cleanup | Completed |

The initial runtime search failures were traced to
PostgreSQL parameter typing in the nullable-parameter
JPQL query.

After replacing that query with dynamic JPA
Specifications, all 16 consolidated search runtime
checks passed.

The updated service unit tests verify repository
delegation and response mapping. Actual search
predicate behaviour was verified against the local
PostgreSQL integration database.

### 9. Temporary Test Data Cleanup

Testing used synthetic published and draft items
and two synthetic evidence records.

The temporary records were removed from
city_decisions_tracker_integration using a guarded
database transaction.

Final verification:

- Remaining temporary items: 0
- Remaining temporary evidence records: 0

The cleanup did not target meetings, documents,
PDF contents or extracted pages.

### 10. Outstanding Activities

- Public JSON export endpoint implementation completed in Phase 17.
- Frontend integration and end-to-end verification.
- Full application regression testing.
- Final team integration and acceptance verification.
- Pagination and search performance optimization if required.

---

## Phase 17 - Public JSON Export API Implementation

**Implementation date:** December 25, 2026

**Implementation status:** Implemented and locally verified

**Development branch:** feature/backend-workflow

### 1. Endpoint

GET /api/items/export

The endpoint allows anonymous public users to download
published city decision records in JSON format.

Authentication and CSRF tokens are not required for this
read-only public endpoint.

### 2. Supported Search Filters

The export endpoint supports the same optional query
parameters as the public search endpoint:

| Parameter | Type | Description |
|---|---|---|
| keyword | String | Matches item title, topic or evidence excerpt |
| city | String | Case-insensitive city match |
| topic | String | Case-insensitive topic match |
| meetingDate | LocalDate | Meeting date in YYYY-MM-DD format |
| decisionStatus | String | Supported decision status value |

All supplied filters are combined using AND conditions.

Keyword matching is case-insensitive. SQL wildcard
characters are escaped by the shared search filter logic.

When no filters are supplied, all published items are
included in the export.

Draft items are excluded from all public exports.

### 3. HTTP Response

Successful requests return HTTP 200 with the following
response headers:

Content-Type: application/json

Content-Disposition: attachment; filename="city-decisions.json"

The suggested download filename is city-decisions.json.

### 4. JSON Response Structure

The export response contains:

- totalResults: Number of exported items.
- items: Array of complete public item detail responses.

Each exported item includes:

- id
- meetingId
- city
- meetingDate
- officialItemNumber
- title
- topic
- decisionStatus
- publicationState
- decisionSummary
- residentGuidanceUrl
- evidence

Each supporting evidence record includes:

- id
- documentId
- officialUrl
- pageOrSection
- excerpt
- sourceType

Internal storage paths, PDF storage keys and reviewer-only
information are not included in the public response DTO.

When no records match the supplied filters, the endpoint
returns HTTP 200 with the following response:

```json
{
    "totalResults": 0,
    "items": []
}
```

### 5. Example Requests

Export all published items:

GET /api/items/export

Export published items for Dublin:

GET /api/items/export?city=Dublin

Export items matching a keyword:

GET /api/items/export?keyword=storm

Export published items with approved decision status:

GET /api/items/export?decisionStatus=approved

Export using combined filters:

GET /api/items/export?city=Dublin&decisionStatus=approved

### 6. Implementation Components

The following components were created or extended:

- PublicItemExportResponse.java
- PublicItemService.java
- PublicItemController.java
- PublicItemExportServiceTest.java

PublicItemExportResponse provides an immutable item list
and validates that totalResults matches the list size.

PublicItemService.exportItems() reuses the existing
findPublishedItems() and toDetailResponse() methods.

The existing PublicItemSpecification is reused to ensure
consistent filtering and publication rules between public
search and JSON export.

No new repository queries, database migrations or security
configuration changes were required.

### 7. Validation and Error Handling

The export endpoint reuses existing public search
validation and centralized exception handling.

Invalid decision status values and invalid meeting dates
return HTTP 400.

Existing search filter length restrictions also apply
to the export endpoint.

Valid requests with no matching records return HTTP 200
with an empty items array.

### 8. Automated Verification

Production compilation:

- Production source files: 88
- Compilation result: BUILD SUCCESS
- Compilation errors: 0

Targeted automated test class:

PublicItemExportServiceTest

Test execution results:

- Tests executed: 9
- Tests passed: 9
- Failures: 0
- Errors: 0
- Skipped: 0
- Build result: BUILD SUCCESS

The automated tests cover:

- Complete public item detail mapping.
- Specification-based repository delegation.
- Empty export responses.
- Optional null fields.
- Multiple supporting evidence records.
- Null search filter rejection.
- Immutable export lists.
- Inconsistent result count rejection.
- Null export list rejection.

### 9. Runtime Verification

The export endpoint was verified against the local
Spring Boot application on port 8080 using the PostgreSQL
city_decisions_tracker_integration database.

Consolidated runtime results:

- Total checks: 24
- Passed: 24
- Failed: 0

Verified behaviour:

1. Anonymous HTTP 200 access.
2. JSON content type.
3. Correct download filename.
4. Published item inclusion.
5. Draft item exclusion.
6. Published-only records.
7. Accurate result count.
8. Meeting ID inclusion.
9. Decision summary inclusion.
10. Resident guidance URL inclusion.
11. Supporting evidence inclusion.
12. Official source URL inclusion.
13. Keyword filtering.
14. Evidence keyword filtering.
15. City filtering.
16. Topic filtering.
17. Meeting date filtering.
18. Decision status filtering.
19. Combined filter behaviour.
20. Incompatible filters returning an empty response.
21. Empty export response.
22. Search and export result consistency.
23. Invalid decision status rejection.
24. Invalid meeting date rejection.

### 10. Temporary Test Data Cleanup

Runtime test identifier: 1798214370468

Temporary records:

- Published item ID: 7
- Draft item ID: 8
- Evidence ID: 6

The temporary records were removed using a guarded
PostgreSQL transaction.

Cleanup verification:

- Remaining temporary items: 0
- Remaining temporary evidence: 0
- Existing document ID 1: Preserved

No official documents, meetings, PDF files or extracted
document pages were targeted for deletion.

### 11. Outstanding Considerations

The following considerations were addressed during
Phase 18 local system integration:

- Backend regression testing.
- Frontend integration of the JSON download functionality.
- Browser-based JSON download verification.
- Search and export result consistency.
- Published record inclusion and draft record exclusion.
- UTF-8 character preservation in exported JSON files.

Remaining considerations:

- Large-export performance and memory usage evaluation.
- Potential bulk evidence retrieval optimization.
- Coordinated team acceptance and deployment verification.

The current export implementation retrieves supporting
evidence separately for each exported item.

The endpoint currently returns an unpaginated JSON
response, consistent with the initial export design.

### 12. Completion Status

Phase 17 backend implementation, targeted automated
testing, runtime verification and temporary data cleanup
have been completed successfully.

The public search, public item detail and JSON export
endpoints are now implemented and locally verified.

---

## Phase 18 — Final System Integration and Verification

**Verification Date:** December 25, 2026

**Integration Branch:** `integration/final-system-testing`

**Integration Merge Commit:** `2bade6e`

### 1. Objective

Phase 18 consolidates the frontend, backend and Database V2 implementations into an integrated application and verifies the complete reviewer and public workflows before coordinated team acceptance.

### 2. Integration Environment

- Java 21
- Spring Boot
- PostgreSQL 17.12
- Maven Wrapper
- Windows 11
- Integrated application running on port 8080
- Integration database: `city_decisions_tracker_integration`
- Isolated automated testing database: `city_decisions_tracker_test`
- Same-origin frontend and backend communication
- Separate automated testing and application PDF storage directories

### 3. Branch Integration

The frontend and backend implementations were consolidated into the `integration/final-system-testing` branch.

The integration preserved the Database V2 foundation, frontend navigation, authentication, PDF processing and backend workflow implementations through Phase 17.

API contract merge conflicts were resolved during integration.

### 4. Backend Regression Testing

The initial full backend regression test produced the following results:

| Metric | Result |
|---|---:|
| Total tests | 317 |
| Passed | 313 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 4 |
| Build status | SUCCESS |

The four skipped tests belonged to the Dublin fixture integration test class and required the `CITY_TRACKER_FIXTURE_DIR` environment variable.

The initial regression run completed successfully with no test failures or errors.

#### Dublin Fixture Integration Verification

After configuring the `CITY_TRACKER_FIXTURE_DIR` environment variable, the four previously skipped tests were executed separately.

| Metric | Result |
|---|---:|
| Tests executed | 4 |
| Passed | 4 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |
| Execution time | 3.787 seconds |

The fixture tests verified:

- Official Dublin agenda extraction: 7 pages.
- Official Dublin minutes extraction: 4 pages.
- Independent storage of both official PDFs.
- Reuse of identical PDF content.

Combined verification results across the two test runs:

- Total distinct tests passed: 317 of 317.
- Failures: 0.
- Errors: 0.
- Outstanding skipped tests: 0.

The frontend automated integration checks also passed all six tests, with no failures or skipped tests.

### 5. Frontend and Backend Integration

The following integrated capabilities were verified through the browser:

- Reviewer authentication and protected page access.
- Existing reviewer record selection.
- Draft item creation and editing.
- Official document selection.
- Extracted PDF page inspection.
- Supporting evidence creation and display.
- Decision status validation.
- Item publication.
- Public search and filtering.
- Public item detail display.
- Official source link presentation.
- JSON file download.
- Automatic return to draft following modification of a published item.

### 6. End-to-End Reviewer Workflow

A temporary integration test record was created using the Dublin City Council meeting agenda dated December 1, 2026.

Test record identifiers:

- Item ID: 9
- Meeting ID: 1
- Document ID: 1
- Evidence ID: 7
- Official item number: E2E-TEST-20261225-01
- Title: Integration Test — Winter Storm Preparation
- Topic: Emergency Preparedness Test

Supporting evidence was obtained from Page 5, Item 8.2 of the agenda.

The reviewer workflow demonstrated:

1. Creation of an unpublished draft.
2. Addition of supporting agenda evidence.
3. Rejection of an unsupported Approved decision status.
4. Successful update to Scheduled.
5. Successful publication.
6. Public visibility of the published item.
7. Automatic return to draft following modification.
8. Exclusion of the draft from public search and export.

The agenda establishes that the item was scheduled for consideration. It does not establish a final council decision.

### 7. Public Search and JSON Export

Browser-based verification confirmed:

- Anonymous access to public search.
- Successful keyword, city and decision status filtering.
- Correct display of matching published records.
- Accurate search result counts.
- Empty results for incompatible filters.
- Successful navigation to public item details.
- Supporting evidence and official source presentation.
- Successful JSON file download.
- Consistency between search and export results.
- Exclusion of unpublished records.
- Correct empty JSON export responses.
- Preservation of UTF-8 characters.

The exported JSON correctly included meeting information, decision status, publication state, decision summary, supporting evidence and official source URLs.

### 8. Security and Access Control

Anonymous endpoint verification produced the following results:

| Endpoint | HTTP Status | Result |
|---|---:|---|
| GET /api/reviewer/items | 401 | PASS |
| GET /api/documents | 401 | PASS |
| GET /api/documents/1/pages | 401 | PASS |
| GET /api/items | 200 | PASS |
| GET /api/items/export | 200 | PASS |
| GET /api/items/9 (while draft) | 404 | PASS |

These checks confirmed that reviewer resources require authentication while published public resources remain accessible without authentication.

Unpublished item details are not exposed through the public API.

### 9. CSRF Token Handling

An HTTP 403 authorization or CSRF error was encountered during browser-based reviewer testing.

The shared frontend API request handler, login handler and logout handler were inspected during integration testing. Existing CSRF token retrieval, caching and invalidation mechanisms were confirmed in the inspected code. No CSRF-specific code modification was made during Phase 18.

Reviewer operations subsequently succeeded during the observed workflow.

The precise root cause of the earlier intermittent browser error has not been conclusively established. A subsequent controlled security investigation completed on December 28, 2026, verified the authentication and CSRF token lifecycle through 11 successful targeted runtime checks in the isolated V4 environment.

The backend correctly rejected stale CSRF tokens, preserved authenticated sessions following rejected requests, accepted fresh tokens and invalidated sessions after logout. No security implementation changes were considered necessary based on the verified scenarios.

Focused browser-based reviewer save verification remains scheduled for Phase 19.6. Natural session expiration and the original intermittent failure have not been independently reproduced.

CSRF protection remains enabled.

### 10. Temporary Test Data Cleanup

The temporary end-to-end integration test records were removed using a guarded PostgreSQL transaction.

Cleanup results:

- One temporary evidence record deleted.
- One temporary item record deleted.
- Transaction committed successfully.

The cleanup targeted item ID 9 and its associated test evidence.

Official documents, meetings, stored PDF files and extracted document pages were not targeted for deletion.

### 11. Outstanding Considerations

- Coordinated team acceptance.
- Independent database and official source provenance confirmation.
- Final deployment and shared environment verification.
- Large-export performance and memory usage evaluation.
- Concurrent modification and duplicate submission considerations.
- Further CSRF token lifecycle verification.
- Frontend responsiveness and evidence table column presentation improvements.
- Final documentation and handover approval.

### 12. Completion Status

The integrated application has successfully demonstrated the core reviewer and public workflows in the local development environment.

The frontend, backend and database components have demonstrated functional interoperability.

Local verification does not constitute final production readiness or coordinated team acceptance.

Final approval remains subject to joint verification by the frontend, backend and database team members and the project coordinator.

---

## Phase 19.3 — Database Migration Verification

### Verification Date

December 28, 2026

### Objective

Independently verify the compatibility of Michael's V3 and V4
Flyway migrations with the existing V2 integration database
without modifying the original database or its stored records.

### Verification Environment

- Source integration commit: `bce67c5`
- Migration source commit: `52701d7`
- Verification branch: `verification/v3-v4-migrations`
- Java: 21.0.6
- Spring Boot: 4.2.0
- PostgreSQL: 17.12
- Verification database: `city_decisions_tracker_migration_test`
- Verification application port: 8082
- Database backup format: PostgreSQL custom format
- Database backup size: 35,678 bytes
- Database restoration exit code: 0

### Flyway Migration Results

| Version | Description | Checksum | Result |
| --- | --- | --- | --- |
| V1 | Create core schema | -700134485 | SUCCESS |
| V2 | Shared PDF content and identity keys | -149604336 | SUCCESS |
| V3 | Reconcile meeting and document schema | -1749419245 | SUCCESS |
| V4 | Reconcile URL normalizer | 590071189 | SUCCESS |

All four migrations were successfully validated. V3 and V4
were applied to the restored V2 database without migration
errors or checksum repair.

The final database schema version is V4.

### Record Preservation Results

| Table | Before | After | Result |
| --- | --- | --- | --- |
| meetings | 2 | 2 | PASS |
| documents | 3 | 3 | PASS |
| pdf_contents | 3 | 3 | PASS |
| pdf_content_pages | 12 | 12 | PASS |
| items | 0 | 0 | PASS |
| evidence | 0 | 0 | PASS |

### Database Fingerprint Verification

| Table | Matching MD5 fingerprint | Result |
| --- | --- | --- |
| meetings | 664b4571c5f223fec7336dd2462cf656 | PASS |
| documents | ec015a962f203263696e7180aee685fc | PASS |
| pdf_contents | e0fa274da33a4881def8743bbc919bbe | PASS |
| pdf_content_pages | a035d30890ba1de5b98d662042576528 | PASS |

All four populated table fingerprints matched between the
original integration database and the migrated verification
database, providing strong evidence of record, metadata,
relationship and extracted text preservation.

### Database Integrity Verification

| Verification | Result |
| --- | --- |
| Document URL normalization mismatches | 0 |
| Meeting URL normalization mismatches | 0 |
| Orphaned documents | 0 |
| Orphaned extracted pages | 0 |
| Meeting identity constraint validated | TRUE |
| Fallback unique index present | PASS |
| NULL stable source ID included in fallback predicate | PASS |
| Blank stable source ID included in fallback predicate | PASS |

### Application Startup Verification

- Production source files compiled: 88
- Test source files compiled: 30
- Flyway migrations validated: 4
- New migrations applied: 2
- Migration execution time: 33 milliseconds
- Application startup time: 5.349 seconds
- JPA initialization: SUCCESS
- Reviewer authentication initialization: SUCCESS
- Tomcat startup on port 8082: SUCCESS
- Application health endpoint: UP

### Verification Limitations

- The restored database contained no item or evidence records.
  Preservation of populated item and evidence tables was not
  independently demonstrated by this migration verification.
- Physical PDF files were outside the scope of this database
  migration verification.
- Test sources were compiled, but the full automated regression
  suite was not repeated during this verification.
- The fallback index definition was inspected; exhaustive
  behavioral testing of its uniqueness rules was not performed.
- Source provenance questions concerning documents in the
  original integration database remain separate from migration
  compatibility verification.
- The original integration database was not upgraded.

### Conclusion

Phase 19.3 was successfully completed. Flyway V3 and V4
demonstrated compatibility with the verified V2 integration
dataset in an isolated environment.

The verified migration files are suitable for incorporation
into the consolidated application branch.

Upgrading the original integration database remains subject
to explicit approval and coordinated team acceptance.

---

## Phase 19.5.1 — Undefined API Route Error Handling

**Verification date:** December 28, 2026
**Status:** Corrected and independently verified in isolation
**Verification commit:** `ef00e21`

### Issue and Root Cause

Undefined API routes incorrectly returned HTTP 500 instead of HTTP 404.

Runtime application logs confirmed that Spring MVC raised `NoResourceFoundException`, which was intercepted by the generic exception handler in `GlobalExceptionHandler.java`.

### Implementation Correction

The global exception handler was extended to handle:

- `NoResourceFoundException`
- `NoHandlerFoundException`

Both exceptions are mapped to HTTP 404 using the existing standardized API error response structure.

The existing generic exception handler was preserved for unexpected application failures.

### Standard Undefined Endpoint Response

HTTP status: `404 Not Found`

```json
{
  "success": false,
  "status": 404,
  "code": "NOT_FOUND",
  "message": "The requested endpoint was not found."
}
```

### Independent Verification Environment

| Attribute | Value |
|---|---|
| Workspace | city-decisions-tracker-migration-test |
| Verification branch | verification/v3-v4-migrations |
| Application port | 8082 |
| Database | city_decisions_tracker_migration_test |
| Java version | 21 |
| Flyway migration level | V4 |
| Compilation result | BUILD SUCCESS |
| Java source files compiled | 88 |
| Compilation duration | 5.167 seconds |

### Targeted Runtime Verification

| Endpoint | Expected | Actual | Result |
|---|---|---|---|
| GET /actuator/health | 200 UP | 200 UP | PASS |
| GET /api/nonexistent-endpoint | 404 NOT_FOUND | 404 NOT_FOUND | PASS |
| GET /api/items/nonexistent-endpoint | 400 VALIDATION_ERROR | 400 VALIDATION_ERROR | PASS |
| GET /api/reviewer/items | 401 UNAUTHORIZED | 401 UNAUTHORIZED | PASS |

**Total targeted runtime checks:** 4
**Passed:** 4
**Failed:** 0

### Integration and Verification Boundaries

The verified correction was selectively incorporated into the consolidated `integration/final-system-testing` workspace without merge conflicts.

The correction required no database schema changes. All runtime verification requests were read-only.

The original integration database was not targeted by this verification.

The alternative `NoHandlerFoundException` path and genuine unexpected internal failure handling were not independently exercised during these targeted runtime checks.

The full automated regression suite was not repeated during this step. Consolidated application verification remains pending under Phase 19.6.

---

## Phase 19.5.2 — Authentication and CSRF Security Investigation

**Verification date:** December 28, 2026

**Status:** Investigation completed; original intermittent browser failure remains unconfirmed.

### 1. Investigation objective

Investigate the intermittent HTTP 403 response observed during the Phase 18 reviewer workflow without weakening authentication, authorization or CSRF protection.

### 2. Implementation review

The following application components were reviewed:

- `frontend/js/api.js`
- `frontend/js/login.js`
- `frontend/js/review.js`
- `backend/src/main/java/com/citytracker/config/SecurityConfiguration.java`
- `backend/src/main/java/com/citytracker/controller/AuthController.java`

The review confirmed that:

- Modifying frontend requests include a CSRF token.
- Session cookies are transmitted using same-origin credentials.
- Cached frontend CSRF tokens are cleared following HTTP 401 and 403 responses.
- Successful login and logout clear the frontend CSRF token cache.
- Backend CSRF tokens are associated with HTTP sessions.
- Successful authentication invokes session fixation protection and CSRF token invalidation.
- The authenticated security context is explicitly persisted.
- Logout invalidates the authenticated HTTP session.
- Reviewer operations include busy-state safeguards against repeated submissions.
- Failed modifying requests are not automatically retried.

### 3. Independent verification environment

| Component | Configuration |
|---|---|
| Application port | 8082 |
| Database | `city_decisions_tracker_migration_test` |
| Database migration version | V4 |
| Verification branch | `verification/v3-v4-migrations` |
| Authentication | Session-based reviewer authentication |
| CSRF header | `X-CSRF-TOKEN` |
| Verification method | PowerShell and HTTP requests |

### 4. Targeted runtime verification

| Test | Expected result | Actual result | Status |
|---|---|---|---|
| Anonymous reviewer access | HTTP 401 | HTTP 401 | PASS |
| Login without CSRF token | HTTP 403 | HTTP 403 | PASS |
| CSRF token retrieval | HTTP 200 | HTTP 200 | PASS |
| Initial CSRF token retrieval | Successful | Successful | PASS |
| Reviewer authentication | Authenticated | Authenticated | PASS |
| Session and reviewer role verification | True / True | True / True | PASS |
| Stale pre-login CSRF token rejection | HTTP 403 | HTTP 403 | PASS |
| Session preservation after rejected request | Authenticated | Authenticated | PASS |
| Fresh CSRF token retrieval | Successful | Successful | PASS |
| Logout using fresh CSRF token | Successful | Successful | PASS |
| Session verification after logout | Not authenticated | Not authenticated | PASS |

**Total executed security checks:** 11

**Passed:** 11

**Failed:** 0

**Pass rate:** 100%

The separately planned application health check was not included in the submitted results and is excluded from these totals.

### 5. Technical findings

The controlled investigation confirmed that a stale pre-login CSRF token is correctly rejected with HTTP 403 after successful authentication.

The rejected request does not invalidate the authenticated reviewer session. Retrieving a fresh CSRF token allows a subsequent authorized logout request to succeed.

These results demonstrate correct authentication and CSRF lifecycle behaviour under the tested conditions.

### 6. Implementation decision

No changes were made to the backend security configuration, authentication controller or frontend CSRF implementation.

Existing authentication, authorization, session management and CSRF protection mechanisms remain enabled.

Automatic retries of modifying requests were not introduced because they could create unintended duplicate operations.

No database records, schema definitions or migration history were modified during this investigation.

### 7. Limitations and outstanding considerations

- The original intermittent browser HTTP 403 failure was not reproduced.
- The precise cause of the original failure remains unconfirmed.
- The generic HTTP 403 response does not distinguish CSRF rejection from other authorization failures.
- Natural session expiration was not independently exercised.
- The controlled runtime checks did not exercise browser-based reviewer item or evidence saves.
- Preservation of reviewer selection and unsaved form information following a failed operation was not independently verified.
- The relationship between the earlier HTTP 403 response and subsequent duplicate item conflict remains unconfirmed.

### 8. Follow-up verification

Focused browser-based reviewer workflow verification remains scheduled for Phase 19.6.

The current security implementation is retained unless further testing establishes a reproducible defect requiring correction.

## Phase 19.5.3 — Original Integration Document Provenance Investigation

**Verification date:** December 29, 2026
**Investigation status:** COMPLETE
**Corrective data operations:** Pending team authorization

### Investigation scope

A read-only investigation was performed against the original integration database (`city_decisions_tracker_integration`), its physical PDF storage and the verified Dublin fixtures in the isolated reconciliation environment (`city_decisions_tracker_reconciliation`).

The investigation covered:

- Document metadata and official source associations.
- Physical PDF availability and file sizes.
- SHA-256 fingerprints and content-addressed filenames.
- Persisted extracted page content.
- Comparison with verified Dublin fixture files.
- Page-level extracted text fingerprints.
- Evidence dependencies and shared PDF content associations.

### Document verification results

| Document ID | Registered document | Bytes | Extracted pages | Finding |
|---|---|---:|---:|---|
| 1 | December 1, 2026 Dublin agenda | 103177 | 7 | Physical PDF and official fixture fingerprints match |
| 2 | December 1, 2026 Dublin minutes | 29200 | 1 | Incorrect source association; actual content is the Computer Basics Class Recap internship project brief |
| 3 | November 17, 2026 Dublin minutes | 188955 | 4 | Physical PDF matches its database fingerprint; official fixture has a different binary fingerprint but matching extracted text fingerprints |

All three registered physical PDFs exist, and their calculated SHA-256 fingerprints match their recorded database fingerprints.

### Document 1 — Verified agenda

The stored PDF and official December 1 agenda fixture have the same SHA-256 fingerprint:

`54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a`

The document contains seven extracted pages.

**Resolution:** Preserve the existing document and associated PDF content. No corrective action is required.

### Document 2 — Incorrect source association

The stored PDF has the following SHA-256 fingerprint:

`3a1826c7bb3c742fc9158458220ede5f688608a671e3d5d23a4034e21c96b4d2`

Inspection of its single extracted page, containing 1710 characters, confirmed that the document is the Computer Basics Class Recap internship project brief rather than Dublin City Council minutes.

The physical storage and extraction mechanisms successfully processed the uploaded PDF. The confirmed issue concerns its classification and source association.

The read-only dependency investigation established:

- Document ID: 2.
- PDF content ID: 2.
- Evidence references: 0.
- Other document associations sharing the PDF content: 0.

**Resolution:** Recommend controlled cleanup of the incorrect association and exclusively associated PDF content, subject to explicit team authorization, appropriate backup safeguards and dependency revalidation.

No cleanup has been performed.

### Document 3 — Binary fingerprint discrepancy

The stored November 17 minutes PDF and verified official fixture both contain 188955 bytes but have different SHA-256 fingerprints.

Stored PDF:

`e33a4d1520708aca79c22d4b29cc3ee6b61bbc7a8a1645b4666a3349f1506c39`

Official fixture:

`358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69`

The persisted extracted text was compared between Document ID 3 in the original integration database and Document ID 2 in the isolated reconciliation database.

| Page | Characters in each environment | Matching MD5 fingerprint |
|---|---:|---|
| 1 | 1477 | `f48072a19131d97b79ab737da35487b5` |
| 2 | 1505 | `8d6dcab7efb2d58b6a5cba8932e7a485` |
| 3 | 1657 | `3f2d0cd97ddb1bbb74f3935a406112f3` |
| 4 | 700 | `599c29abea62369d0c33cab9586959ba` |
| Total | 5339 | All four page fingerprints match |

These results provide strong evidence of equivalent persisted extracted text across both PDF versions.

The extracted content also supports the established Dublin fixture scenarios:

- Item 5.2: Emergency Operations Plan — approved through adoption of Resolution No. 99-26.
- Item 8.1: Zoning Regulations for Data Centers — discussed, with direction to staff to bring back a proposed 45-day moratorium.

The extracted text does not establish that the proposed moratorium itself was enacted.

The original integration document has zero evidence references and zero other document associations sharing its PDF content.

**Resolution:** Preserve the existing document and physical PDF. Record the binary fingerprint discrepancy without performing an unsupported replacement.

The precise cause of the binary difference remains unconfirmed. Matching extracted text fingerprints do not establish equivalence of PDF metadata, visual rendering or all embedded properties.

### Additional physical storage observations

Recursive inspection identified 18 physical PDF files:

- Three PDFs corresponding to the registered integration documents.
- Fifteen additional small PDFs ranging from 594 to 835 bytes.

The additional files may be automated testing artifacts. Their complete database associations and directory classifications were not independently established during this investigation.

No additional files were deleted or modified.

### Consolidated conclusion

The investigation did not establish a defect in the existing PDF storage, hashing, extraction or duplicate detection implementation.

The confirmed incorrect association for Document 2 requires an authorized data cleanup decision rather than an immediate application code change.

Document 3 has matching persisted extracted text fingerprints despite its different binary fingerprint. No replacement is recommended on the available evidence.

### Preservation and authorization boundary

All investigation activities were read-only.

No database records, physical PDF files, application source code, Flyway migration history or database schema were modified.

The following actions remain subject to explicit authorization:

- Cleanup of the incorrect Document 2 association and associated content.
- Any replacement of existing physical PDFs.
- Removal of additional suspected testing artifacts.
- Migration or repair of the original integration database.

Phase 19.5.3 investigation is complete. Outstanding corrective data operations remain separately tracked and do not prevent progression to Phase 19.6 targeted application verification.

---

## Backend Refinement and Final Regression Verification

**Date:** December 30, 2026
**Backend developer:** Edward Ssevume
**Working branch:** `feature/backend-refinement`
**Shared baseline:** `12df6d7`
**Status:** Backend implementation and regression verification completed; publication pending.

### 1. Objective

Following the team's repository consolidation and agreement to refine the existing implementation, the backend was reviewed to improve code quality, maintainability and defensive programming while preserving the established system architecture, database design, API contract and existing functionality.

### 2. Backend Code Refinements

Three narrowly scoped corrections were implemented:

| Component | Refinement |
|---|---|
| `AuthController.java` | Added null filtering when extracting granted authority strings before evaluating reviewer roles. |
| `DocumentUploadService.java` | Removed a duplicate `Meeting` import. |
| `HttpUrlValidator.java` | Removed a redundant scheme null check while preserving existing HTTP and HTTPS URL validation behavior. |

The changes comprised three insertions and three deletions across three Java source files.

No REST endpoints, request or response structures, database migration scripts, test source files or frontend files were modified by these backend refinements.

### 3. Regression Verification

Testing was performed using Java 21.0.6, Spring Boot 4.2.0, PostgreSQL 17.12 and the Maven Wrapper.

All database-dependent tests were configured to use the authorized disposable database `city_decisions_tracker_test`, with separate automated PDF storage and the official Dublin PDF fixtures.

| Verification activity | Result |
|---|---|
| Targeted URL validation and document upload request tests | 56/56 passed |
| Initial comprehensive regression | 286 passed; 31 configuration errors |
| Corrected comprehensive regression | 311 passed; 6 authentication configuration errors |
| Targeted authentication regression | 6/6 passed |
| Consolidated distinct backend tests | 317/317 passed |
| Unresolved automated test errors | 0 |
| Assertion failures | 0 |
| Skipped tests in the corrected comprehensive run | 0 |
| Dublin fixture integration tests | 4/4 passed |

The initial regression errors were caused by missing Flyway database credentials. After correcting the database connection configuration, the remaining six authentication errors were traced to missing reviewer environment variables.

Both configuration issues were resolved without further application source code changes.

All 317 distinct backend tests passed across the corrected comprehensive regression and the targeted authentication regression. This represents consolidated verification across two complementary runs, rather than a single successful comprehensive Maven execution.

The targeted authentication regression completed with `BUILD SUCCESS` and Maven exit code `0`.

### 4. Database Migration Verification

Flyway successfully validated all four migrations and upgraded the dedicated test database from schema version V2 to V4.

The subsequent authentication regression confirmed that the database remained at version V4, with all four migrations successfully validated and no additional migration required.

The testing configuration targeted the disposable test database only. No migration repair, schema reset or original project database modification was authorized or performed as part of this regression procedure.

### 5. Existing Functionality Preservation

The regression suite provided successful verification of the existing tested backend functionality, including:

- Reviewer authentication and session management.
- Document upload request validation.
- HTTP and HTTPS URL validation.
- PDF storage, extraction and processing.
- Shared PDF content and duplicate detection.
- Official Dublin fixture processing.
- Database persistence and entity relationships.
- Decision status and evidence validation.
- Reviewer item management and publication.
- Public search and JSON export.
- API response serialization and exception handling.

The existing undefined API endpoint correction returning HTTP 404 was preserved.

### 6. Outstanding Matters and Verification Limitations

The previously reported intermittent browser HTTP 403 behavior remains an outstanding investigation item because its original root cause has not been conclusively established.

The previously documented document provenance and classification concerns remain subject to separate, authorized data reconciliation and team coordination.

The successful regression results do not establish that these outstanding matters have been resolved.

### 7. Backend Refinement Conclusion

The backend code refinement and regression verification activities are complete within the agreed scope.

The established API contract, database migration files and existing test suite have been preserved. All 317 distinct backend tests have been successfully verified, with no unresolved automated test errors.

Final documentation review, Git publication and coordinated team acceptance remain the next activities.


## Integrated verification update - December 31, 2026

This update supersedes the earlier pending-publication and browser-investigation status for the merged candidate. Michael's `663b133` and Edward's `f8ef30e` are included. One full backend run passed 319 tests, frontend tests passed 15 checks, and live API testing passed 82 checks. See [integration verification at commit 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md) for results and remaining data-access limitations.

CSRF failures now return HTTP **403** with JSON code **`CSRF_INVALID`**. A normal authorization failure still uses **`FORBIDDEN`**. Endpoint paths, DTO fields and HTTP statuses remain unchanged. The browser refreshes `/api/auth/csrf` and retries a modifying request **once only** when the code is `CSRF_INVALID`; it preserves the original JSON or multipart body. It never replays a permission failure, HTTP 500 or uncertain network failure. Missing routes return HTTP 404; the frontend favicon is served successfully. Expired private-page sessions show a sign-in message.

This addresses the reproduced stale-token scenario across tabs; it does not prove every possible historical HTTP 403 had that cause. CSRF remains enabled, including rejection of missing and stale tokens. Spring's [CSRF documentation](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) describes token clearing on authentication and rejection before the controller is invoked.

The local official PDFs pass physical-file, hash, byte-size and extracted-page checks. Edward's separate historical integration database and extra files were not available, so those provenance concerns remain unverified. The read-only `scripts/Verify-Dublin-Provenance.ps1` utility identifies fixture mismatches without overwriting content or deleting evidence. Final demo recording and team acceptance remain pending.
