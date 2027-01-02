# City Decisions Tracker — API Contract

- **Version:** 1.8 (consolidated final-verification candidate)
- **Last updated:** January 1, 2027
- **Shared application baseline:** `09fc2c7` (main)
- **Contributors:** Sam — Frontend | Edward Ssevume — Backend | Michael — Database
- **Status:** Integrated application locally verified; documentation closeout, final team acceptance and demonstration pending.

This contract describes the implemented REST API and agreed design requirements for the integrated City Decisions Tracker. It incorporates the merged backend and database refinements, the December 31 browser integration corrections, and the January 1 independent backend regression verification. Example IDs, URLs and payloads are illustrative, not actual council findings. Historical verification reports remain available in the [previous contract at 09fc2c7](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/API_Contract.md), Git history and supporting evidence.

## 1. Purpose and Scope

The application turns official council documents into searchable, evidence-supported decision records. Authorized reviewers upload PDFs, inspect extracted text or enter evidence manually, create and edit records, validate decision status and publish reviewed items. Public users search published items, inspect official evidence and source links, and export JSON. Resident guidance is separate from official decision evidence.

Included: document metadata, SHA-256 duplicate detection, meeting-specific source associations, page extraction, draft and publication management, optional decision summaries, multiple evidence sources, public search/filtering, item details, JSON export and reviewer authentication.

Excluded from the initial scope: automatic publication or AI determination of decisions, OCR, automated web crawling, live alerts, real resident data, chatbot functionality, multi-city rollout and NexGenKlick application integration. PDF versioning and revision approval are deferred.

## 2. Environment and Configuration

| Component | Specification |
| --- | --- |
| Frontend | HTML, CSS, vanilla JavaScript, Fetch API and FormData |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA |
| Build | Maven Wrapper (Windows: `mvnw.cmd`) |
| Database | PostgreSQL 17.12, JDBC, Flyway V1–V4 |
| PDF processing | Apache PDFBox; SHA-256 content fingerprints |
| Local default origin | `http://localhost:8080` |
| API base path | `/api` (relative, same-origin) |
| Data formats | JSON; multipart/form-data for PDF uploads |
| Date format | YYYY-MM-DD |
| Upload limit | 25 MiB (26,214,400 bytes) |
| Security | Session-based reviewer authentication; CSRF protection enabled |

Use the startup and testing instructions in [README.md](README.md). The integrated frontend is served by Spring Boot from the existing `frontend/` directory; it does not connect directly to PostgreSQL. Firebase is a static frontend preview, not a connected backend deployment.

Configure database and reviewer credentials through the environment; do not commit passwords or session/CSRF tokens. The project uses `CITY_TRACKER_DB_URL`, `CITY_TRACKER_DB_USERNAME`, `CITY_TRACKER_DB_PASSWORD`, `CITY_TRACKER_REVIEWER_PASSWORD`, `CITY_TRACKER_STORAGE_DIR` and `CITY_TRACKER_FIXTURE_DIR`; consult the actual application configuration for any additional variables and defaults.

Database-writing verification must use an explicitly authorized disposable database with separate test PDF storage. Flyway runs at application startup. Do not start against a historical or shared database if that would trigger unauthorized migrations. Use forward-only migrations; do not edit applied migrations or repair Flyway history without approval.

## 3. Architecture and Responsibilities

`Browser → REST / JSON / multipart → Spring Boot services → JDBC / PostgreSQL`

The backend validates inputs, authentication, source identity, document storage, extraction and evidence/publication rules. PostgreSQL persists data and enforces schema constraints. Physical PDFs are stored by content hash; database document associations retain their own identity and provenance.

| Owner | Responsibility |
| --- | --- |
| Sam — Frontend | Public and reviewer screens, API connections, forms, responsive layout, security-token recovery, frontend tests, README/user instructions, demo |
| Edward — Backend | REST endpoints, authentication, CSRF, PDF validation/storage/extraction, shared content, item/evidence/publication logic, public search/export, error handling and backend testing |
| Michael — Database | Schema, migrations, seed scripts, constraints, identity keys, canonical page records, integrity, database verification and fixture documentation |

Changes affecting shared fields, endpoint behavior, identity keys or schema must be coordinated with the relevant owners. See [database design decisions](docs/DATABASE_DESIGN_DECISIONS.md).

## 4. Data Models and Relationships

JSON uses camelCase; database columns use snake_case. Public/API identifiers are positive Long values generated by the backend. Dates are date-only, not timestamps. Internal PDF content identifiers and storage keys are not exposed.

### 4.1 Meeting

| API field | Database column | Type / requirement |
| --- | --- | --- |
| id | meetings.id | Long, generated |
| city | city | Required string |
| meetingDate | meeting_date | Required date |
| stableSourceId | stable_source_id | String, primary source identity when supplied |
| meetingSourceUrl | meeting_source_url | Absolute HTTP(S) URL; fallback identity when no stable ID exists |

Meeting identity is `(city, stableSourceId)`, or `(city, normalized meetingSourceUrl)` when no nonblank stable ID is available. Meeting date is descriptive, not an identity field. Preserve the original submitted meeting URL separately from the document URL. No mandatory `sourceSystem` field exists.

### 4.2 Item

