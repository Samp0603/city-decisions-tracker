# Week 2 - City Decisions Tracker Contribution Summary

## Backend Development - Edward Ssevume

### Completed Contributions

- Completed backend API, PDF processing, reviewer authentication,
  evidence management, publication, public search and JSON export
  implementation and integration.
- Refined backend code through targeted maintainability and
  defensive programming corrections.
- Verified shared PDF content storage, duplicate detection and
  document-oriented extracted page retrieval.
- Independently verified Flyway V3 and V4 compatibility in an
  isolated database environment.
- Corrected undefined API route handling to return HTTP 404.
- Verified reviewer authentication, CSRF enforcement,
  stale-token recovery and session invalidation.
- Investigated historical PDF provenance discrepancies.
- Corrected Windows PowerShell 5.1 JSON-array handling in the
  read-only Dublin provenance verification script.
- Consolidated the API contract and implementation plan while
  preserving relevant technical requirements and audit history.

### Final Backend Verification

Verification date: January 1, 2027.

Shared application baseline: `09fc2c7`.

| Verification | Result |
| --- | --- |
| Application startup | Successful |
| Application health | HTTP 200 / UP |
| Flyway migration validation | 4/4 successful |
| Backend automated regression | 319/319 passed |
| Failures, errors and skipped tests | 0 |
| Official Dublin fixture integration tests | 4/4 passed |
| Official PDF extracted pages | 11 |
| Targeted API and access control checks | 7/7 passed |
| Targeted CSRF checks | 6/6 passed |
| Maven build | BUILD SUCCESS |

All database-dependent final regression tests used an authorized
disposable test database and separate automated-test PDF storage.

### Outstanding Historical Data Matters

The historical document provenance investigation confirmed one
incorrect document association and a separate PDF binary fingerprint
discrepancy despite matching persisted extracted page fingerprints.

The findings have been documented. No unauthorized database records,
PDF files or migration history were modified. Corrective operations
remain subject to team authorization and appropriate safeguards.

### Supporting Evidence

- [Individual backend contribution report](backend-evidence/Edward_Ssevume_Backend_Contribution.md)
- [Backend regression results](backend-evidence/Backend_Regression_Results.txt)
- [Backend screenshot evidence](backend-evidence/)
- [Consolidated API contract](../../API_Contract.md)
- [Updated implementation plan](../IMPLEMENTATION_PLAN.md)

### Status

Backend implementation, refinement and independent local verification
are complete within the agreed scope.

Supporting backend evidence has been prepared for final integration.
Final team acceptance and demonstration remain pending.

## Database — Michael

- Verified Flyway V1–V4, schema constraints and referential integrity against
  isolated PostgreSQL and read-only local database results.
- Verified the official Dublin PDFs, storage hashes and sizes, and all 11
  extracted pages. Confirmed duplicate reuse and preserved document/evidence IDs.
- Verified reviewer item/evidence persistence, publication and public retrieval
  using disposable storage and PostgreSQL. The backend suite passed 319 tests
  with no failures, errors or skips.
- [Database verification and screenshots](database-evidence/Database_Summary.md)
