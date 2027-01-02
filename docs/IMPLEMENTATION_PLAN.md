# City Decisions Tracker — Implementation and Handover Plan

- **Last updated:** January 1, 2027
- **Shared application baseline:** `09fc2c7` (main)
- **Status:** Core implementation and local integration verification completed; documentation, evidence, demonstration and final team acceptance in progress.
- **Team:** Sam — Frontend | Edward Ssevume — Backend | Michael — Database

This consolidated plan records the approved Database V2 architecture, integrated application implementation, verification milestones, remaining work and authorization boundaries. It supersedes earlier development-stage status statements, not the approved technical decisions or documented database history. The [previous implementation plan at 09fc2c7](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/docs/IMPLEMENTATION_PLAN.md) retains the full historical specification and evidence. This document does not authorize new application changes, deployment, database writes, migration repair or cleanup.

## 1. Objective, Scope and Ownership

Complete and refine the existing application without unnecessary features or architecture changes. Preserve the merged application, database integrity, established API behavior, all contributors' work and Week 1 verification evidence.

| Owner | Responsibility |
| --- | --- |
| Sam — Frontend | Public/reviewer screens, forms, navigation, accessibility, API connections, browser integration, frontend evidence, concise README, demo recording, approved merges and final branch cleanup |
| Edward — Backend | PDF upload, storage, hashing and extraction; REST APIs, reviewer security, item/evidence/publication, public search/export, backend testing, API contract and backend evidence |
| Michael — Database | Approved database design, migration SQL and mappings, schema/constraints, seed scripts, document/page integrity, database connectivity, database documentation and evidence |
| Everyone | Coordinated integration testing, issue resolution, shared implementation plan, Week 2 contribution summary, final acceptance and handover |

Database architecture and migration decisions remain under Michael's direction and approval. Backend/API changes are coordinated with Edward; frontend integration is coordinated with Sam. Consult `AGENTS.md`, [approved database design decisions](DATABASE_DESIGN_DECISIONS.md), the [API contract](../API_Contract.md) and relevant implementation/tests before significant changes. Implementation assistance is subject to the applicable owner’s explicit authorization; no approval is transferred between environments or tasks.

## 2. Approved Architecture and Implementation Requirements

Michael approved the Database V2 architecture on December 16, 2026. These decisions continue to govern the final application:

- Meeting identity uses `(city, stable_source_id)` when a stable source ID exists, otherwise `(city, normalized meetingSourceUrl)`. Meeting date is descriptive. Require city and at least one approved identity value; do not introduce a mandatory source system or jurisdiction.
- Preserve original meeting source and document official URLs as separate values. Use approved conservative URL normalization for matching keys. Conflicting stable-ID and source-URL matches must not create or alter an association.
- A document association is identified by meeting, normalized official URL and document type. Keep its existing document ID, original URL and evidence references, even when it shares a PDF with other associations.
- Share SHA-256-identified PDF bytes, storage/extraction state and extracted pages using `pdf_contents` and `pdf_content_pages`. Unique SHA-256 identifies content; unique positive page number per content identifies a canonical page. Internal content IDs and storage keys are not public identifiers.
- Same association and bytes reuse the existing document ID (HTTP 200); a new association receives a new ID (HTTP 201), reusing shared content if identical. Different bytes at an existing association return HTTP 409 without overwriting bytes, reassociating evidence or changing the original document relationship.
- Evidence continues to reference documents, not shared content IDs. Cross-meeting evidence remains permitted, subject to human verification of its source and relevance.
- Page retrieval remains document-oriented: return the requested document ID and ordered objects with pageNumber and text; the response has no public page-row ID.
- Separate physical storage verification from extraction state. Only verified bytes can be marked available. Preserve public extraction states pending, extracted and manual_required; do not expose partial page sets as extracted or downgrade completed/manual-required states through an unsafe retry.
- Content keys are immutable. Verify existing physical files by SHA-256, not size alone. Use put-if-absent storage and concurrency-safe association/content resolution. If a database transaction fails after storage, preserve the file for controlled orphan reconciliation rather than immediately deleting bytes that another transaction may reference.
- Preserve the established request/response shapes, validation rules, reviewer authentication, CSRF protection and evidence/publication rules. Defer PDF revision/version approval workflow and additional features.