| API field | Database column | Type / requirement |
| --- | --- | --- |
| id | items.id | Long, generated |
| meetingId | meeting_id | Existing meeting, required |
| officialItemNumber | official_item_number | Required string; unique within meeting |
| title | title | Required string |
| topic | topic | Required string |
| decisionStatus | decision_status | Enum; defaults to not_verified |
| publicationState | publication_state | Enum; backend controlled, defaults to draft |
| decisionSummary | decision_summary | Optional string, default null |
| residentGuidanceUrl | resident_guidance_url | Optional HTTP(S) URL, default null |

The decision summary is separate from the status and evidence, must reflect the official record, and must not independently determine approval. It is displayed as plain text and exposed publicly only on published records. An empty optional summary should be sent as null.

### 4.3 Document association

| API field | Database owner | Type / requirement |
| --- | --- | --- |
| id | documents.id | Long, generated association ID |
| meetingId | documents.meeting_id | Existing meeting, required |
| city | meetings.city | Related meeting field |
| meetingDate | meetings.meeting_date | Related meeting field |
| officialUrl | documents.official_url | Required original document URL |
| documentType | documents.document_type | Required enum |
| extractionState | pdf_contents.extraction_state | Shared, backend-controlled state |

A document points to shared content through internal `documents.pdf_content_id`. A SHA-256 hash identifies PDF bytes, not a meeting-specific document. Do not expose content IDs, `fileHash`, storage paths or storage keys in document or page responses.

### 4.4 Shared PDF content and canonical pages

| Table | Column | Meaning |
| --- | --- | --- |
| pdf_contents | id | Internal content ID |
| pdf_contents | sha256 | Canonical SHA-256, CHAR(64), unique |
| pdf_contents | byte_size | BIGINT, physical byte count |
| pdf_contents | storage_key | Internal relative content-addressed path |
| pdf_contents | storage_state | Physical storage state (separate from extraction state) |
| pdf_contents | extraction_state | Shared extraction state |
| pdf_content_pages | pdf_content_id | Foreign key to shared content |
| pdf_content_pages | page_number | Positive, one-based integer |
| pdf_content_pages | text | Canonical extracted page text (TEXT) |

Page retrieval resolves the requested document ID to shared content, not to a second document ID. Page response objects have only `pageNumber` and `text`; no public page-row ID exists.

### 4.5 Evidence

| API field | Database column | Type / requirement |
| --- | --- | --- |
| id | evidence.id | Long, generated |
| itemId | item_id | Existing item, required |
| documentId | document_id | Existing document association, required |
| pageOrSection | page_or_section | Required string |
| excerpt | excerpt | Required nonblank text |
| sourceType | source_type | Required enum |
| officialUrl | Derived from documents.official_url | Response field, not submitted by reviewer |

Public evidence objects omit `itemId`; reviewer evidence mutation responses include it. Cross-meeting evidence is permitted, provided the reviewer verifies relevance and provenance.

### 4.6 Relationships and integrity

- A meeting has many items and document associations; a PDF content record may have many associations and canonical pages.
- Items and documents each have a one-to-many relationship with evidence. Mandatory foreign keys must reference valid records.
- Item identity: `UNIQUE (meeting_id, official_item_number)`.
- Document identity: meeting, normalized official URL and document type. Preserve original URLs; use the approved conservative normalization rules.
- Content identity: `UNIQUE (sha256)` on shared content, not on documents.
- Canonical pages: `UNIQUE (pdf_content_id, page_number)` and `CHECK (page_number > 0)`.
- Do not restrict evidence to documents from the same meeting. Preserve document IDs and relationships when content is reused.
- Content-addressed bytes are immutable; never silently overwrite stored PDF bytes or existing evidence.

## 5. Accepted Values and Field Constraints

| Field | Exact accepted values |
| --- | --- |
| documentType, sourceType | agenda, staff_report, minutes, official_discussion_record, official_action_record |
| decisionStatus | scheduled, recommended, discussed, approved, not_verified |
| publicationState | draft, published |
| extractionState | pending, extracted, manual_required |

Defaults: decisionStatus = not_verified; publicationState = draft; shared extractionState = pending; decisionSummary and residentGuidanceUrl = null. The frontend may display readable labels but must send exact API enum values.

| Field | Type / maximum |
| --- | --- |
| city | VARCHAR(100) |
| officialItemNumber | VARCHAR(50) |
| title | VARCHAR(500) |
| topic | VARCHAR(100) |
| officialUrl, residentGuidanceUrl | VARCHAR(2048) |
| stableSourceId, meetingSourceUrl | TEXT; no application length limit specified in the upload DTO |
| pageOrSection | VARCHAR(50) |
| decisionSummary | VARCHAR(2000), nullable |
| excerpt | TEXT, nonblank; no numeric limit agreed in the supplied contract |
| canonical extracted page text | TEXT |
| SHA-256 | CHAR(64), internal |

Required strings cannot be whitespace-only. Identifiers must be positive and refer to existing records where required. URL and validation details are in §15.

## 6. REST Endpoint Overview

Paths below include the API base path. All document and reviewer endpoints require an authenticated reviewer. All modifying requests require a valid CSRF token, including login/logout.

