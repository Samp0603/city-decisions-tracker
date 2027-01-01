# Week 2 — Backend Development Contribution

## Contributor Information

| Field | Details |
| --- | --- |
| Contributor | Edward Ssevume |
| Project | City Decisions Tracker |
| Role | Backend Developer |
| Host Organization | Catalysi Learning Solutions Inc. |
| Institution | Herzing College |
| Verification Date | January 1, 2027 |
| Shared Application Baseline | `09fc2c7` |
| Final Verification Branch | `feature/backend-final-verification` |

## 1. Contribution Overview

My Week 2 contribution focused on completing, refining and verifying
the Spring Boot backend and its integration with the frontend and
PostgreSQL database.

The work preserved the established application architecture,
API contracts, database relationships and previously verified
functionality while addressing identified backend issues,
improving maintainability and preparing final technical documentation.

## 2. Backend Implementation and Refinement

Completed activities include:

- Reviewer authentication and session management.
- REST API implementation and integration.
- PDF upload validation and content-addressed storage.
- SHA-256 duplicate PDF detection and shared content reuse.
- PDF text extraction and document-oriented page retrieval.
- Reviewer item creation and editing.
- Evidence creation, modification and removal.
- Decision status validation and publication.
- Published item search, filtering and details.
- Public JSON export.
- Standardized API validation and error responses.

The final backend refinement included three targeted corrections:

1. Added defensive null-authority filtering in AuthController.
2. Removed a duplicate import in DocumentUploadService.
3. Removed redundant URL scheme validation in HttpUrlValidator.

These corrections preserved existing API behavior and did not
require database migration changes.

## 3. Outstanding Issue Investigation

### Undefined API Routes

Investigated undefined endpoints incorrectly returning HTTP 500.

Implemented and verified targeted exception handling that returns
HTTP 404 without removing the generic unexpected-error handler.

### Authentication and CSRF

Verified reviewer authentication, session persistence,
stale-token rejection, fresh-token recovery and logout.

The final merged application distinguishes CSRF_INVALID responses
from ordinary FORBIDDEN authorization failures.

The reproduced stale-token browser scenario was corrected through
coordinated integration work. The original historical intermittent
HTTP 403 root cause remains unconfirmed.

### PDF Provenance

Completed a read-only investigation of historical document
associations, physical PDF files and extracted page fingerprints.

Corrected a Windows PowerShell 5.1 JSON-array handling issue in
the read-only Dublin provenance verification script.

The corrected script successfully processed zero, one and
multiple records.

## 4. Final Backend Verification

Independent verification was performed against the merged
application baseline using Java 21, Spring Boot, PostgreSQL 17.12
and an authorized disposable test database.

| Verification | Result |
| --- | --- |
| Application startup | Successful |
| Application health | HTTP 200 / UP |
| Flyway migration validation | 4/4 successful |
| Database schema version | V4 |
| Full backend regression | 319/319 passed |
| Test failures | 0 |
| Test errors | 0 |
| Skipped tests | 0 |
| Dublin fixture integration tests | 4/4 passed |
| Authentication integration tests | 8/8 passed |
| Document upload integration tests | 5/5 passed |
| PDF processing integration tests | 6/6 passed |
| JPA persistence integration tests | 3/3 passed |
| Targeted API and access control checks | 7/7 passed |
| Targeted CSRF verification checks | 6/6 passed |
| Maven build result | BUILD SUCCESS |
| Maven exit code | 0 |

The individual integration test class totals are included in
the 319-test regression result.

Official Dublin fixture processing verified seven agenda pages
and four minutes pages, totaling 11 extracted pages.

Database-dependent automated testing used the authorized
disposable city_decisions_tracker_test database and separate
automated-test PDF storage.

## 5. Database Migration Integration

Independently verified Flyway V3 and V4 against a restored
copy of the historical V2 integration database.

Confirmed migration compatibility, populated table fingerprint
preservation, applicable referential integrity checks and
successful application startup.

The original integration database was not upgraded during
this independent verification.

## 6. Historical Document Provenance Findings

| Document | Finding | Recommended Action |
| --- | --- | --- |
| Document 1 | Official December 1 agenda matches the fixture fingerprint | Preserve |
| Document 2 | Unrelated internship project brief incorrectly associated with official minutes | Authorized corrective cleanup required |
| Document 3 | Matching extracted page fingerprints despite different PDF binary fingerprint | Preserve and document discrepancy |

Additional PDFs were identified in automated-test storage.

Their directory location suggests testing artifacts, but
individual file origins and associations were not conclusively
established. No unauthorized deletion was performed.

No historical database records or physical PDFs were modified
during the provenance investigations.

Corrective data operations remain subject to team approval,
backup safeguards and dependency revalidation.

## 7. Technical Documentation

Completed consolidation of:

- API_Contract.md: reduced from 3,844 to 778 lines.
- docs/IMPLEMENTATION_PLAN.md: reduced from 835 to 258 lines.

The consolidated documents preserve current API specifications,
approved architecture, verification results, historical audit
references and outstanding corrective-action requirements.

Sam's concise README and Michael's database documentation
remain under their respective ownership.

## 8. Supporting Evidence

- [Backend regression results](Backend_Regression_Results.txt)
- [Consolidated API contract](../../../API_Contract.md)
- [Implementation plan](../../IMPLEMENTATION_PLAN.md)
- [Database refinement report](../../DATABASE_REFINEMENT_REPORT.md)
- [Read-only Dublin provenance script](../../../scripts/Verify-Dublin-Provenance.ps1)

### Screenshot Evidence

| Evidence | Screenshot |
| --- | --- |
| Backend startup and Flyway validation | [01 - Backend Startup](01_Backend_Startup.png) |
| Automated regression results | [02 - Backend Regression](02_Backend_Regression_Results.png) |
| API and access control verification | [03 - API Verification](03_API_Verification.png) |
| Reviewer authentication and session management | [04 - Reviewer Authentication](04_Reviewer_Authentication.png) |
| CSRF protection and token recovery | [05 - CSRF Recovery](05_CSRF_Recovery_Verification.png) |
| Historical PDF provenance findings | [06 - PDF Provenance](06_PDF_Provenance_Verification.png) |
| PDF storage and extraction tests | [07 - PDF Storage and Extraction](07_PDF_Storage_and_Extraction.png) |

## 9. Completion Status

Backend implementation, targeted refinement and consolidated
local backend verification are complete within the agreed scope.

All 319 automated backend tests passed in one full regression
execution, with zero failures, errors or skipped tests.

Supporting screenshot evidence has been captured. Remaining activities include
documentation review, shared repository consolidation,
demonstration recording and coordinated team acceptance.

Historical data corrections remain separately tracked and
require explicit authorization.

## 10. Conclusion

The backend provides the implemented document processing,
reviewer workflow, evidence management, publication, public search
and JSON export functionality required by the City Decisions
Tracker application.

The final verification demonstrates successful local backend
operation and integration with the approved database architecture.

Final project acceptance remains subject to coordinated team review.
