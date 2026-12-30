# City Decisions Tracker

City Decisions Tracker turns official council PDFs into searchable decision records, with supporting excerpts and links to the original sources. The demo uses three Dublin council items from two meetings. It is not an official municipal website; always check the linked official records.

## For the public and city councillors

No login is needed to read published records.

1. Open **Home → Public Search**.
2. Search by keyword, city, topic, decision status or meeting date.
3. Select an item to read its status, summary, evidence and page references. Open **Official Sources** to check the original documents; **Resident Guidance** is shown separately when available.
4. Select **Export JSON** to download the results for your current filters.

Statuses are **Scheduled**, **Recommended**, **Discussed**, **Approved** and **Not Verified**. Published does not mean approved: an agenda alone does not prove approval. Drafts remain private. Councillors who need to edit records must have reviewer access.

## For reviewers

1. Select **Reviewer Login** and use the credentials provided privately by the team.
2. Open **Upload**. Choose a PDF up to **25 MiB** and enter the city, meeting date, document type and official document URL. Provide a stable meeting source ID or meeting source URL; the meeting URL is separate from the document URL.
3. Inspect the extracted pages, then open **Review**. Create a **Not Verified** draft with its meeting, official item number, title and topic. Add supporting evidence: source document, page/section, excerpt and source type. Add an optional summary and resident guidance link.
4. Save the record, choose the evidence-supported status and publish it. Approval requires qualifying official evidence. Changes to published records return them to draft for review. Log out when finished.

Re-uploading the same PDF and association reuses the existing record. Conflicting replacement content is rejected instead of overwriting the original evidence.

## Run locally

Requirements: **Java 21**, **PostgreSQL 17**, Git and a browser. Maven Wrapper is included. Create an empty `city_decisions_tracker` database owned by your PostgreSQL user, then clone this repository and open its folder.

In PowerShell, replace the example credentials with your local values:

```powershell
$env:CITY_TRACKER_DB_URL = "jdbc:postgresql://localhost:5432/city_decisions_tracker"
$env:CITY_TRACKER_DB_USERNAME = "YOUR_POSTGRES_USER"
$env:CITY_TRACKER_DB_PASSWORD = "YOUR_DATABASE_PASSWORD"
$env:CITY_TRACKER_REVIEWER_USERNAME = "reviewer"
$env:CITY_TRACKER_REVIEWER_PASSWORD = "YOUR_REVIEWER_PASSWORD"
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.web.resources.static-locations=file:../frontend/ --server.address=127.0.0.1"
```

On macOS/Linux, set the same variables with `export` and use `./mvnw` instead of `.\mvnw.cmd`. Open [localhost:8080](http://localhost:8080/index.html). Spring Boot serves both the frontend and API; Live Server alone does not run the full application.

Flyway applies migrations automatically at startup. Use an approved database and back up existing data before upgrading. PDFs are stored outside PostgreSQL in `backend/storage` by default; optionally set `CITY_TRACKER_STORAGE_DIR` to another writable folder. Keep credentials out of Git.

## Fixtures, tests and demo

- [Dublin fixtures](dublin-fixtures/README.md): official PDFs, upload metadata and evidence. Upload the PDFs through the app; repository copies alone do not populate application storage. The reviewed [seed script](backend/src/main/resources/db/seed/dublin_fixture_seed.sql) is available for coordinated fixture setup.
- **Frontend tests:** from the repository root, run `node --test frontend/tests/integration.test.cjs` (Node.js 21+). These use mocked APIs.
- **Backend tests:** from `backend`, run `.\mvnw.cmd test` with a separate disposable test database configured. Set `CITY_TRACKER_FIXTURE_DIR` to the absolute `dublin-fixtures/source-pdfs` folder to include the official PDF tests.
- [Week 1 evidence](docs/week-1/Week_1_Summary.md) · [API contract](API_Contract.md) · [Database decisions](docs/DATABASE_DESIGN_DECISIONS.md).

The [Firebase frontend preview](https://city-decision-tracker.web.app/) is static only; the backend and PostgreSQL are not connected to it. To redeploy that preview, use an authorized Firebase account and run `firebase deploy --only hosting` from the repository root. Demonstrate the integrated app locally until a shared backend is deployed. **Final demo recording: pending.**

Team: **Sam — frontend; Edward — backend; Michael — database.**

## Backend verification

Backend refinement and regression verification were completed on December 30, 2026.

- All 317 distinct backend tests passed across two complementary regression runs.
- All four official Dublin fixture integration tests passed.
- All four Flyway migrations were successfully validated.
- No assertion failures, unresolved automated test errors or skipped tests remain.
- Database-dependent testing used an authorized disposable test database.

See the [API contract](API_Contract.md) and [implementation plan](docs/IMPLEMENTATION_PLAN.md) for detailed backend refinements, verification results and outstanding matters.
