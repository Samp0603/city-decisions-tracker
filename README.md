# City Decisions Tracker

## Project Overview

City Decisions Tracker is a web application designed
to convert official council documents into searchable,
evidence-supported decision records.

The application allows authorized reviewers to upload
official PDF documents, inspect extracted text, manage
supporting evidence and publish verified records that
residents can search, view and export.

The initial implementation focuses on official Dublin
council documents.

---

## Project Objectives

- Improve access to official council decisions.
- Present decision information in a searchable format.
- Link decisions to official supporting evidence.
- Distinguish verified decisions from unverified outcomes.
- Provide concise, evidence-supported decision summaries.
- Maintain clear official source references.
- Separate resident guidance from decision evidence.
- Prevent unsupported approval claims.
- Provide a secure reviewer workflow.

---

## Core Features

### Private Reviewer Features

- Reviewer authentication.
- Official PDF document upload.
- Document metadata collection.
- SHA-256 duplicate PDF detection.
- Preservation of official source URLs and meetings.
- PDF text extraction by page.
- Manual evidence entry.
- Draft record creation and editing.
- Decision summary management.
- Multiple evidence sources.
- Evidence inspection and source links.
- Decision status management.
- Record publishing.

### Public Features

- Published decision search.
- Keyword filtering.
- City filtering.
- Topic filtering.
- Meeting date filtering.
- Decision status filtering.
- Published item details.
- Decision summaries.
- Official supporting evidence.
- Official source links.
- Separate resident guidance links.
- Published JSON export.

---

## Team Responsibilities

| Developer | Role | Responsibilities |
| --- | --- | --- |
| Sam | Frontend | HTML, CSS, JavaScript, responsive design, API integration, first-time user and workflow testing |
| Edward | Backend | Java 21, Spring Boot, REST API, Spring Security, PDFBox, business logic and backend integration |
| Michael | Database | PostgreSQL schema, relationships, migrations, constraints, data integrity and database integration |

---

## Technologies

### Frontend

- HTML5
- CSS3
- Vanilla JavaScript
- Fetch API
- FormData
- JSON
- Responsive Web Design

### Backend

- Java 21
- Spring Boot
- Maven
- Spring Security
- Spring Data JPA
- Apache PDFBox
- SHA-256 Hashing
- REST API

### Database

- PostgreSQL 17.12
- SQL
- Relational database design
- Database constraints
- Database migrations

### Development Tools

- Visual Studio Code
- IntelliJ IDEA
- Git
- GitHub
- Browser Developer Tools

---

## System Architecture

    Frontend
    HTML / CSS / JavaScript
    Sam
             |
             | HTTP / REST API / JSON
             |
    Backend
    Spring Boot / Java 21
    Edward
             |
             | JDBC / JPA
             |
    Database
    PostgreSQL 17.12
    Michael

The frontend communicates with the backend through
REST API requests.

The backend manages authentication, PDF processing,
validation, publication rules and database communication.

The database stores application records and maintains
relational data integrity.

---

## Repository Structure

    city-decisions-tracker/
    |
    |-- backend/
    |
    |-- database/
    |
    |-- frontend/
    |   |
    |   |-- js/
    |   |   |-- api.js
    |   |   |-- details.js
    |   |   |-- login.js
    |   |   |-- review.js
    |   |   |-- search.js
    |   |   |-- upload.js
    |   |
    |   |-- details.html
    |   |-- index.html
    |   |-- search.html
    |   |-- login.html
    |   |-- review.html
    |   |-- style.css
    |   |-- upload.html
    |
    |-- .gitignore
    |-- API_Contract.md
    |-- README.md

The backend and database folder structures will
be expanded as their implementations progress.

Temporary .gitkeep files may be removed once
actual project files are added.

---

## Frontend Files

