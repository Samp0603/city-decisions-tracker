# Week 1 — Backend Evidence

**Developer:** Edward Ssevume

## Backend Contribution

I collaborated with the frontend and database developers to agree on the application data fields, API contract and decision-status rules.

I implemented and verified the backend PDF processing workflow using Java, Spring Boot, PostgreSQL and Apache PDFBox.

The backend implementation supports:

- Reviewer authentication and secure API access.
- Official PDF document uploads.
- SHA-256 file hashing and duplicate content detection.
- Physical PDF file storage.
- Document identity and content conflict validation.
- PDF text extraction by page.
- Persistence of extracted pages in PostgreSQL.
- Retrieval of extracted document pages through REST APIs.
- Windows-compatible PDF storage.

## Dublin Fixture Verification

Both official Dublin City Council PDFs were successfully processed during local reconciliation and integrated workflow verification.

| Official document | Extracted pages | Result |
| --- | ---: | --- |
| December 1, 2026 — Council Agenda | 7 | Successful |
| November 17, 2026 — Council Minutes | 4 | Successful |
| Total | 11 | Successful |

Duplicate PDF uploads were successfully identified without creating unnecessary physical PDF copies.

Document content conflicts were rejected with HTTP 409 responses.

## Backend Testing

The backend verification covered document upload, physical storage, duplicate detection, PDF extraction, database persistence and frontend API interoperability.

Subsequent full application regression verification confirmed that all 317 distinct backend automated tests passed across two test runs, with no failures or errors.

All six frontend automated integration tests also passed.

## Collaboration

I worked with Sam to verify the integrated frontend upload workflow and with Michael to reconcile the outstanding database, PDF storage and extraction deliverables.

Michael subsequently independently confirmed the successful processing and persistence of both official Dublin PDFs and all 11 extracted pages.

## Implementation References

- [Windows-compatible PDF storage implementation](https://github.com/Samp0603/city-decisions-tracker/commit/c2eed67)
- [Backend integration and verification](https://github.com/Samp0603/city-decisions-tracker/commit/bce67c5)
- [Final system integration branch](https://github.com/Samp0603/city-decisions-tracker/tree/integration/final-system-testing)

## Supporting Evidence

The following evidence files document the successful backend implementation and subsequent verification of the Week 1 deliverables.

| Evidence | Description |
| --- | --- |
| [Backend Regression Results](Backend_Regression_Results.txt) | 313 tests passed, four Dublin fixture tests skipped, zero failures or errors. |
| [Dublin Fixture Test Results](Dublin_Fixture_Test_Results.txt) | All four previously skipped Dublin fixture tests passed successfully. |
| [PDF Storage Verification](PDF_Storage_Verification.txt) | Both official Dublin PDFs verified against their source SHA-256 hashes and byte sizes, with one stored copy per document. |
| [PDF Extraction Verification](PDF_Extraction_Verification.txt) | All 11 extracted pages successfully persisted in PostgreSQL with non-empty text. |
| [Frontend Upload Screenshots](../frontend-evidence/Frontend_Summary.md) | Supporting visual evidence of the integrated PDF upload and extraction workflow, provided by Sam. |

## Verification Summary

- Official Dublin PDFs verified: 2 of 2.
- Extracted pages persisted: 11 of 11.
- Non-empty extracted pages: 11 of 11.
- Distinct backend automated tests passed: 317 of 317 across two test runs.
- Backend test failures: 0.
- Backend test errors: 0.
- Redundant physical PDF copies in the reconciliation environment: 0.

The automated test results were recorded on December 25, 2026. Physical storage and database persistence were verified on December 27, 2026.

These subsequent verification activities support the completion of the original Week 1 backend deliverables.

Text-based technical evidence is provided in place of individual backend screenshots, supplemented by the shared frontend screenshots.
