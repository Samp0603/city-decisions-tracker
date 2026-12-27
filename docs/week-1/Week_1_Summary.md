# City Decisions Tracker — Week 1 Summary

**Project:** Herzing Software Development Internship — Catalyst Learning Solutions Inc.

**Submission status:** Team-reported deliverables completed; supporting evidence pending upload and team review.

## Week 1 deliverables

As specified in the post-kickoff project brief:

| Deliverable | Responsibility | Reported result |
| --- | --- | --- |
| Agree on data fields and decision-status rules | Sam, Edward and Michael | Agreed API contract, data model and status rules |
| Connect a source PDF upload through to storage | Sam and Edward | Frontend upload, backend storage and PDF extraction implemented |
| Seed the Dublin fixtures | Michael | Dublin fixture records loaded and verified |

## Individual contributions

### Sam — Frontend
- Implemented the upload, review, search, item-detail and login screens and frontend API integration.
- Updated frontend documentation and coordinated local upload testing.
- [Frontend work (commit 5f0f1b6)](https://github.com/Samp0603/city-decisions-tracker/commit/5f0f1b6ae489d54a8bf12132d126a02079e1154b)
- [Frontend evidence](frontend-evidence/): upload screenshots and testing notes to be added by Sam.

### Edward — Backend
- Reported completion of PDF upload, storage, text extraction, backend integration, regression testing and handover documentation.
- [Backend integration (commit bce67c5)](https://github.com/Samp0603/city-decisions-tracker/commit/bce67c594796447d4240e3be10b7d79b2751722c)
- [Backend evidence](backend-evidence/): storage, extraction and test evidence to be added by Edward.

### Michael — Database
- Reported reconciliation of Flyway migrations V1–V4, verification of two official Dublin PDFs and persistence of all 11 pages in PostgreSQL.
- Reported successful duplicate detection, preservation of records and relationships, and 317 passing automated tests with no failures, errors or skipped tests.
- [Database integration (commit 52701d7)](https://github.com/Samp0603/city-decisions-tracker/commit/52701d762955d0b4b3f19018b40a8e14025bf2fb)
- [Database evidence](database-evidence/): SQL verification screenshots and relevant testing notes to be added by Michael.

## Known issue and next steps

The team reported that undefined API routes return HTTP 500 instead of HTTP 404. Track this as a non-blocking issue for follow-up.

Week 2 focuses on review, published search, JSON export, end-to-end workflow testing and staging deployment.

## Evidence submission

Each team member should upload their own screenshots and relevant test evidence to the designated folder and confirm their contribution summary. Include short descriptions where needed.

This repository is public. Remove passwords, tokens, connection strings, private personal data and other sensitive information from all screenshots and documents before uploading.

The application code remains on the respective development and integration branches; this folder is the shared Week 1 evidence collection. Test results listed here are based on team updates and should be supported by uploaded evidence.