Detailed schema, URL normalization, lifecycle and compatibility requirements remain in the [database design decisions](DATABASE_DESIGN_DECISIONS.md), [API contract](../API_Contract.md) and archived implementation specification. Design requirements for extraction claim/lease recovery, extractor versioning, atomicity and concurrency are not claims that every edge case was independently exercised.

## 3. Implementation Milestones (Phases 0–7)

| Phase | Milestone | Consolidated status |
| --- | --- | --- |
| 0 | Approved architecture and cross-layer coordination | Approved; integrated API supports separate meeting identity and document URL inputs |
| 1 | Pre-migration inventory, backups and safety | Performed for the documented historical environments; repeat for any new target |
| 2 | Database V2 shared content schema and migration design | Implemented; V1–V4 present and validated in approved environments |
| 3 | Entities, repositories and document-based evidence relationships | Implemented within the integrated application; public page response retains document ID |
| 4 | Upload and persistence orchestration | Implemented and verified for core upload, content reuse, association preservation and conflicting uploads |
| 5 | Extraction and page retrieval | Implemented and verified for core processing, canonical pages and manual evidence fallback |
| 6 | Dublin fixture and seed integration | Implemented; official fixture processing and seed refinement verified in approved environments |
| 7 | Testing and verification | Core regression and integration verification completed; specific limitations remain in Sections 6–8 |

### Data-moving implementation safeguards

For any future schema or migration work, re-inspect authorized read-only snapshots, migrations, JPA models, DTOs, seed files, tests and physical storage. Capture row counts, identifiers, hash/size inventory, duplicate identity/association candidates, nulls, orphan references, page numbering and conflicting same-hash text. Preserve meeting, document, item and evidence IDs and their relationships.

Use forward-only Flyway migrations. Backfill shared content and pages before enforcing mandatory content links/constraints; resolve conflicts rather than guessing. Do not remove legacy fields or change exposed identifiers before compatibility review. Re-extract from verified bytes or explicitly reconcile disagreeing page sets. Retain associations with missing or unverifiable physical files without falsely declaring availability.

Constrain content SHA-256 and association/meeting identity keys as approved. Use transactional page/state persistence, appropriate content-level claim/recovery and fresh-transaction re-read after a unique-key race; compare hashes and return the established conflict response where warranted. Verify actual concurrency and rollback behavior proportionately if these pathways are changed.

### Official Dublin fixtures

The verified fixture set contains two meetings, two document associations, two distinct PDFs (seven agenda pages and four minutes pages), three demonstration items and four evidence records in the seed specification. These are intended fixture counts, not claims about every local database. Preserve source identity, original URLs, evidence/page links and existing IDs when rows already exist. Keep seed SQL separate from schema migrations.

Verify/import actual PDFs into configured storage before declaring them available; a checked-in source directory or manifest entry alone is not proof of deployment. Preserve the original source values, verify byte sizes/SHA-256 and all 11 extracted pages or independently verified seeded page text before declaring extraction complete. Michael's refined seed rejects conflicting meeting identities to protect existing relationships.

## 4. Historical Database Reconciliation and Migration Evidence

### 4.1 Michael's December 26 reconciliation — original database only

Michael's development and reconciliation environments are not Edward's historical integration database. The archived plan records development branch and backup history, conditional V3 rehearsal, read-only preflight, V4 preparation, isolated recovery rehearsal and the explicitly approved original-only reconciliation.