| Method | Endpoint | Access | Success |
| --- | --- | --- | --- |
| GET | /api/auth/csrf | Public | 200 |
| POST | /api/auth/login | Public, CSRF | 200 |
| GET | /api/auth/session | Public | 200 |
| POST | /api/auth/logout | Session, CSRF | 200 |
| POST | /api/documents | Reviewer | 201 new association / 200 existing |
| GET | /api/documents | Reviewer | 200 |
| GET | /api/documents/{id} | Reviewer | 200 |
| GET | /api/documents/{id}/pages | Reviewer | 200 |
| GET | /api/reviewer/items | Reviewer | 200 |
| POST | /api/reviewer/items | Reviewer | 201 |
| GET | /api/reviewer/items/{id} | Reviewer | 200 |
| PUT | /api/reviewer/items/{id} | Reviewer | 200 |
| POST | /api/reviewer/items/{id}/evidence | Reviewer | 201 |
| PUT | /api/reviewer/items/{id}/evidence/{evidenceId} | Reviewer | 200 |
| DELETE | /api/reviewer/items/{id}/evidence/{evidenceId} | Reviewer | 200 |
| POST | /api/reviewer/items/{id}/publish | Reviewer | 200 |
| GET | /api/items | Public | 200 |
| GET | /api/items/{id} | Public, published only | 200 |
| GET | /api/items/export | Public, published only | 200 |

The application also exposes the operational health check `GET /actuator/health`, verified at HTTP 200 with status UP in the local test environment.

## 7. Authentication, Authorization and CSRF

Spring Security uses session-based authentication with a JSESSIONID cookie and ROLE_REVIEWER. The frontend uses same-origin credentials; private requests are enforced by the backend, not merely hidden in navigation.

### 7.1 Token and login

`GET /api/auth/csrf` — 200:

```json
{"headerName":"X-CSRF-TOKEN","token":"generated-csrf-token"}
```

`POST /api/auth/login` — JSON request, with the token header and the same session cookie:

```json
{"username":"reviewer","password":"example-password"}
```

HTTP 200 response (also the authenticated response of `GET /api/auth/session`):

```json
{"authenticated":true,"username":"reviewer","roles":["ROLE_REVIEWER"]}
```

Successful authentication protects against session fixation, persists the security context and invalidates the previous CSRF token. Fetch a fresh token after login. Invalid credentials or unauthenticated private access return 401.

### 7.2 Session and logout

`GET /api/auth/session` is accessible without authentication. For an anonymous or logged-out session:

```json
{"authenticated":false,"username":null,"roles":[]}
```

`POST /api/auth/logout` requires a valid CSRF token; it invalidates the authenticated session and returns 200:

```json
{"authenticated":false,"message":"Logged out successfully."}
```

### 7.3 Current CSRF contract

Include the current token in every modifying POST, PUT or DELETE using the returned header name. Missing or stale tokens produce HTTP 403 with code `CSRF_INVALID`; ordinary authorization denial uses 403 `FORBIDDEN`.

The merged December 31 frontend clears invalid cached tokens, obtains a fresh token and retries a modifying request **once only** on an explicit `CSRF_INVALID` response, retaining the original JSON or multipart body. Do not retry a permission denial, HTTP 500 or uncertain network failure; do not automatically replay read-only requests for this reason. Authentication changes require token refresh. An expired private-page session displays a sign-in message. CSRF protection is not disabled.

This corrects the reproduced stale-token scenario across tabs. It does not establish the cause of every older intermittent 403.

## 8. PDF Upload, Storage and Duplicate Handling

`POST /api/documents` accepts multipart/form-data.

| Form field | Requirement |
| --- | --- |
| city | Required |
| meetingDate | Required YYYY-MM-DD date; descriptive |
| stableSourceId | Primary meeting identity when nonblank |
| meetingSourceUrl | Fallback identity when stableSourceId absent; retain separately when provided alongside it |
| officialUrl | Required original HTTP(S) document URL |
| documentType | Required accepted document type |
| file | Required valid PDF, maximum 25 MiB |

At least one meeting identity value must be nonblank. If both identify different existing meetings, return 409 `MEETING_IDENTITY_CONFLICT`; do not create or change a document association. Normalize URLs conservatively according to the approved database design; never substitute the meeting source link for the document link.

Example form values: city Dublin, meetingDate 2026-12-01, stableSourceId DUB-CC-2026-12-01, officialUrl https://example.com/agenda.pdf, documentType agenda, file agenda.pdf. A valid meetingSourceUrl may be supplied instead of the stable ID, or in addition to it.

The backend validates the actual file (not solely the extension or browser MIME type), calculates SHA-256, reuses or stores immutable content and extracts/reuses pages. The association retains its own ID, meeting, original URL and type.

| Upload condition | Behavior | HTTP | duplicate |
| --- | --- | --- | --- |
| Same association, identical bytes | Reuse existing association and content | 200 | true |
| New association, identical existing content | Create separate document ID, reuse shared content/pages | 201 | true |
| New association, new PDF bytes | Create association and new shared content | 201 | false |
| Existing association, different bytes | Reject; no overwrite, association reassignment or evidence changes | 409 | Not applicable |

`duplicate` indicates PDF content reuse, including verified stored bytes; it does not necessarily mean the document ID already existed. The conflict error is `DOCUMENT_CONTENT_CONFLICT`. A shared file hash alone must not discard a valid source or meeting association.

Example new upload, HTTP 201:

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

The same response fields apply to reused associations and new associations using existing bytes; use returned IDs, duplicate flag and HTTP status rather than parsing message text. Messages may indicate duplicate content, reuse, pending extraction or manual evidence entry. A successful new upload may return `pending` or `manual_required` with HTTP 201; extraction failure does not imply the document upload failed. Preserve the document for manual evidence entry.

## 9. Document Retrieval and Extracted Text

- `GET /api/documents`: ordered by document ID; optional `meetingId` filter.
- `GET /api/documents/{id}`: individual metadata.
- `GET /api/documents/{id}/pages`: extracted pages for that association.