| File | Purpose |
| --- | --- |
| index.html | Home / project introduction |
| search.html | Public decision search |
| login.html | Reviewer authentication |
| upload.html | Official PDF upload |
| review.html | Item review, evidence and publishing |
| details.html | Published item details |
| style.css | Shared responsive application styling |
| js/api.js | Shared REST API and security functions |
| js/login.js | Reviewer login functionality |
| js/search.js | Public search, filtering and JSON export |
| js/upload.js | PDF upload and extraction feedback |
| js/review.js | Item management, summaries, evidence and publishing |
| js/details.js | Published item information and evidence display |

---

## Data Model

The application uses the following logical entities:

- Meeting
- Item
- Document
- DocumentPage
- Evidence

### Meeting

Stores city and council meeting information.

### Item

Stores the official item number, title, topic,
decision status, publication state, decision summary
and optional resident guidance URL.

### Document

Stores official source information, meeting
associations and PDF extraction status.

### DocumentPage

Stores PDF text by page using positive page numbers
and a unique document and page number constraint.

### Evidence

Associates an item with an official document,
page or section reference and supporting excerpt.

The final database implementation may include
additional normalized PDF content structures to
support duplicate content reuse.

---

## Decision Status Values

| Status | Description |
| --- | --- |
| scheduled | Item appears on an official meeting agenda |
| recommended | Official staff report recommends an action |
| discussed | Official records document discussion |
| approved | Official action records establish approval |
| not_verified | The decision outcome is not established |

Approval requires qualifying official evidence.

An agenda or staff report alone cannot establish
that an item was approved.

---

## Publication States

| State | Description |
| --- | --- |
| draft | Private record requiring review |
| published | Record available through public endpoints |

New items default to draft and not_verified.

Publication state is managed by the backend.

Published does not automatically mean Approved.

---

## Decision Summary

The agreed decisionSummary field allows
reviewers to provide a concise explanation of
a decision supported by official evidence.

Agreed specification:

- JSON field: decisionSummary
- Database column: decision_summary
- Java type: String
- PostgreSQL type: VARCHAR(2000)
- Maximum length: 2000 characters
- Required: No
- Default value: NULL

The summary remains separate from decision status
and supporting evidence.

Published summaries are displayed on the public
item details page and included in JSON export.

The database field is agreed and is supported by the integrated item APIs.

---

## PDF Processing

The backend uses Apache PDFBox to extract
text from uploaded PDF documents.

Extracted text is accessible by page through the implemented document pages endpoint.

SHA-256 hashing is used to detect identical
PDF content and avoid unnecessary repeated
extraction.

Official source URLs and valid meeting associations
must remain available even when PDF content is reused.

Manual evidence entry remains available when
automatic extraction fails.

OCR and automated web crawling are outside the
initial project scope.

---

## Authentication and Security

The implemented reviewer authentication uses Spring Security with session-based access and CSRF protection. Reviewer item, evidence and publishing APIs are integrated; public search, item detail and JSON export APIs are also available.

Private reviewer functionality includes:

- PDF uploads.
- Document retrieval.
- Extracted PDF text.
- Draft creation.
- Record editing.
- Evidence management.
- Publishing.

Public functionality includes:

- Published record search.
- Published item details.
- Published JSON export.

State-changing requests require CSRF protection.

Backend authorization remains mandatory even when
private interface elements are hidden.

Actual passwords, database credentials and
environment secrets must not be committed to GitHub.

---

## API Documentation

See the [API Contract](API_Contract.md) for the
complete integration specifications.

The API contract includes:

- REST API endpoints.
- Request and response structures.
- Data models.
- Decision status rules.
- Field length restrictions.
- Decision summary specification.
- PDF duplicate handling.
- PDF page extraction.
- Evidence consistency.
- Authentication and authorization.
- CSRF protection.
- Validation requirements.
- Error response formats.
- Integration testing requirements.

API Base URL:

    /api

Proposed Local Backend Address:

    http://localhost:8080

---

## Local Development

### Prerequisites

- Git
- Modern web browser
- Java 21
- Maven
- PostgreSQL 17.12
- Visual Studio Code or IntelliJ IDEA

Frontend-only visual development does not
require Java or PostgreSQL.

---

## Clone Repository