- The December 25 custom-format backup recorded V1 checksum `-700134485`, V2 checksum `703471429` and no V3. Later live read-only inspection recorded V2 checksum `-149604336` and V3 checksum `246413449`. The V2 history discrepancy was established; the responsible operation/operator and exact historical V2 SQL were not recovered.
- Current V2 already introduced the meeting identity check. The corrected V3 accommodates clean and earlier V2 schemas; V4 installs the corrected URL normalizer and refuses changes to previously stored keys rather than silently rewriting project data.
- In isolation, the proposed V3 checksum repair and V4 were rehearsed against a clone matching the observed live records, history, catalog/function and sequence state. A negative mismatched-key test failed and rolled back as intended. A pre-repair clone archive was successfully restored separately.
- After explicit original-only approval, the fresh custom-format `city_decisions_tracker_final_backup.dump` was restored and checked. SHA-256: `a734ccac7c7c51346c2f80f930263d89de04a6686a16f474b539e09f8b488fbb`. PostgreSQL 17.12 restoration preserved records, catalog and sequence state; 32 constraints matched after accounting for equivalent cast rendering.
- Flyway repair changed only V3 from `246413449` to `-1749419245`, with zero removed/deleted history entries. This was a history-metadata change, not execution of the corrected V3 SQL. V4 then applied and all migrations validated.
- Post-migration and startup checks preserved 3 meetings, 3 documents, 4 items, 5 evidence records, 3 PDF content rows and 0 canonical pages, including IDs, relationships, columns, constraints, indexes and sequences. Corrected normalization checks passed; Java 21 application health returned HTTP 200 / UP.
- No recovery or Edward integration database was modified by this original-only reconciliation. Retain the verified backup and the full rehearsal/audit history; the V2 historical checksum discrepancy is not erased by later successful validation.

### 4.2 Edward's December 28 independent migration rehearsal

Integration source `bce67c5`; Michael's migration source `52701d7`; branch `verification/v3-v4-migrations`. A 35,678-byte custom-format backup was restored successfully (exit code 0) from `city_decisions_tracker_integration` into `city_decisions_tracker_migration_test`. Java 21.0.6, Spring Boot 4.2.0, PostgreSQL 17.12, port 8082.

| Migration | Final checksum | Verified result |
| --- | ---: | --- |
| V1 | -700134485 | Validated |
| V2 | -149604336 | Validated |
| V3 | -1749419245 | Applied normally |
| V4 | 590071189 | Applied normally |

These checksum values are also the final successful history in Michael's approved December 26 original-only reconciliation. Edward's rehearsal required no Flyway repair or manual history changes.

| Table | Before | After |
| --- | ---: | ---: |
| meetings | 2 | 2 |
| documents | 3 | 3 |
| pdf_contents | 3 | 3 |
| pdf_content_pages | 12 | 12 |
| items | 0 | 0 |
| evidence | 0 | 0 |

All four populated table fingerprints matched; zero orphan documents/pages and URL normalization mismatches were found. The meeting identity constraint was validated, including fallback unique-index coverage for null/blank stable IDs. V3/V4 applied in 33 ms; JPA/reviewer authentication initialized; startup completed in 5.349 seconds with health UP.

Limitations: the rehearsal did not demonstrate preservation of populated item/evidence tables or physical PDFs, exhaustively test normalization/uniqueness behavior or rerun the full regression suite. Edward's original integration database was not upgraded. Its provenance questions are separate from migration compatibility.

## 5. Consolidation and Refinement (Phase 19)

### 5.1 Consolidation progress

| Phase | Activity | Status as of January 1 |
| --- | --- | --- |
| 19.1 | Repository synchronization and branch assessment | COMPLETE |
| 19.2 | Implementation and migration comparison | COMPLETE |
| 19.3 | Isolated V3/V4 migration verification | COMPLETE |
| 19.4 | Shared application and branch consolidation | COMPLETE |
| 19.5 | Outstanding issue investigation and resolution assessment | COMPLETE — deferred corrective operations separately tracked |
| 19.6 | Consolidated application verification | COMPLETE for documented local checks |
| 19.7 | Coordinated team acceptance | PENDING final sign-off |
| 19.8 | Final documentation, evidence and handover | IN PROGRESS |

