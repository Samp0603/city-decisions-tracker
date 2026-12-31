# Week 2 integration checks

Checked on December 31, 2026 using main `f2d6a66`, Michael's database refinement `663b133`, Edward's backend refinement `f8ef30e` and the integration corrections in this merge.

## Completed

- Backend: **319 tests passed in one complete Maven run**, zero failures, errors or skipped tests. All four official Dublin fixture tests included. [Results](backend-evidence/Regression_Results.txt).
- Frontend: **15 automated tests passed**, including bounded CSRF recovery and HTTP error handling. [Results](frontend-evidence/Automated_Tests.txt).
- Live API: **82 checks passed** against an isolated PostgreSQL database, covering login/logout, CSRF, upload/retrieval, extraction, duplicate reuse, evidence validation, publication, public search and JSON export. [Checks](backend-evidence/API_Checks.json).
- Database: both official PDFs match their source manifest, physical bytes, SHA-256 hashes and all **11 nonempty pages**. The updated seed ran twice without changing existing records; its split-identity guard also rejected conflicting identities. [Verification](database-evidence/Verification.md).
- Browser: reviewer login, draft save, sign-in in a second tab followed by saving in the original tab, agenda re-upload with duplicate reuse, public search and official-source details checked in Edge. No upload or resource HTTP 500 appeared in this check. [Browser results and screenshots](frontend-evidence/Browser_Checks.md).
- Preserved all four Flyway migrations, canonical fixtures, existing application records and Week 1 evidence. No schema reset or destructive PDF cleanup performed.

## Corrections

The backend identifies rejected CSRF tokens with HTTP 403 and code `CSRF_INVALID`. The frontend refreshes the token and retries once; it never retries ordinary permission failures, HTTP 500s or network failures. Session expiry displays a sign-in message. Header alignment, title/source/status table widths and status wrapping were corrected. A real SVG favicon is served; missing resources remain HTTP 404.

## Remaining handoff

- Edward's earlier integration database contained a wrong PDF association and unclassified files. That separate database and storage folder are unavailable on this laptop. The verified local fixture sets are correct; this does **not** establish that his historical records were repaired. Run the read-only [provenance audit](../../scripts/Verify-Dublin-Provenance.ps1) against that installation, then review any flagged associations with their owner before changing data.
- Record the final team demonstration and add its file or link in [demo](demo/README.md). The Firebase link remains a static frontend preview, not the integrated staging app.
- Edward and Michael should confirm the merged version against their own installation and retain any owner-specific data reconciliation evidence.