Document list returns 200 with `totalResults` and `documents`; no results return `{"totalResults":0,"documents":[]}`. A single metadata response is the object in the list below. An unknown individual document returns 404 `NOT_FOUND`.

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

Extracted text is stored once per shared PDF content, with positive, unique page numbers. Pages are returned in ascending order.

```json
{
  "documentId": 1,
  "extractionState": "extracted",
  "pages": [
    {"pageNumber": 1, "text": "Extracted text from page 1."},
    {"pageNumber": 2, "text": "Extracted text from page 2."}
  ]
}
```

Pending extraction: `{"documentId":1,"extractionState":"pending","pages":[]}`.

Manual evidence required: `{"documentId":1,"extractionState":"manual_required","pages":[]}`.

The API retains the requested association's ID even when underlying PDF content is reused. No public page-row ID, PDF hash or storage key is returned.

## 10. Reviewer Item Management

`POST /api/reviewer/items` creates a draft (201); `PUT /api/reviewer/items/{id}` updates it (200). Both use JSON:

```json
{
  "meetingId": 1,
  "officialItemNumber": "5.1",
  "title": "Illustrative storm preparation item",
  "topic": "Emergency Preparedness",
  "decisionStatus": "not_verified",
  "decisionSummary": "The available official documents do not establish the final outcome.",
  "residentGuidanceUrl": null
}
```

New items initially have `not_verified` (no evidence yet) and `draft`. A request to assign an unsupported status is rejected with 400 `INSUFFICIENT_EVIDENCE`. Updates validate the requested status against existing linked evidence before saving. Duplicate official item numbers within one meeting return 409 `ITEM_CONFLICT`. General updates cannot publish; material edits to published records return them to draft, while unchanged records preserve their publication state.

Full item response for successful create/update and `GET /api/reviewer/items/{id}`:

```json
{
  "id": 1,
  "meetingId": 1,
  "city": "Dublin",
  "meetingDate": "2026-12-01",
  "officialItemNumber": "5.1",
  "title": "Illustrative storm preparation item",
  "topic": "Emergency Preparedness",
  "decisionStatus": "not_verified",
  "publicationState": "draft",
  "decisionSummary": "The available official documents do not establish the final outcome.",
  "residentGuidanceUrl": null,
  "evidence": []
}
```

