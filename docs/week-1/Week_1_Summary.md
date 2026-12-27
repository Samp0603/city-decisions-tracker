# City Decisions Tracker — Week 1 Summary

**Project:** Herzing Software Development Internship — Catalyst Learning Solutions Inc.

**Submission status:** Week 1 deliverables completed and supporting evidence reviewed.

## Week 1 deliverables

As specified in the post-kickoff project brief:

| Deliverable | Responsibility | Result |
| --- | --- | --- |
| Agree on data fields and decision-status rules | Sam, Edward and Michael | Agreed API contract, data model and status rules |
| Connect a source PDF upload through to storage | Sam and Edward | Frontend upload, backend storage and PDF extraction implemented |
| Seed the Dublin fixtures | Michael | Dublin fixture records loaded and verified |

## Individual contributions

### Sam — Frontend
- Implemented the upload, review, search, item-detail and login screens and frontend API integration.
- Updated frontend documentation and coordinated local upload testing.
- [Frontend work (commit 5f0f1b6)](https://github.com/Samp0603/city-decisions-tracker/commit/5f0f1b6ae489d54a8bf12132d126a02079e1154b)
- Verified the agenda (7 pages) and minutes (4 pages) through the frontend upload workflow.
- [Frontend contribution summary and screenshots](frontend-evidence/Frontend_Summary.md)

### Edward — Backend
- Collaborated with the team to agree on the data fields, API contract and decision-status rules.
- Implemented secure PDF upload, physical storage, SHA-256 hashing, duplicate detection, content conflict validation, PDF text extraction and database persistence.
- Verified both official Dublin PDFs against their original SHA-256 hashes and byte sizes, with one stored copy per document.
- Confirmed extraction and PostgreSQL persistence of all 11 pages with non-empty text.
- Completed subsequent regression verification with 317 distinct backend tests passing across two runs, with no failures or errors.
- Collaborated with Sam and Michael to reconcile and verify the integrated PDF processing workflow.
- [Backend integration (commit bce67c5)](https://github.com/Samp0603/city-decisions-tracker/commit/bce67c594796447d4240e3be10b7d79b2751722c)
- [Backend contribution summary](backend-evidence/Backend_Summary.md)
- [Backend supporting evidence](backend-evidence/): automated testing, physical storage, text extraction and database persistence verification.

### Michael — Database
- Implemented the PostgreSQL schema and Flyway migrations for meeting-specific documents, shared PDF content, canonical pages and evidence relationships.
- Verified both official Dublin PDFs through the upload workflow. The minutes and agenda were stored with matching hashes and sizes, and 4 and 7 extracted pages were persisted.
- Verified duplicate reuse and preservation of existing IDs and relationships. Flyway V1–V4 validated successfully.
- [Database integration (commit 52701d7)](https://github.com/Samp0603/city-decisions-tracker/commit/52701d762955d0b4b3f19018b40a8e14025bf2fb)
- [Database contribution summary and SQL evidence](database-evidence/Database_Summary.md)

Week 2 focuses on review, published search, JSON export, end-to-end workflow testing and staging deployment.

## Evidence submission

All three team members have submitted their contribution summaries and supporting evidence.

This repository is public. Remove passwords, tokens, connection strings, private personal data and other sensitive information from all screenshots and documents before uploading.

The application code remains on the respective development and integration branches; this folder is the shared Week 1 evidence collection.