The team selected `cab6e6f`, consolidated main at `cb361f9`, and continued from Sam's frontend refinement `12df6d7`. The integrated candidate `1df87ba` includes Edward's `f8ef30e` and Michael's `663b133`. Sam confirmed both branches were merged; shared continuation baseline is `09fc2c7`. Week 1 contributions and evidence were preserved. Earlier selective incorporation of migration files did not establish branch ancestry by itself; the subsequent merged candidate preserves the recorded contributors' commits.

### 5.2 Backend, frontend and database refinements

- Edward completed B0–B6 (repository preparation, inspection, targeted corrections, API/PDF assessment and regression). The original B7 refinement documentation and branch publication were completed and merged; the final backend verification report and evidence are included in the reviewed merge.
- Three narrowly scoped backend refinements (December 30, `ebd9878`, later `f8ef30e`): null-authority filtering in AuthController, removal of a duplicate Meeting import in DocumentUploadService, removal of a redundant scheme-null check in HttpUrlValidator while preserving URL validation. No API structures, migration scripts, frontend or test sources were changed by these three corrections.
- Sam's frontend cleanup included keyboard navigation; subsequent merged corrections addressed layout, favicon, private-session messaging and stale-token recovery.
- Michael completed SQL/seed refinement, confirmed migration and relationship integrity, verified official fixture files and page extraction, and reported 317/317 tests before the merged candidate. His final database verification at baseline `09fc2c7` subsequently passed 319 tests. See [database refinement report](DATABASE_REFINEMENT_REPORT.md) and [Week 2 database verification](week-2/database-evidence/Database_Summary.md).

### 5.3 Issue investigation results

| Issue | Finding and disposition |
| --- | --- |
| Undefined API routes incorrectly returning 500 | Corrected through NoResourceFoundException/NoHandlerFoundException mapping to 404; verified December 28 and preserved in the final candidate (integration commit `7f0cdb1`, isolated correction `ef00e21`). Unexpected failures retain the generic 500 handler. |
| Intermittent browser 403 | December 28 security investigation passed 11/11 checks (integration commit `653c08f`). December 31 merged fix differentiates CSRF_INVALID from FORBIDDEN and refreshes/retries a modifying request once only on explicit CSRF_INVALID, preserving the original body. No replay of permission failures, 500s or uncertain network errors. The reproduced stale-token scenario is corrected; the original historical intermittent failure's cause is unconfirmed. |
| Historical document provenance | December 29 investigation and January 1 follow-up completed in read-only scope; incorrect association and differing PDF binary fingerprint remain separately documented (Section 7). |
| Provenance script on Windows PowerShell 5.1 | January 1 correction separates JSON parsing from array wrapping; zero/one/multiple record cases passed. Corrected audit returned individual findings rather than treating three records as one. Corrected script is included in the final reviewed merge. |

## 6. Consolidated Verification Results

### 6.1 Earlier regression and integrated team verification

December 30 independent backend refinement: targeted URL and upload-request tests passed 56/56. The comprehensive run initially reported 286 passes and 31 configuration errors caused by missing Flyway credentials. After correction, 311 passed with six authentication configuration errors; configuring reviewer credentials allowed the six authentication tests to pass. All 317 distinct tests passed across complementary runs, with no unresolved errors or skips; this was not a single full successful execution. Tests used the authorized disposable test database and separate PDF storage; Flyway upgraded that database to V4.

December 31 merged candidate: Sam reported one successful run of 319 backend tests, 15 frontend automated checks and 82 live API checks. See the [integration verification at commit 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md). These are team-reported results, not additional independently executed Edward test counts.