`GET /api/reviewer/items` supports optional `meetingId` and `publicationState` filters individually or together. Reviewers can retrieve both draft and published items.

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
      "title": "Illustrative storm preparation item",
      "topic": "Emergency Preparedness",
      "decisionStatus": "not_verified",
      "publicationState": "draft"
    }
  ]
}
```

Missing items/meetings return 404; invalid identifiers, enums or request fields return 400.

## 11. Evidence Management

`POST /api/reviewer/items/{id}/evidence` adds evidence (201); `PUT /api/reviewer/items/{id}/evidence/{evidenceId}` updates evidence (200). The item ID comes from the route.

Request:

```json
{
  "documentId": 1,
  "pageOrSection": "Page 3",
  "excerpt": "Relevant excerpt from the official document.",
  "sourceType": "agenda"
}
```

Mutation response:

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

`DELETE /api/reviewer/items/{id}/evidence/{evidenceId}` removes the specified item-owned evidence, returning HTTP 200:

```json
{"success":true,"message":"Evidence removed successfully."}
```

Rules:

- Verify item/document existence; verify evidence belongs to the requested item before update or removal (incorrect ownership returns 404).
- Multiple evidence sources and cross-meeting references are supported. Do not reject a reference solely because its document belongs to another meeting.
- Trim pageOrSection and excerpt; require both nonblank. Use a valid sourceType consistent with the official source. The reviewer must inspect source relevance and accuracy.
- Derive officialUrl from the referenced document. Support manual excerpts even when extraction is unavailable. Keep resident guidance separate.
- Actual evidence changes and affected item updates execute transactionally. Revalidate the decision status; downgrade to not_verified when potentially qualifying evidence is no longer present. Adding evidence never automatically promotes status.
- Material evidence additions, edits or removals return a published item to draft. An unchanged update preserves publication state; republish only after review.

## 12. Decision Status and Publication

Centralized `DecisionStatusValidationService` is reused by item management, evidence management and publication. The eligibility check is not semantic fact-checking.

| Decision status | Potentially eligible source types | Reviewer must confirm |
| --- | --- | --- |
| scheduled | agenda | Official agenda shows the scheduled item |
| recommended | staff_report | Official report contains a recommendation |
| discussed | minutes, official_discussion_record | Official record establishes that discussion occurred |
| approved | minutes, official_action_record | Official action/vote documents approval |
| not_verified | No specific type required | Outcome is not established; do not imply approval |

An agenda or staff report alone cannot establish approval. Status remains independent of publication state, decision summary and resident guidance. Human reviewers must inspect the actual evidence; the service cannot independently determine whether its meaning is accurate.

`POST /api/reviewer/items/{id}/publish` — authenticated, CSRF protected, no request body.

Validate positive item ID, existing item/meeting, required official number/title/topic, accepted status and publication state, optional summary limit and resident guidance URL, at least one evidence record, valid evidence ownership/document relationship, page/section, excerpt, source type, official URL and qualifying evidence for the requested status.

```json
{"success":true,"itemId":1,"publicationState":"published","message":"Item published successfully."}
```

Successful and repeated valid publication requests return 200; unchanged repeat publication does not unnecessarily save the item again. Invalid publication returns 400; do not publish an invalid draft. A `not_verified` item may be published with evidence when the reviewer verifies its information but the official record does not establish the final outcome.

Example 400 response for unsupported status:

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

Recommended workflow: create not_verified draft → attach evidence → inspect sources → assign supported status → review and publish → revalidate/republish after changes. The automatic downgrade and return-to-draft policies are implemented and locally demonstrated; retain them unless the team explicitly agrees otherwise.

## 13. Public Search and Item Details

`GET /api/items` is anonymous and only returns published records.

| Optional query parameter | Matching and validation |
| --- | --- |
| keyword | Case-insensitive substring across title, topic and evidence excerpts; maximum 500 |
| city | Case-insensitive exact match; maximum 100 |
| topic | Case-insensitive exact match; maximum 100 |
| meetingDate | Exact YYYY-MM-DD date |
| decisionStatus | Exact supported enum value |

Combined filters use AND logic; blank string filters are absent and leading/trailing whitespace is trimmed. Percent and underscore are literal characters. Decision summary is not included in keyword matching. No filters returns all published items. An EXISTS evidence predicate avoids duplicate results; results sort by meetingDate descending, then item ID ascending. No pagination is implemented.

Example: `GET /api/items?city=Dublin&decisionStatus=not_verified`.

```json
{
  "totalResults": 1,
  "items": [
    {
      "id": 1,
      "city": "Dublin",
      "meetingDate": "2026-12-01",
      "officialItemNumber": "5.1",
      "title": "Illustrative storm preparation item",
      "topic": "Emergency Preparedness",
      "decisionStatus": "not_verified",
      "publicationState": "published"
    }
  ]
}
```

No matches return HTTP 200 with `{"totalResults":0,"items":[]}`. Invalid filter values return 400. Search summaries omit detailed evidence and internal storage information.

`GET /api/items/{id}` returns full details for a published item, otherwise 404 (including drafts). IDs must be positive.

```json
{
  "id": 1,
  "meetingId": 1,
  "city": "Dublin",
  "meetingDate": "2026-12-01",
  "officialItemNumber": "5.1",
  "title": "Illustrative storm preparation item",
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

Display evidence and official links, with guidance separately. If decisionSummary is null, the frontend displays “No decision summary provided.” Optional summary and guidance values may be null. Never expose draft details, reviewer information, PDF content IDs, hashes or storage paths.

Implementation: `PublicItemService`, `PublicSearchFilter` and dynamic `PublicItemSpecification` use `JpaSpecificationExecutor<Item>` rather than the former nullable-parameter JPQL query. Publication-restricted queries and read-only transactions protect public retrieval.

## 14. Public JSON Export

`GET /api/items/export` is anonymous and read-only; authentication and CSRF are not required. It uses exactly the same filters, validation, ordering and published-only predicate as §13.

HTTP 200 headers:

- Content-Type: application/json
- Content-Disposition: attachment; filename="city-decisions.json"

The response contains `totalResults` and an `items` array of full public item detail objects (the exact fields in §13, including evidence, optional summary and separate guidance URL). Count equals list size; no matches return `{"totalResults":0,"items":[]}`. This is not a search-summary export.

Examples: `/api/items/export`, `/api/items/export?keyword=storm`, `/api/items/export?city=Dublin&decisionStatus=approved`.

Export reuses the search specification and detail mapping; excludes drafts, private reviewer data, credentials and internal PDF storage information. Browser JSON download and UTF-8 preservation were verified during local integration. The current response is unpaginated and retrieves evidence separately per item; large-export performance and bulk-fetch optimization remain future considerations.

## 15. Validation and Standard Error Handling

Backend validation is authoritative. Enforce the constraints in §§4–5 and the route-specific validation rules. Required HTTP(S) URLs must be absolute and have a host, no embedded user-info credentials; an explicit port must be 1–65535. Optional URL fields may be absent or blank. Use the approved conservative URL normalizer for identity keys, not as a replacement for preserving original URLs.

`pageOrSection` supports both page numbers and named sections (e.g., Page 3, 3, Section 2.1, Appendix A); the frontend may reject invalid standalone numeric references without rejecting named sections. Canonical extracted page numbers are always positive integers. Validate the content and size of PDFs and all enum values.

Standard JSON error envelope:

```json
{
  "success": false,
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Please correct the required fields.",
  "errors": {"title": "Title is required."}
}
```

The field-level errors map may be empty or omitted when not applicable. Clients should use the status and code, not depend on exact message wording.

| HTTP | Error code / meaning |
| --- | --- |
| 200 | Successful operation, including an existing PDF association and empty valid list |
| 201 | Resource/new association created |
| 400 | VALIDATION_ERROR — invalid values, IDs or request; INSUFFICIENT_EVIDENCE — unsupported status or publication |
| 401 | UNAUTHORIZED — authentication required or invalid login |
| 403 | CSRF_INVALID — invalid/missing required token; FORBIDDEN — other access denial |
| 404 | NOT_FOUND — unavailable resource, draft accessed publicly, wrong evidence ownership or undefined route |
| 409 | ITEM_CONFLICT — duplicate item within meeting; MEETING_IDENTITY_CONFLICT — split identity; DOCUMENT_CONTENT_CONFLICT — different bytes at existing association |
| 413 | FILE_TOO_LARGE — exceeds upload limit |
| 415 | INVALID_FILE_TYPE — unsupported file |
| 500 | INTERNAL_SERVER_ERROR — unexpected failure |

The undefined-route fix maps `NoResourceFoundException` and `NoHandlerFoundException` to 404; malformed identifiers on matched routes are validation errors, not necessarily undefined paths.

```json
{"success":false,"status":404,"code":"NOT_FOUND","message":"The requested endpoint was not found."}
```

Changed bytes at an existing document association:

```json
{
  "success": false,
  "status": 409,
  "code": "DOCUMENT_CONTENT_CONFLICT",
  "message": "This document association already has different PDF content."
}
```

Never expose stack traces, credentials, sensitive SQL or internal file paths. The 500 fallback remains for genuinely unexpected errors. This table consolidates the documented implemented codes; superseded proposed duplicate-item and generic 403 labels are not new API promises.

## 16. Frontend Integration and Workflow

Use relative `/api` endpoints and `credentials: "same-origin"`. For JSON modifications, set Content-Type to application/json and include the fresh CSRF header. For multipart upload, use FormData and allow the browser to generate the Content-Type and boundary.

```javascript
const formData = new FormData();
formData.append("city", city);
formData.append("meetingDate", meetingDate);
if (stableSourceId) formData.append("stableSourceId", stableSourceId);
if (meetingSourceUrl) formData.append("meetingSourceUrl", meetingSourceUrl);
formData.append("officialUrl", officialUrl);
formData.append("documentType", documentType);
formData.append("file", pdfFile);
const response = await fetch("/api/documents", {
  method: "POST",
  credentials: "same-origin",
  headers: { [csrf.headerName]: csrf.token },
  body: formData
});
const data = await response.json();
if (!response.ok) throw new Error(data.message);
```

This illustrates a single request; the real shared request handler in `frontend/js/api.js` implements token lifecycle and the bounded recovery documented in §7. Avoid duplicate submissions and never replay uncertain modifying operations.

| Page | Integrated function |
| --- | --- |
| search.html | Published search, filters, detail links, export |
| login.html | Reviewer credential entry and session verification |
| upload.html | Metadata, PDF upload, duplicate/extraction feedback, page inspection |
| review.html | Draft creation/editing, evidence selection and editing, status, summary, guidance, publish |
| details.html | Published item, official source links, summary and separate guidance |

Reviewer workflow: authenticate → upload verified official PDF → use returned document and meeting IDs → inspect extracted pages or enter manual evidence → create draft → attach/inspect evidence (including relevant cross-meeting sources) → save supported status and optional summary → publish. The public then searches, views details and exports. After material edits, review and republish. Frontend must display the document's meeting and official URL for provenance, show actionable validation errors and never substitute mock data for live backend responses.

## 17. Testing and Acceptance Requirements

Use the README setup and an approved isolated database/storage configuration. From `backend/`, run `mvnw.cmd clean test` on Windows (or the equivalent Maven Wrapper command on other platforms). Set `CITY_TRACKER_FIXTURE_DIR` to the verified fixture location; absent configuration may skip the Dublin fixture integration tests. Report skipped tests separately. The presence of source PDFs under `dublin-fixtures/source-pdfs/` does not establish that they were uploaded into application storage.

| Area | Acceptance checks |
| --- | --- |
| Authentication and security | Valid login, invalid credentials, reviewer-only endpoints, token rejection/refresh, logout, no public draft access |
| PDF processing | Valid/invalid/oversized uploads; identical content reuse; distinct associations; 409 immutable-content conflict; per-page extraction; manual fallback; physical hash and byte-size verification |
| Items and evidence | Draft/not_verified defaults, unique official number, optional summary, multiple and cross-meeting evidence, ownership protection, remove/update, unsupported status rejection, transactional revalidation |
| Publication | At least one valid evidence record, accurate human-verified status, explicit publication, material changes return to draft, no automatic approval |
| Public workflow | Search/filter semantics, published-only list/details/export, exact counts, evidence and source URLs, separate guidance, JSON download |
| Frontend | Desktop/mobile layout, keyboard navigation, first-time user testing, working forms/navigation/errors, API connections and stale-token recovery |
| Database | Validated migrations, referential integrity, identity constraints, stored associations, shared content and canonical page preservation |

Demonstration acceptance requires three real Dublin council items from two meetings, including the December 1 winter storm preparation item, official Storm Preparedness resident guidance, an unverified outcome and an approved item backed by official minutes. Include multiple evidence sources. Verify the actual documents and excerpts before publishing; an agenda only establishes scheduling, not approval. A working staging deployment was an original project acceptance requirement; the team has agreed to prepare a local integrated demonstration video, with any outstanding deployment requirement subject to host/team confirmation.

## 18. Consolidated Verification Record

### 18.1 Shared candidate and refinements

- December 29: completed historical integration document provenance investigation in read-only scope (`cab6e6f`).
- December 30: backend refinements (`ebd9878`, subsequently `f8ef30e`) filtered null authority strings in AuthController, removed a duplicate Meeting import in DocumentUploadService and removed a redundant scheme-null check in HttpUrlValidator without changing HTTP(S) validation behavior. No API shape or migration changes were made by these corrections. The 56 targeted URL/upload-request tests passed; 317 distinct backend tests passed across complementary regression runs after correcting test-environment credentials.
- Michael's database refinement (`663b133`) retained all four migrations and strengthened the Dublin seed script against conflicting meeting identities. See [database refinement report](docs/DATABASE_REFINEMENT_REPORT.md).
- December 31: merged candidate `1df87ba` includes both refinements and the differentiated CSRF error/recovery and browser layout corrections. Sam reported 319 backend tests, 15 frontend automated checks and 82 live API checks passed. See the [integration verification at 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md). Shared continuation baseline: `09fc2c7`.

### 18.2 Independent final backend verification — January 1, 2027

Edward independently verified baseline `09fc2c7` on branch `feature/backend-final-verification`, using Java 21.0.6, Spring Boot 4.2.0, PostgreSQL 17.12, the disposable `city_decisions_tracker_test` database, configured Dublin fixtures and separate automated-test PDF storage. The local backend started on port 8083 in 5.9 seconds; health returned HTTP 200 / UP. Flyway validated four migrations at schema version 4; no further migration was required.

| Verification | Result |
| --- | --- |
| Full Maven regression: mvnw.cmd clean test | 319 passed; 0 failures, 0 errors, 0 skipped |
| Build | BUILD SUCCESS; exit code 0; elapsed 22.485 seconds |
| AuthenticationIntegrationTest | 8/8 passed |
| DocumentUploadIntegrationTest | 5/5 passed |
| DublinFixtureIntegrationTest | 4/4 passed |
| PdfProcessingIntegrationTest | 6/6 passed |
| JpaPersistenceIntegrationTest | 3/3 passed |
| Targeted HTTP status/access checks | 7/7 passed |
| Targeted stale-token recovery checks | 6/6 passed |

The targeted HTTP checks covered health 200, public items/export 200, anonymous reviewer items 401, an anonymous request under the protected `/api/reviewer/documents` path 401, undefined API route 404 and missing static resource 404. The protected-path status check is not evidence that `/api/reviewer/documents` is an implemented retrieval endpoint; the actual document routes are `/api/documents` (§6), verified previously. Reviewer login returned ROLE_REVIEWER and the authenticated session was confirmed. The stale pre-login token returned 403 `CSRF_INVALID`, preserved the authenticated session, and a fresh token permitted logout (200) followed by an unauthenticated session. Browser automatic retry was reported by Sam; Edward's independent checks used manual HTTP recovery.

The regression includes the four official fixture tests and verifies processing of the two Dublin PDFs (seven agenda pages and four minutes pages), PDF storage/reuse, DTO serialization, validation, evidence/publication and public search/export services. The complete backend regression result is recorded in [Backend_Regression_Results.txt](docs/week-2/backend-evidence/Backend_Regression_Results.txt). This file was prepared locally for Week 2 evidence; its inclusion in the final main branch remains part of the handoff.

### 18.3 Migration and integration verification history

On December 28, V3 and V4 were applied to a restored copy of the V2 historical integration database in `city_decisions_tracker_migration_test`, not to the original integration database.

| Migration | Description | Verified checksum |
| --- | --- | ---: |
| V1 | Create core schema | -700134485 |
| V2 | Shared PDF content and identity keys | -149604336 |
| V3 | Reconcile meeting and document schema | -1749419245 |
| V4 | Reconcile URL normalizer | 590071189 |

Before/after counts matched: 2 meetings, 3 documents, 3 PDF contents, 12 canonical pages, 0 items and 0 evidence. All four populated table fingerprints matched; no orphaned documents/pages or meeting/document URL normalization mismatches were found. Application startup and health were successful. This test did not demonstrate preservation of populated item/evidence tables or physical PDF files, nor exhaustive fallback uniqueness behavior.

Earlier local end-to-end browser testing demonstrated draft creation, agenda evidence attachment, unsupported approval rejection, supported scheduled status, publication, public search/details and export, automatic return to draft and public exclusion after edits. Temporary workflow test records were removed in the historical verification. Detailed phase-specific tests, fingerprints, runtime logs, commits and limitations remain in the [archived prior contract](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/API_Contract.md) and Week 1 evidence. Current results supersede earlier pending regression or browser-integration statements, not unresolved data issues.

## 19. Outstanding Matters and PDF Provenance

### 19.1 Historical integration database — reviewed, not corrected

The December 29 read-only investigation and January 1 follow-up concern Edward's separate historical `city_decisions_tracker_integration` database and its physical application storage. Do not confuse this dataset with the verified fixture database or disposable test database. Sam's merged-candidate verification confirmed official PDFs in his local environment but did not have access to Edward's historical storage/database.

The January 1 audit fixed a Windows PowerShell 5.1 JSON-array enumeration defect in `scripts/Verify-Dublin-Provenance.ps1`, assigning the parsed result before wrapping it as an array. Zero-, one- and multiple-record cases passed. The corrected read-only audit produced one PASS and two REVIEW results; it did not repair records or files.

| Historical document ID | Registered association | Bytes | Pages | Finding / action |
| --- | --- | ---: | ---: | --- |
| 1 | December 1, 2026 Dublin agenda | 103177 | 7 | PASS: exact official fixture SHA-256 and verified page content; preserve |
| 2 | December 1, 2026 Dublin minutes | 29200 | 1 | REVIEW: incorrect association; actual PDF is the Computer Basics Class Recap internship brief; controlled cleanup requires approval |
| 3 | November 17, 2026 Dublin minutes | 188955 | 4 | REVIEW: stored binary hash differs from official fixture; earlier persisted text fingerprints match all four pages; preserve and document |

All three registered physical PDFs existed and matched their database fingerprints in the December 29 investigation. January 1 physical hash/size inspection confirmed the same fingerprints and file sizes.

| PDF | SHA-256 |
| --- | --- |
| Document 1 and official agenda fixture | `54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a` |
| Document 2 — unrelated brief | `3a1826c7bb3c742fc9158458220ede5f688608a671e3d5d23a4034e21c96b4d2` |
| Document 3 — historical minutes | `e33a4d1520708aca79c22d4b29cc3ee6b61bbc7a8a1645b4666a3349f1506c39` |
| Official November 17 minutes fixture | `358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69` |

Document 2's single extracted page contained 1710 characters from the unrelated internship brief. The December 29 dependency check found no evidence references or other document associations sharing its content. This is a confirmed source-classification error, not an established PDF extraction/storage defect.

For Document 3, both files have the same byte size but different SHA-256 hashes. The earlier comparison of persisted text between historical Document 3 and reconciliation Document 2 found the following:

| Page | Matching character count | Matching MD5 text fingerprint |
| --- | ---: | --- |
| 1 | 1477 | `f48072a19131d97b79ab737da35487b5` |
| 2 | 1505 | `8d6dcab7efb2d58b6a5cba8932e7a485` |
| 3 | 1657 | `3f2d0cd97ddb1bbb74f3935a406112f3` |
| 4 | 700 | `599c29abea62369d0c33cab9586959ba` |
| Total | 5339 | 4/4 matched |

These findings support equivalent persisted extracted text, not binary or visual equivalence, metadata equivalence or the origin of the difference. The earlier record also contained the Emergency Operations Plan (item 5.2, approval through Resolution No. 99-26) and Zoning Regulations for Data Centers (item 8.1, discussed with direction to staff to bring back a proposed 45-day moratorium; not evidence that the moratorium itself was enacted). As of the December 29 dependency check, Document 3 also had zero evidence references and zero other associations sharing its content. No replacement is recommended on the available evidence.

### 19.2 Additional PDFs and corrective-action boundaries

December 29 recursive inspection identified 15 additional small PDFs (594–835 bytes) beyond the three registered application PDFs. The January 1 follow-up inventory distinguished three PDFs under `backend/storage/pdfs` from 20 PDFs under `backend/storage/automated-tests`. The 20 count is an inventory snapshot before the subsequent regression, not a permanent count. Location under test storage suggests test artifacts; each file's origin and database associations were not conclusively established. Do not automatically label them orphaned or delete them.

Preserve Documents 1 and 3. Seek explicit team authorization, a backup and fresh dependency checks before controlled removal of Document 2 and its exclusively associated content. Preserve suspected test artifacts until their purpose/ownership is established. Revalidate all IDs, relationships and hashes in the target database before any corrective operations; IDs are environment-specific. Never overwrite content at an existing hash path. No historical database records, physical files or migration history were changed by the provenance investigation. The audit script is read-only and flags mismatches for review.

### 19.3 Remaining limitations and approvals

- Historical data cleanup and any original integration database upgrade or Flyway repair require explicit team authorization; successful test-environment migrations are not that authorization.
- The original intermittent December 25 browser 403 cause remains unconfirmed, although the reproduced stale-token scenario is corrected. Natural expiry and all possible save-recovery/concurrent-edit scenarios have not been exhaustively verified.
- Concurrency, comprehensive rollback verification, large-export memory/performance and optional bulk evidence retrieval remain areas for further evaluation, not established defects.
- Semantic evidence accuracy and cross-meeting relevance remain human reviewer responsibilities. Retain implemented status downgrade and return-to-draft rules; confirm any policy change jointly.
- First-time user acceptance, final evidence consolidation, demonstration recording, staging/deployment disposition and team/host sign-off remain subject to coordinated completion.

## 20. Project Handoff and References

Shared repository: [Samp0603/city-decisions-tracker](https://github.com/Samp0603/city-decisions-tracker). Use the agreed main baseline, feature branches and reviewed pull requests. Do not force-push or remove unmerged work. Sam coordinates final integration and safe branch cleanup; each contributor updates their own technical documentation and evidence.

| Reference | Purpose |
| --- | --- |
| [README.md](README.md) | Concise user guide, local setup, tests and preview/deployment instructions — maintained by Sam |
| [Implementation plan](docs/IMPLEMENTATION_PLAN.md) | Project progress, deferred actions and final handoff status |
| [Database design decisions](docs/DATABASE_DESIGN_DECISIONS.md) | Approved architecture, identity and normalization rules |
| [Database refinement report](docs/DATABASE_REFINEMENT_REPORT.md) | Michael's database refinement and verification |
| [Dublin fixture manifest](dublin-fixtures/dublin-fixtures.json) | Verified source files, metadata and fingerprints |
| [Read-only provenance audit](scripts/Verify-Dublin-Provenance.ps1) | Physical PDF, association and extracted-page verification |
| [Week 1 evidence](docs/week-1/) | Preserved prior individual contributions and screenshots |
| [Week 2 summary](docs/week-2/Week_2_Summary.md) | Team contribution summary |
| [Week 2 backend evidence](docs/week-2/backend-evidence/) | Edward's backend verification and supporting evidence |
| [Week 2 frontend evidence](docs/week-2/frontend-evidence/) | Sam's frontend verification |
| [Week 2 database evidence](docs/week-2/database-evidence/) | Michael's database verification |
| [Week 2 demo](docs/week-2/demo/) | Demonstration recording/link — pending |
| [Historical API contract](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/API_Contract.md) | Full development and phase-specific verification history retained in Git |

Final handoff includes the repository, maintained technical documentation and setup/user guide, verified official fixtures, tests, individual evidence, demonstration recording or approved staging link, and required internship submission evidence through NexGenKlick. Do not treat local test success alone as production readiness, historical data cleanup or final team/host acceptance.