```bash
git clone https://github.com/Samp0603/city-decisions-tracker.git
```

```bash
cd city-decisions-tracker
```

---

## Frontend Setup

1. Open the repository in Visual Studio Code.
2. Open frontend/index.html.
3. Install the Live Server extension if needed.
4. Select Open with Live Server.
5. Test the public search and login layouts.
6. Use Browser Developer Tools to test responsive layouts.

Live Server supports frontend visual development.

Full reviewer authentication, uploads, evidence
management, publishing, search and JSON export
require a connected backend.

The frontend uses relative same-origin API requests:

```javascript
const API_BASE_URL = "/api";
```

For integrated testing, serve the frontend through Spring Boot using the command below rather than Live Server. The currently implemented APIs support reviewer authentication, PDF upload and extracted page retrieval. Document listing, item/evidence editing, publication, public search, details and export are awaiting backend controllers. The corresponding frontend views display their pending status.

Node.js is not required to run the frontend.

---

## Backend Setup

The backend uses Java 21, Spring Boot and Maven.

Once the backend application has been initialized:

1. Open the backend project in IntelliJ IDEA.
2. Configure Java 21.
3. Configure the PostgreSQL database connection.
4. Configure the required environment variables.
5. Apply the database schema or migrations.
6. Start the Spring Boot application.
7. Verify REST API connectivity.

A typical Maven startup command is:

```bash
mvn spring-boot:run
```

If the project contains a Maven Wrapper, use the
appropriate wrapper command instead.

The final backend startup instructions will be
maintained by Edward.

---

## Database Setup

Database System:

    PostgreSQL 17.12

Database Name:

    city_decisions_tracker

Default Database Port:

    5432

Database responsibilities include:

- Creating the database schema.
- Establishing entity relationships.
- Creating database migrations.
- Enforcing mandatory foreign keys.
- Enforcing unique item constraints.
- Enforcing positive PDF page numbers.
- Supporting decision summaries.
- Supporting duplicate content detection.
- Supporting evidence consistency.

Final database initialization and migration
instructions will be maintained by Michael.

Database credentials must be configured securely
and excluded from GitHub.

---

## Integrated Application Setup

Use a team-approved local PostgreSQL database and configure `CITY_TRACKER_DB_URL`, `CITY_TRACKER_DB_USERNAME`, `CITY_TRACKER_DB_PASSWORD`, `CITY_TRACKER_REVIEWER_USERNAME` and `CITY_TRACKER_REVIEWER_PASSWORD` in your terminal (never commit secrets). Optionally set `CITY_TRACKER_STORAGE_DIR` to a disposable test storage directory. Startup can apply Flyway migrations; do not point it at a shared database without approval.