Earlier browser verification demonstrated upload, PDF extraction and reuse, draft/evidence creation, rejection of unsupported approval, supported status updates, publication, public search/detail, JSON download and draft exclusion after material edits. Preserve the recorded evidence; do not present synthetic test items as official council findings.

### 6.2 Independent final backend verification — January 1, 2027

Edward independently verified the merged baseline `09fc2c7` on branch `feature/backend-final-verification` using Java 21.0.6, Spring Boot 4.2.0, PostgreSQL 17.12, the authorized disposable `city_decisions_tracker_test` database and separate automated-test PDF storage with configured official Dublin fixtures.

| Activity | Result |
| --- | --- |
| Spring Boot startup on port 8083 | 5.9 seconds; HTTP 200, health UP |
| Flyway validation | 4/4 successful; schema V4; no migration required |
| Full Maven regression: mvnw.cmd clean test | 319 passed; 0 failures, 0 errors, 0 skipped |
| Maven build | BUILD SUCCESS; exit code 0; elapsed 22.485 seconds |
| Authentication integration | 8/8 passed |
| Document upload integration | 5/5 passed |
| Dublin fixture integration | 4/4 passed |
| PDF processing integration | 6/6 passed |
| JPA persistence integration | 3/3 passed |
| HTTP status/access-control checks | 7/7 passed |
| Manual stale-token recovery checks | 6/6 passed |

Integration test class counts are included in the 319 total, not extra tests. Targeted HTTP checks covered health, public items/export, anonymous protected paths and undefined route/static-resource responses. Login returned ROLE_REVIEWER; the stale token produced 403 CSRF_INVALID while preserving the authenticated session; a fresh token allowed logout (HTTP 200) and subsequent session verification returned unauthenticated. Edward independently verified HTTP recovery, while Sam reported the browser automatic retry checks.

The live anonymous check under `/api/reviewer/documents` verified protected-path rejection only; actual document retrieval endpoints are `/api/documents`, as defined in the API contract. The full automated test run validated all four official fixture integration tests, including seven agenda and four minutes pages. Testing environment variables were restored; original historical database records were not modified by the final regression.

Evidence: [Backend regression results](week-2/backend-evidence/Backend_Regression_Results.txt) (prepared locally for final submission), [API contract](../API_Contract.md), and Week 1/Week 2 supporting evidence. The documentation consolidation itself does not constitute an additional application test run.

### 6.3 Final database verification — Michael

Michael completed final database integration testing and documentation cleanup at baseline `09fc2c7`, submitted in `d86cb52`. PostgreSQL connectivity, Flyway V1–V4 checksums, schema constraints/indexes and referential integrity were verified. The two official PDFs matched the fixture hashes, sizes and all 11 nonempty canonical pages. Duplicate reuse, reviewer item/evidence persistence, publication and public retrieval were verified using disposable storage and PostgreSQL; all 319 backend tests passed without failures, errors or skips. No existing migrations, application code or original database records were modified.

His [database contribution summary](week-2/database-evidence/Database_Summary.md), [read-only verification SQL](week-2/database-evidence/Week_2_Database_Verification.sql) and eight pgAdmin screenshots are included in the Week 2 database evidence folder. The [Dublin fixture instructions](../dublin-fixtures/README.md) now document the implemented content-first seed, upload and verification workflow, replacing the outdated pending-integration instructions. Historical database and recovery records remain available through the linked reports and Git history. Source-provenance review and the unverified local placeholder remain separate from successful fixture verification; no destructive cleanup was performed.

## 7. Outstanding Data Provenance and Technical Limitations

The historical `city_decisions_tracker_integration` database and physical PDFs were examined December 29 and January 1. The audited registered PDFs existed and matched their recorded database hashes. This does not prove every association points to the correct official PDF.