From the repository root in Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.web.resources.static-locations=file:../frontend/"
```

On macOS or Linux:

```bash
cd backend
./mvnw spring-boot:run '-Dspring-boot.run.arguments=--spring.web.resources.static-locations=file:../frontend/'
```

Open [http://localhost:8080/index.html](http://localhost:8080/index.html) in your browser (public search is at `search.html`). Spring Boot serves the frontend files from the adjacent directory, keeping authentication cookies, CSRF and `/api` requests same-origin. This is a local development startup option, not a production packaging change. Firebase Hosting currently serves static files only; it is not connected to Spring Boot, so use the local same-origin setup for API testing.

### Frontend automated checks

Run `node --test frontend/tests/integration.test.cjs` from the repository root (Node 21+). These tests mock API responses; they do not run Spring Boot, Flyway, PostgreSQL or verify physical PDF storage.

### Sprint Week 1 browser smoke test — pending coordinated live verification

1. Sign in using the configured reviewer credentials.
2. Upload a Dublin fixture PDF using the matching meeting identity and official document URL in `dublin-fixtures/dublin-fixtures.json`.
3. In Developer Tools → Network, verify `POST /api/documents` returns 201 (new association) or 200 (existing association); record the document and meeting IDs.
4. Inspect the extracted page text and refresh status; verify `GET /api/documents/{documentId}/pages` returns 200 with matching document ID and ordered pages. Expected counts for the Dublin minutes and agenda are 4 and 7 respectively.
5. Re-upload the same association and bytes; confirm the document ID stays the same and `duplicate` is true. A different association with identical bytes should return 201 and a distinct document ID with `duplicate: true`.
6. Sign out and verify private upload/pages requests require reviewer authentication. Record screenshots and any real failures. Do not expose session cookies or credentials in screenshots.

The integrated reviewer page supports document inspection, draft item creation, item updates, evidence management and publication. Public search, item details and JSON export endpoints are implemented and integrated.

Backend regression verification passed 317 distinct tests across two runs, with zero failures and zero errors, including all four official Dublin fixture tests. All six frontend automated integration tests passed.

The official Dublin agenda and minutes were verified in an isolated reconciliation environment. Both physical PDF files matched their expected SHA-256 hashes and byte sizes, and all 11 extracted pages were persisted successfully.

The V2-compatible Dublin seed is included at `backend/src/main/resources/db/seed/dublin_fixture_seed.sql`. Do not assume repository PDFs are already present in a demonstration environment's storage. Database seed records do not automatically establish physical PDF availability.

---

## Repository Branches

| Branch | Purpose |
| --- | --- |
| main | Shared stable City Decisions Tracker application |
| computer-basics-recap | Preserved previous internship project |
| feature/frontend | Sam's frontend development |

Current backend/database development branches include:

- `feature/backend-initialization` — backend foundation
- `feature/document-upload` — document upload development
- `feature/database-completion` — Database V2 and document/authentication API foundation

Each developer may maintain their own
assigned feature branch.

---

## Git Development Workflow

The team uses feature branches and pull requests
to coordinate development.

### Create a Feature Branch

```bash
git switch main
git pull origin main
git switch -c feature/your-component
```

### Save and Commit Changes

```bash
git status
git add path-to-assigned-component
git commit -m "Describe completed changes"
```

### Push Feature Branch

```bash
git push -u origin feature/your-component
```

### Pull Request Workflow

1. Push the completed feature branch.
2. Open the repository on GitHub.
3. Create a pull request.
4. Select main as the base branch.
5. Select the feature branch as the compare branch.
6. Describe the changes and testing performed.
7. Request team review.
8. Resolve identified issues.
9. Complete integration testing.
10. Merge approved changes into main.

Shared API or database changes must be communicated
before integration.

Avoid direct changes to main during feature development.

Do not force-push shared branches.

---

## Testing

### Frontend Testing

- Desktop layouts.
- Tablet layouts.
- Mobile layouts.
- Navigation.
- Form validation.
- Error handling.
- Decision summary character limits.
- JavaScript file loading.
- First-time user testing.

### Backend and Database Testing

- Reviewer authentication.
- CSRF protection.
- Unauthorized request rejection.
- PDF upload validation.
- Duplicate PDF detection.
- Official source preservation.
- PDF page extraction.
- Manual evidence support.
- Database relationship constraints.
- Decision summary persistence.
- Evidence consistency.
- Decision status validation.

### Workflow Testing

- Reviewer login.
- Document upload.
- Extracted page inspection.
- Draft creation.
- Decision summary entry.
- Evidence creation and editing.
- Decision status selection.
- Publication.
- Public search.
- Public item details.
- JSON export.
- Reviewer logout.

Draft records must never be exposed through
public search, item details or JSON export.

---

## Demonstration Requirements

The initial demonstration will use:

- Three real Dublin council items.
- Two official council meetings.
- Winter storm preparation from the December 1 meeting.
- An official Storm Preparedness resident guidance link.
- An item with an unverified outcome.
- An approved item supported by official meeting minutes.
- Multiple linked evidence sources.

All demonstration records must use verified
official council documents.

Example data used during development must not
be presented as verified council decisions.

---

## Project Scope Exclusions

The following features are outside the
initial project scope:

- Live alerts.
- Real resident data.
- Chatbot functionality.
- Automatic publication.
- Multi-city rollout.
- NexGenKlick application integration.
- Automated web crawling.
- OCR.

---

## Project Status

**Last Updated:** December 25, 2026

**Current Status:** Integrated application locally verified; coordinated team acceptance pending.

**Integration Branch:** `integration/final-system-testing`

### Sprint Week 1 — Foundation Implementation

The foundational frontend, backend and database components have been implemented.

Completed capabilities include:

- Database V2 schema and Flyway migrations.
- Reviewer authentication and session management.
- CSRF protection.
- Official PDF document upload.
- SHA-256 duplicate content detection.
- Document identity and content conflict validation.
- Shared PDF content storage.
- PDF text extraction by page.
- Windows-compatible PDF storage.
- Official document and meeting association management.

Local Dublin fixture reconciliation was performed in an isolated environment. Phase 19.3 independently verified Flyway V3 and V4 against a restored copy of the original V2 integration database. Phase 19.5.3 subsequently completed the original integration document provenance investigation. All three registered physical PDFs matched their recorded database fingerprints. One incorrect document association was confirmed, while the November 17 minutes demonstrated matching extracted text fingerprints despite a different binary fingerprint from the official fixture. Authorized corrective data operations and coordinated team acceptance remain pending.

### Sprint Week 2 — Reviewer and Public Workflows

The core reviewer and public workflows have been implemented.

Completed capabilities include:

- Reviewer document retrieval.
- Draft decision record creation and editing.
- Supporting evidence management.
- Centralized decision status validation.
- Evidence-supported item publication.
- Automatic return to draft following changes to published records.
- Public search with dynamic filters.
- Published item detail display.
- Official evidence and source link presentation.
- Public JSON export.
- Published-only public access.

### Phase 18 — Final System Integration

The frontend and backend implementations have been consolidated into the integration branch while preserving the Database V2 foundation.

Local verification included:

- Backend regression testing.
- Frontend and backend API interoperability.
- Browser-based reviewer workflow testing.
- PDF page inspection and supporting evidence creation.
- Rejection of unsupported decision statuses.
- Successful item publication.
- Public search and filtering.
- Public item detail presentation.
- Browser-based JSON file downloads.
- UTF-8 character preservation.
- Draft record exclusion from public search and export.
- Reviewer endpoint access restrictions.
- Temporary integration test data cleanup.

### Backend Regression Results

The initial full backend regression run produced:

| Metric | Result |
|---|---:|
| Total tests | 317 |
| Passed | 313 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 4 |
| Build status | SUCCESS |

The four skipped tests required configuration of the Dublin fixture directory.

Detailed implementation and verification information is maintained in `API_Contract.md`.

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

### Local Integration Verification

The integrated application demonstrated the core end-to-end workflow:

1. Reviewer authentication.
2. Official document selection.
3. Draft decision record creation.
4. Supporting evidence inspection and attachment.
5. Decision status validation.
6. Item publication.
7. Public search and item detail access.
8. JSON export.
9. Published record modification and return to draft.
10. Exclusion of unpublished records from public access.

Temporary end-to-end test records were removed following verification.

### Additional Integration Verification — December 26, 2026

Michael reported successful database and backend integration
verification on December 26, 2026, including:

- Reviewer authentication.
- Official Dublin PDF upload, storage and extraction.
- Duplicate PDF detection.
- Persistence of all 11 extracted pages.
- Item and evidence management.
- Publication, public search and item details.
- JSON export.
- Successful execution of all 317 backend tests with zero
  failures, errors or skips.

These results were incorporated into Michael's branch
`feature/frontend-integration` at commit `52701d7`.

The supporting Week 1 deliverables from all three developers
were subsequently consolidated into the main branch.

See the [Week 1 Summary](https://github.com/Samp0603/city-decisions-tracker/blob/main/docs/week-1/Week_1_Summary.md)
on the main branch for the supporting evidence.

### Phase 19.3 — Database Migration Verification

Completed on December 28, 2026.

Michael's V3 and V4 Flyway migrations were independently
verified against a restored copy of the existing V2 integration
database without upgrading the original database.

#### Migration Verification Environment

| Component | Configuration |
| --- | --- |
| Java | 21.0.6 |
| Spring Boot | 4.2.0 |
| PostgreSQL | 17.12 |
| Migration source commit | `52701d7` |
| Verification branch | `verification/v3-v4-migrations` |
| Verification database | `city_decisions_tracker_migration_test` |
| Application port | 8082 |

#### Flyway Migration Results

| Version | Description | Result |
| --- | --- | --- |
| V1 | Create core schema | Validated |
| V2 | Shared PDF content and identity keys | Validated |
| V3 | Reconcile meeting and document schema | Applied successfully |
| V4 | Reconcile URL normalizer | Applied successfully |

#### Data Preservation and Integrity Results

| Verification | Result |
| --- | --- |
| Meetings preserved | 2 of 2 |
| Documents preserved | 3 of 3 |
| PDF content records preserved | 3 of 3 |
| Extracted pages preserved | 12 of 12 |
| Matching populated table fingerprints | 4 of 4 |
| Document URL normalization mismatches | 0 |
| Meeting URL normalization mismatches | 0 |
| Orphaned documents | 0 |
| Orphaned extracted pages | 0 |
| Meeting identity constraint validated | PASS |
| Fallback unique index verification | PASS |
| Application health | UP |

The V3 and V4 migrations were successfully applied in
33 milliseconds. Spring Boot started in 5.349 seconds.

All four populated table fingerprints matched between the
original and migrated databases, providing strong evidence
that existing records, relationships, metadata and extracted
PDF text were preserved.

#### Verification Limitations

- The migration dataset contained no item or evidence records.
- Physical PDF files were outside the migration test scope.
- The full automated regression suite was not repeated during
  this migration verification.
- Original integration document provenance investigation completed in Phase 19.5.3. Document 1 matches the official December 1 agenda fixture. Document 2 is an incorrectly associated internship project brief requiring authorized cleanup. Document 3 has matching extracted text fingerprints across all four pages despite a different PDF binary fingerprint from the official November 17 minutes fixture. Preservation of Documents 1 and 3 is recommended. No corrective data operations have been performed.

#### Migration Approval Status

V3 and V4 are suitable for incorporation into the consolidated
application branch based on the verified dataset.

The original integration database remains at V2 and has not
been upgraded. Any upgrade requires explicit approval and
appropriate backup and recovery arrangements.

Detailed verification results are documented in
[API_Contract.md](API_Contract.md) under Phase 19.3.

### Outstanding Tasks Before Final Acceptance

- Coordinated frontend, backend and database team acceptance.
- Independent official source provenance confirmation.
- Shared environment and final deployment verification.
- Further CSRF token lifecycle verification.
- Frontend responsiveness and presentation improvements.
- Large-export performance evaluation.
- Concurrent modification and duplicate submission considerations.
- Final documentation and project handover approval.
- Complete application branch consolidation, including the
  verified V3 and V4 migrations.
- Obtain explicit approval before upgrading the original
  integration database.
- Undefined API route error handling has been corrected and
  independently verified in the isolated V4 environment.
  Undefined endpoints now return HTTP 404 with the standard
  NOT_FOUND response. All four targeted runtime checks passed.
  Consolidated application verification remains pending.
- Authentication and CSRF security investigation completed on December 28, 2026. All 11 targeted runtime checks passed in the isolated V4    environment, confirming correct authentication, stale-token rejection, fresh-token acceptance and session invalidation. No security implementation changes were required. The original intermittent browser HTTP 403 root cause remains unconfirmed, with focused reviewer workflow verification pending under Phase 19.6.
- Perform targeted verification of the consolidated application.

### Overall Project Readiness

The core application functionality has been implemented and locally verified.

The project is ready for coordinated team review and acceptance testing.

Local verification does not constitute final production readiness or formal project approval.

## Project Deliverables

- Shared GitHub repository.
- Frontend application.
- Spring Boot backend.
- PostgreSQL database.
- Database schema and migrations.
- API contract.
- README documentation.
- Official public-source fixtures.
- Automated tests.
- User testing evidence.
- Workflow testing evidence.
- Staging deployment or demonstration recording.
- Individual contribution evidence.

---

## Project Context

Developed as part of the Herzing College
Software Development internship project with
Catalyst Learning Solutions Inc.

Team Members:

- Sam — Frontend Development
- Edward — Backend Development
- Michael — Database Development

## Phase 19.5.3 — Document Provenance Investigation

**Verification date:** December 29, 2026

**Investigation status:** COMPLETE

A read-only investigation of the original integration database, physical PDF storage and verified Dublin fixtures established the following results:

| Verification | Result |
|---|---|
| Registered physical PDFs available | 3/3 |
| Physical SHA-256 fingerprints matching database records | 3/3 |
| December 1 agenda matching official fixture | Confirmed |
| Incorrect document association | Document ID 2 |
| November 17 minutes extracted page fingerprints matching official fixture | 4/4 |
| November 17 minutes matching extracted character count | 5339 |
| Evidence references for Documents 2 and 3 | 0 |
| Other document associations sharing their respective PDF content | 0 |

### Resolution recommendations

- Preserve Document 1 because its physical PDF matches the official agenda fixture.
- Request explicit team authorization for controlled cleanup of Document 2, which contains the unrelated Computer Basics Class Recap internship project brief.
- Preserve Document 3 because all four persisted extracted page fingerprints match those of the verified November 17 minutes fixture.
- Document the unresolved binary fingerprint discrepancy for Document 3 without performing an unsupported PDF replacement.
- Preserve the fifteen additional small PDFs identified during recursive storage inspection until their purpose and associations are independently established.

No database records, physical files, application source code or migration history were modified during this investigation.

The detailed investigation report is available in [API_Contract.md](API_Contract.md).

Phase 19.5.3 investigation is complete. Corrective data operations remain subject to explicit team authorization and appropriate backup safeguards. These deferred operations do not prevent progression to Phase 19.6 targeted application verification.

---

## Backend Refinement and Regression Verification

- **Date:** December 30, 2026
- **Backend developer:** Edward Ssevume
- **Shared baseline:** `12df6d7`
- **Refinement branch:** `feature/backend-refinement`
- **Status:** Implementation and regression verification completed; publication pending.

Following the team's repository consolidation, the backend was reviewed and refined to improve code quality, maintainability and defensive programming while preserving the established architecture and functionality.

### Completed Backend Refinements

- Added null-authority protection in `AuthController.java`.
- Removed a duplicate import in `DocumentUploadService.java`.
- Simplified a redundant validation condition in `HttpUrlValidator.java`.
- Preserved existing REST endpoints, API response structures, database migrations and test source files.
- Preserved the previously implemented HTTP 404 correction for undefined API endpoints.

### Final Verification Results

| Verification | Result |
|---|---|
| Targeted backend unit tests | 56/56 passed |
| Comprehensive regression after database credential correction | 311/317 passed |
| Remaining authentication integration tests | 6/6 passed |
| Consolidated distinct backend tests | 317/317 passed |
| Official Dublin fixture integration tests | 4/4 passed |
| Unresolved automated test errors | 0 |
| Assertion failures | 0 |
| Skipped tests | 0 |
| Flyway migration validation | 4/4 successful |
| Dedicated test database schema | V4 |

All 317 distinct backend tests passed across two complementary regression runs. The initial database and reviewer credential configuration issues were resolved without further application code changes.

Database-dependent regression testing targeted the authorized disposable database `city_decisions_tracker_test`, using separate automated PDF storage.

### Outstanding Matters

- The previously reported intermittent browser HTTP 403 behavior remains subject to further investigation if reproduced.
- Document provenance and classification concerns remain subject to separate authorized data reconciliation and team coordination.
- Final Git publication and coordinated team acceptance remain pending.

For detailed implementation changes, regression results, migration verification and testing limitations, refer to [API_Contract.md](API_Contract.md) under **Backend Refinement and Final Regression Verification**.