| Historical document ID | Finding | Resolution |
| --- | --- | --- |
| 1 — Dec. 1 agenda | 7 pages, 103177 bytes, exact fixture fingerprint | Preserve; verified |
| 2 — Incorrect Dec. 1 minutes association | 1 page, 29200 bytes, actually unrelated Computer Basics Class Recap internship brief | Controlled cleanup requires explicit approval, backup and fresh dependency checks |
| 3 — Nov. 17 minutes | 4 pages, 188955 bytes; same extracted page fingerprints (5339 characters) as official fixture but different PDF SHA-256 | Preserve; cause of binary discrepancy unconfirmed; no unsupported replacement |

December 29 dependency checks found zero evidence references or other document associations sharing Document 2's or Document 3's respective content. Recheck before any action; IDs differ between environments. Equal extracted text does not establish binary, visual or metadata equivalence.

December 29 identified 15 additional small PDFs. January 1 distinguished three application PDFs under `backend/storage/pdfs` and 20 PDF files under `backend/storage/automated-tests` before the subsequent regression. Test directory location suggests artifacts but does not establish every file's origin or association; the count may change. Preserve them pending verification. Sam's official-fixture verification in his own environment did not have access to Edward's historical database/storage; Edward's separate audit now supplies those findings.

Detailed hashes, text fingerprints and recommendations are preserved in [API Contract, Section 19](../API_Contract.md#19-outstanding-matters-and-pdf-provenance) and historical Git documentation. No historical database records or physical PDFs were changed by the investigation or read-only audit-script correction.

Remaining limitations and follow-up criteria:

- Natural session expiration, all possible concurrent modification/duplicate submission and extraction recovery pathways, exhaustive rollback verification and large-export performance have not been independently demonstrated for every scenario.
- Human reviewers must verify official evidence and cross-meeting relevance; source-type eligibility is not factual proof of a decision.
- First-time user acceptance, final demonstration, deployment disposition and coordinated sign-off remain outstanding. Do not claim production readiness based on local testing.
- These are documented limitations and deferred considerations, not newly established defects or authorization to redesign the application.

## 8. Safety, Approval and Recovery Gates

The following rules apply to any future database or storage operation:

1. Identify the exact target environment and obtain explicit owner/team authorization. Michael’s December 26 approval applies only to the specified original database reconciliation. Edward's December 28 rehearsal and January 1 disposable regression do not authorize upgrading, repairing or cleaning his historical integration database.
2. Use authorized read-only inspection, fresh inventories and dependency checks before planning any changes. Do not infer storage integrity from metadata or transfer document IDs between databases.
3. Obtain and retain a fresh verified backup; for migration or repair rehearsal use a separate disposable clone, compare row/ID mappings, schema/catalog, constraints, indexes, normalizer, history, sequence state and physical-storage evidence. Verify backup readability and restoration (e.g., pg_restore --list and a separate restore).
4. Never change applied migration SQL or repair Flyway merely because another environment needed repair. Inspect all proposed repair effects and retain original checksum/SQL provenance; repair changes metadata and cannot undo schema changes or restore data.
5. Stop on validation failures. Restore a verified backup into a separate database, validate it, account for writes since backup and obtain approval before any cutover.
6. Separate seed SQL and database-writing tests from migrations; use a confirmed disposable database and independent test storage. Do not target shared/original databases through application startup, test defaults or seed scripts. Configure CITY_TRACKER_FIXTURE_DIR to avoid skipped Dublin tests and report exact results.
7. Before any historical Document 2 cleanup, validate current dependencies and exclusively associated content again, plan recovery, and obtain approval. No replacement of Document 3 is recommended. Do not delete suspected automated-test artifacts or unreferenced files based on directory, size or filename alone.

No additional Flyway migrations, original-data repairs, PDF replacements or schema modifications are authorized by this plan. Do not commit, push, merge or clean branches without the applicable authorization and review.

## 9. Final Documentation, Evidence and Handover Plan

The team agreed to finish the existing application, verify it locally, clean documentation, record individual contributions, prepare a demo and perform final GitHub verification.

| Activity | Owner | Status / completion criterion |
| --- | --- | --- |
| Final merged application and core local regression | Team | COMPLETE for baseline 09fc2c7; final evidence changes still to be integrated |
| Backend API contract cleanup | Edward | Consolidated reference and backend submission included in the final reviewed merge |
| Implementation plan cleanup | Everyone | Consolidated plan prepared for coordinated review |
| Database documentation and Dublin fixture documentation | Michael | Completed in Michael's final submission; retain approved design and verification history |
| README, frontend documentation and user instructions | Sam | Preserve the concise README; Sam finalizes user-facing instructions |
| Backend individual summary, test output and screenshots | Edward | Complete: individual report, regression results and seven screenshots included |
| Frontend individual contribution and screenshots | Sam | Add evidence of upload, reviewer workflow, publication, public search/filtering and layout |
| Database individual contribution and screenshots | Michael | Complete: database summary, verification SQL and eight pgAdmin screenshots included |
| Week 2 shared summary | Everyone | Each contributor adds their own contribution and links; preserve others' entries |
| Demonstration video and link | Sam | Local integrated demonstration recording pending; include the link in Week 2 demo folder |
| Final review, integration and branch cleanup | Sam with team | Verify approved changes and evidence are safely included in main before removing branches |
| Final acceptance and internship submission | Team | Obtain team/host sign-off; submit required evidence through NexGenKlick |

Week 2 evidence structure:

```text
docs/week-2/
  backend-evidence/     Edward
  database-evidence/    Michael
  frontend-evidence/    Sam
  demo/                 Sam
  Week_2_Summary.md     All contributors
```

Before final handoff, verify tracked and untracked deliverables, links, whitespace, absence of credentials/session tokens, reasonable evidence sizes, commit ancestry and preservation of Week 1 evidence. Git diff --check does not validate untracked files until staged; review them separately. Keep original detailed specifications and verification history accessible through Git rather than duplicating all historical reports in current user-facing documentation.

Demonstrate the agreed three actual Dublin council items from two meetings, evidence and source links, correct reviewed decision status (including unverified and approved outcomes), public search/filtering, details and JSON export. Verify real source records and guidance links before publication. The Firebase preview is static-only; the integrated backend is demonstrated locally unless an approved connected deployment is arranged. Confirm any remaining original staging requirement with the team/host.

## 10. Reference Documents

- [README](../README.md) — concise setup, project purpose, public/reviewer instructions and test guidance.
- [API Contract](../API_Contract.md) — final endpoint, DTO, validation, security and PDF provenance reference.
- [Database design decisions](DATABASE_DESIGN_DECISIONS.md) — approved architecture and normalization requirements.
- [Database refinement report](DATABASE_REFINEMENT_REPORT.md) — Michael's verification and SQL refinement.
- [Dublin fixture manifest](../dublin-fixtures/dublin-fixtures.json) — source metadata and verified fingerprints.
- [Read-only Dublin provenance script](../scripts/Verify-Dublin-Provenance.ps1).
- [Week 1 evidence](week-1/), [Week 2 summary](week-2/Week_2_Summary.md) and [Week 2 evidence folders](week-2/).
- [Historical implementation plan at 09fc2c7](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/docs/IMPLEMENTATION_PLAN.md) — original detailed Database V2 implementation specification, migration reconciliation, approvals, logs and phase-by-phase verification.
- [Historical API contract at 09fc2c7](https://github.com/Samp0603/city-decisions-tracker/blob/09fc2c7/API_Contract.md) — original technical/verification history.
- [Merged-candidate verification at 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md).

**Completion criterion:** locally verified application, approved technical documentation, individual evidence, demonstration, review and safe integration into shared main, with any deferred data operations explicitly recorded rather than falsely marked complete.
