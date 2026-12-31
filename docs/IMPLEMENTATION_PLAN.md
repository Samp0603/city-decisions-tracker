# Database V2 Implementation Specification

**Status:** Ordered implementation specification for Michael's direction. The architecture decisions listed as Approved in `DATABASE_DESIGN_DECISIONS.md` were approved on 2026-12-16. This plan does not authorize execution, a database migration, or a production rollout. Obtain separate authorization before implementation and before any database-writing operation.

## Implementation roles

- Codex performs repository implementation under Michael's direction after separate implementation authorization and completion of the Phase 0 coordination prerequisites.
- Michael directs database design and approves database decisions, migration SQL, data mappings and migration results.
- Edward coordinates and verifies backend API integration, including upload conflict behavior, duplicate response contract, extraction lifecycle and endpoint verification.
- Sam coordinates frontend integration, including document-ID/page behavior, duplicate feedback and cross-meeting evidence selection.

## Historical repository and database status — 2026-12-26

The following findings describe Michael's development and
database reconciliation environments during December 26, 2026.

They are retained for historical and audit purposes and do not
represent the current state of Edward's integration workspace.

Where preliminary findings differ from subsequent verification
results, the later dated reconciliation findings supersede them.

- The primary workspace is `feature/frontend-integration` at `ec90d1a`; it is one commit ahead of `origin/feature/frontend-integration` at `c2eed67`. The unrelated untracked `.vscode/` directory is preserved.
- The primary workspace has V1, V2 and a V3 reconciliation migration. The separate integration-test workspace is detached at `bce67c5` and contains no V3. Michael approved porting its reviewer item/evidence and public item API implementation, tests, and frontend/API-contract updates; those changes are now unstaged edits in the primary workspace. No Git merge command was run.
- The primary backend contains shared PDF content, upload/page retrieval, reviewer authentication, and the ported item/evidence/public workflows. V3 was confirmed un-applied by Michael, then made conditional for clean V1+V2 and earlier V2 schemas and updated to current V2's URL normalizer. It passed on a fresh disposable database through Flyway and on a disposable clone of the supplied backup through a single-transaction SQL run. The backup-clone schema-only dump matched the clean V1+V2+V3 schema except for equivalent check-expression serialization and dump-specific restriction tokens. Backup-clone counts were unchanged (3 meetings, 3 documents, 4 items, 5 evidence, 3 contents, 0 canonical pages); Flyway history was not rewritten by the direct SQL replay. No original or recovery database was contacted.
- The supplied `city_decisions_tracker_before_flyway_recovery.dump` is a valid readable PostgreSQL 17.12 custom-format backup from 2026-12-25 23:03. Its Flyway history contains successful V1 checksum `-700134485` and V2 checksum `703471429`, with no V3 row. It is a historical snapshot and does not establish the current live database's migration state.
- The backup snapshot has 3 meetings, 3 documents, 4 items, 5 evidence records, 3 shared content rows and 0 canonical page rows. Its document extraction states are `pending`; content storage states are `unverified`; content extraction states are `pending`. All document/content hash links match, association keys are unique, and all three meetings satisfy V3's identity check.
- The snapshot differs from current V2 in the meeting source URL types (`VARCHAR(2048)` instead of `TEXT`), absent meeting identity check, document hash/extraction nullability and default, and the fallback index predicate (NULL stable IDs only instead of NULL or blank IDs). Its normalizer function also lacks V2's numeric port range validation and exact numeric default-port normalization. Current V3 does not update that function.
- Current V3's unconditional identity-check creation is incompatible with a clean database that has already applied current V2, which creates the same check as `NOT VALID`. Its validation succeeded against rows in the supplied backup snapshot, but the live database has not been checked. Confirm V3 application status in original, recovery and test databases before editing or reusing that migration.
- The default runtime is Java 25.0.2; Java 21.0.10 is installed. The full Maven suite ran with Java 21 against fresh disposable PostgreSQL 17.12: 317 tests passed, 0 failures, 0 errors and 0 skipped. All four Dublin fixture tests passed; they verify fixture storage and extraction. Upload endpoint integration tests use generated PDFs. The temporary server is stopped.
- No repair, migration, seed or write targeted the original, recovery or integration-test database. The fresh test database and a separate backup clone were the only databases modified. No Git merge, commit or push was performed.

## Phase 0 — Approved decisions and integration prerequisites

The following architecture choices were approved by Michael on 2026-12-16 and must guide implementation:

- Meeting primary identity is `(city, stable_source_id)`. When a stable source ID is unavailable, use `(city, normalized meetingSourceUrl)`. Meeting date is descriptive metadata, not a unique identity field.
- Meeting input must provide `city` and either `stableSourceId` or the fallback `meetingSourceUrl`. Do not add a mandatory `sourceSystem`, jurisdiction or other identity field without approval. Existing V1 meeting IDs must be preserved and mapped during migration.
- Keep the original `meetingSourceUrl` separate from each document's original `officialUrl`. Use conservative normalization only for their respective identity/matching keys; retain original URL values.
- Document association uniqueness is `(meeting_id, normalized official_url, document_type)`, with original `official_url` preserved.
- A different PDF uploaded to an existing association returns HTTP 409 and leaves existing content and evidence unchanged. Never silently overwrite.
- Defer `document_versions` and revision approval workflow until after the immediate end-to-end workflow.
- Share physical PDFs, extraction state and canonical extracted pages by SHA-256 content. Keep meeting-specific document IDs and document-based evidence relationships. Cross-meeting evidence is permitted at database level, subject to reviewer verification.

Before implementation proceeds, coordinate the API contract/request changes with Edward and frontend integration with Sam. In particular, the current upload request lacks `meetingSourceUrl`; define conditional input/validation for the approved primary and fallback keys without adding unapproved mandatory fields. Edward verifies HTTP 409 and other duplicate response semantics. Edward and Sam align cross-meeting evidence review/selection and resolve the DocumentPage ID inconsistency. Edward and Michael confirm the Dublin source PDF import, physical storage verification and page extraction/seed workflow. These are integration and verification tasks, not open architecture approvals.

## Phase 1 — Pre-migration inspection and safety

1. Re-read `AGENTS.md`, `DATABASE_DESIGN_DECISIONS.md`, this plan, the API contract, all current migrations, JPA entities/repositories/services/DTOs, fixture SQL/manifest, and relevant tests.
2. Use an authorized read-only database snapshot to inspect current records before designing data-moving operations. Do not query a live/shared database without authorization. If no usable snapshot is available, record that fact and treat the data-dependent migration plan as incomplete.
3. Capture baseline counts for meetings, documents, pages, items and evidence. Preserve those results for before/after comparison.
4. Inventory duplicate and invalid SHA-256 values, nulls, duplicate association candidates, orphaned references, inconsistent extraction states, page-number gaps, and same-hash page-text disagreements.
5. Inventory the physical storage separately: for each known hash-derived path, determine whether the file exists, is readable, has the expected size and recalculates to the expected SHA-256. Do not mark files available based only on a database hash or fixture-manifest metadata.
6. Map every existing document ID, meeting ID, item ID and evidence ID to its intended retained row. Do not delete, overwrite, silently merge or regenerate identifiers.
7. Record files that are missing, corrupt or unverifiable. Do not infer byte identity from equal size or other metadata. Identical verified SHA-256 content can share one content record; unverified storage must not be represented as available.
8. Document migration preconditions, expected counts, conflict resolution, backup and recovery strategy. Michael reviews the findings before migration SQL is finalized.

No migration should be executed against a live or shared database without explicit authorization. Migration execution requires an approved disposable database for rehearsal.

## Phase 2 — V2 schema and migration design

Prepare a new forward-only Flyway migration; do not edit V1.

### Shared content tables

- Create `pdf_contents` with an internal ID, normalized SHA-256 (unique and format-checked), byte size, relative storage key, separate storage state, and shared extraction state/lifecycle metadata.
- Store one `pdf_content_pages` row per content hash and page number, with positive page-number check, text, and unique `(pdf_content_id, page_number)`.
- Add appropriate foreign keys and indexes. Do not expose the internal content ID as a public document identifier.
- Exact operational metadata (for example extraction version, timestamps, and lease fields) may be refined while implementing the approved storage/extraction lifecycle.
- Persist the original `meetingSourceUrl` as meeting metadata, separate from the original document `officialUrl`. Meeting identity uses city plus stable source ID, or city plus normalized meeting source URL as fallback; meeting date is descriptive only. Do not add a mandatory source-system field.

### Association and page backfill

- Add nullable `documents.pdf_content_id` first. Preserve existing `documents.id`, `meeting_id`, `official_url`, `document_type` and all `evidence.document_id` references.
- Backfill one content row per normalized SHA-256 and point every matching document association to it. A repeated hash may map multiple documents to one content record, but must not collapse those document rows.
- Reconcile extracted pages by content and page number. Compare page text and extraction state for all same-hash document associations; re-extract from verified bytes or explicitly resolve conflicts rather than selecting a row arbitrarily.
- Keep `documents.file_hash` and `documents.extraction_state` until their information has been migrated, mappings and page state verified, and the compatibility transition approved. Do not drop those columns in the initial expand step.
- The current API does not return page-row IDs. Do not preserve them with a mapping table absent evidence of a consumer; if one is identified, design and review the compatibility mapping before migration.

### Constraints and unverified files

- Add unique `pdf_contents.sha256`; do not add uniqueness to `documents.file_hash`.
- Add the approved document association uniqueness using `(meeting_id, normalized official_url, document_type)`, after inspecting and resolving duplicate association candidates. Preserve original `official_url` values.
- Add `documents.pdf_content_id` foreign key and final `NOT NULL` only after every document is mapped and the mapping is verified.
- Implement approved meeting identity without requiring new jurisdiction or source-system fields. Any additional mandatory identity field requires separate approval. Preserve existing meeting IDs while adding the approved key support and handling pre-existing duplicates explicitly.
- If physical bytes cannot be verified, retain their database associations and recorded hash without claiming storage is available. Record the content/storage state as missing or unverified according to the approved model; do not silently use equal size/metadata to declare files identical, and do not discard evidence.
- Add final constraints only after data cleanup and count checks. Prepare rollback/recovery steps and verify no evidence FK or API document ID changes.

## Phase 3 — Entity and repository changes

- **`PdfContent`:** map the shared hash, storage metadata/state and extraction lifecycle.
- **`PdfContentPage`:** map shared page text by content ID and page number.
- **`Document`:** retain its existing ID and meeting/source fields; add the content relationship. Transition away from direct hash/extraction ownership only after the database backfill and compatibility checks.
- **`DocumentPage`:** remove or replace document-owned text persistence for the canonical shared-page model. Retain a legacy mapping only if a verified consumer requires page-row IDs. The concrete response DTO does not expose those IDs, although the API contract data-model table currently lists one; coordinate its cleanup with Edward and Sam.
- **Repositories:** add hash/content and association-key resolution, a page query that resolves from a document ID to its content pages, and any concurrency-safe insert/re-read operations. The current repositories have no custom lookup methods.
- **Evidence:** keep the entity and database FK referencing `Document`; do not add a `PdfContent` FK or same-meeting constraint. Preserve evidence's official URL lookup through its associated document.
- Add or update persistence/orchestration services to connect file storage, shared content, association persistence and extraction. The inspected code has no document upload controller/orchestration service yet; the API contract endpoints are not implemented in Java.

## Phase 4 — Upload and persistence orchestration

Implement this flow using the approved meeting identity rules and coordinated API contract:

1. Validate the PDF and upload metadata.
2. Calculate SHA-256 and byte size from the uploaded bytes.
3. Resolve the meeting using the approved identity strategy, preserving an existing meeting ID.
4. Build the document association key from meeting ID, approved normalized official URL and document type; retain the original official URL for display/provenance.
5. Look up the existing association by `(meeting_id, normalized official_url, document_type)`. If it has the same hash, reuse that association and its document ID. If it has a different hash, return HTTP 409 before changing its content link, official metadata or evidence. This conflict behavior is approved; Edward verifies the endpoint integration.
6. For a new association, determine whether content for the hash already exists. A new association with existing content gets a new document ID and points to that shared content.
7. Store the physical PDF once using its SHA-256-derived key and atomic put-if-absent behavior. Never overwrite the file at an existing content key.
8. When the target file already exists, recalculate its SHA-256 and verify it against the key/hash; file-size equality alone is insufficient. Refuse to reuse a missing, corrupt or mismatched file and report/record storage failure separately from extraction state.
9. In a database transaction, insert or resolve `pdf_contents` under the unique SHA-256 constraint, then insert the new `documents` association under the approved association uniqueness constraint.
10. On a uniqueness race, roll back the failed transaction, re-read the winning row in a fresh transaction, compare hashes, and reuse the association/content or return HTTP 409. Never blindly retry or change an existing association's `pdf_content_id`.
11. Extract and persist pages once per content record under the content-level extraction claim described in Phase 5.
12. Return the established document-oriented response with the association's `documentId` and `meetingId`, public extraction state, and approved `duplicate` semantics. Do not expose `pdf_content_id` or storage keys.

Filesystem writes and PostgreSQL transactions are not atomic together. If physical storage succeeds and the database transaction fails, leave the immutable file in place; do not delete it immediately. Record/reconcile it later as an orphan after a retention interval and after checking that no concurrent or subsequent transaction references it. If a uniqueness race creates a new unreferenced file, use the same recovery path.

## Phase 5 — Extraction and retrieval

- Claim extraction per `pdf_contents` row using an approved lease/claim mechanism so only one worker processes a content item at a time. Expired claims must be recoverable.
- Persist the complete page set and resulting state transactionally; do not expose a partial page set as extracted.
- Keep storage state separate from extraction state. Missing/corrupt storage must not be written as `manual_required`.
- Preserve the public states and meanings (`pending`, `extracted`, `manual_required`). A duplicate upload or retry must not downgrade an existing `manual_required` result to `pending`; state changes require an explicit valid transition and concurrency check.
- Record/use an extractor version so changes in PDFBox or extraction rules can be reasoned about. Internal metadata and retry transitions may be refined, but public API values remain compatible.
- Resolve `GET /api/documents/{documentId}/pages` by loading that document association, joining its `pdf_content_id` to `pdf_content_pages`, and ordering by page number.
- Return the requested document ID—not a content ID—in `DocumentPagesResponse`; return only page number and text in each page object. Keep the document list/detail and upload DTO shapes intact.
- Verify that two document associations sharing content return identical canonical page content while each response still identifies its requested association.

## Phase 6 — Dublin fixtures and seed integration

- Preserve the two existing meeting records, two document associations, three items and four evidence records, including all existing IDs if records are already present. Resolve meetings using `(city, stable_source_id)` or, if no stable ID exists, `(city, normalized meetingSourceUrl)`; do not use meeting date as identity.
- Preserve separate meeting source URLs (`dublin.ca.gov` event URLs in the manifest) and document official URLs (Legistar URLs). Do not substitute one for the other. Fixture/API inputs must carry the meeting identity key (stable ID or meeting source URL) separately from the document URL.
- Resolve/insert the two content records before their document associations using the manifest SHA-256 hashes and byte sizes. Their hashes differ, so these fixtures represent two content records.
- Verify/import the actual PDFs from `dublin-fixtures/source-pdfs/` into configured content storage before marking their storage state available. The checked-in source directory is not proof that application storage is populated.
- Decide whether fixture integration runs normal extraction or seeds verified page text. If using extraction, verify four minutes pages and seven agenda pages before marking extracted. If seeding page text, verify it against the actual PDFs and store it once per content. Do not mark extraction complete while pages are absent or unverified.
- Continue linking each evidence row to its document association. Preserve evidence excerpts, page references and item statuses; do not retarget evidence to content IDs.
- Update seed idempotency and verification queries to use approved meeting and document association keys and to check content mappings, storage integrity, page counts/state and the expected fixture counts.
- Keep this seed work separate from Flyway schema migrations; seed SQL is not a migration.

## Phase 7 — Testing and verification

Add/extend tests to cover:

- New PDF content and new association creation.
- Same-association/same-content upload reusing the existing document ID.
- Different associations sharing identical content and canonical pages.
- Same-association/changed-content HTTP 409 with existing content, document association and evidence unchanged.
- Concurrent same-hash uploads and concurrent association conflicts, including database uniqueness conflict recovery.
- SHA-256 verification of existing physical files, including same-size corruption.
- Missing and corrupt storage states remaining separate from manual extraction requirements.
- Extraction leases/claims, retries and no unsafe `manual_required` → `pending` downgrade.
- Shared page persistence and retrieval by each document ID with unchanged JSON response shape.
- Evidence FKs remaining attached to documents and cross-meeting evidence remaining possible at the database level.
- Existing document IDs, meeting associations and response compatibility.
- Dublin seed/import/extraction integration, hashes, byte sizes, page counts and evidence references.

Run targeted tests and the full backend suite only in an approved configuration. Do not run database-writing tests, seed SQL or Flyway against a shared or production database without explicit authorization and a confirmed disposable database. Report exact totals, failures, errors, skips and environment limitations; distinguish tests actually run from those not run. No tests were run as part of this documentation task.

## Dependencies, risks and decision gates

- The meeting identity decision is approved. The current API upload request lacks `meetingSourceUrl`, and the API contract must be coordinated with Edward and Sam to represent the approved primary/fallback inputs without adding mandatory fields beyond city plus one approved identity value.
- Data-dependent migration design remains blocked on an authorized read-only database/storage snapshot and duplicate/conflict inventory. Do not finalize destructive or constraining migration steps from V1 schema alone.
- Official URL normalization behavior is approved; the exact database representation of its matching key must implement the approved conservative rules without changing the original URL.
- Existing duplicate hashes are valid across associations. Collapsing document rows would lose meeting/source identity and can invalidate evidence.
- Existing hashes, page text and extraction states may be inconsistent; inventory and reconcile before backfill.
- Database hashes do not prove physical files exist or match. Missing/unverified files require an explicit storage state and recovery plan.
- Page ownership changes can break document-based retrieval and cascade behavior. Public page IDs are not present in the concrete DTO, but the API contract table lists an ID; resolve the contract discrepancy before deciding on any compatibility mapping.
- Filesystem and PostgreSQL writes are separate resources; immutable orphan reconciliation is required.
- The Dublin seed currently writes hashes/states directly on `documents`, omits meeting source URLs, and inserts no pages. It must be aligned to V2 without claiming files/pages are present when they are not.
- The API contract describes endpoints that are not implemented in the inspected Java source. Edward must coordinate backend API integration and error behavior; Sam must coordinate frontend integration. Keep cross-meeting evidence permitted in storage and subject to reviewer verification in the coordinated API/frontend behavior.

## Historical verification baseline from the initial implementation plan

- The repository contains 127 `@Test` annotations. Four Dublin fixture integration tests are gated by `CITY_TRACKER_FIXTURE_DIR` and are skipped when it is unset.
- A prior report of 197 tests and four skips is historical and was not reproduced.
- The previous `./mvnw -o test` attempt could not start because Maven failed to open a lock under the user-level `~/.m2/repository`; no tests ran. Database connection variables were unset and no database was inspected or changed during that attempt.
- A successful baseline remains required before implementation sign-off. Use an approved Maven cache and disposable PostgreSQL test configuration so tests cannot touch a developer database.
- Git verification note: `git diff --check` checks tracked changes but does not inspect untracked files unless staged. Check untracked files separately before reporting whitespace verification.

## Authorization boundary

This specification was originally documentation only. Michael's task-specific authorization on 2026-12-26 supersedes that stop condition for safe repository inspection, documentation edits, and application implementation that does not require an unapproved database change. It does not authorize Flyway repair, migration execution, seed writes, changes to existing database records, or a branch merge/push. Those actions still require the safeguards and approvals stated above.

## Handover preflight — 2026-12-26 (historical)

The following preflight, rehearsal and approved live
reconciliation activities describe Michael's database
environments.

The database names, migration histories, backup artifacts
and approval decisions recorded in these sections must not
be confused with Edward's independent integration database
and December 28 migration verification environment.

The primary-workspace browser smoke test passed against an isolated PostgreSQL
17.12 database and temporary PDF storage. Reviewer login, both official uploads,
extraction, draft and evidence creation, approved status, publication, public
search and detail, and JSON download were verified in the browser. The agenda
returned seven pages and the minutes four. Both stored files matched their
SHA-256 keys and recorded sizes. The downloaded JSON contained the published
item. The temporary application and PostgreSQL server were stopped afterward.
The previous full Maven result was 317 passed, zero failures, errors or skips,
including the four Dublin fixture tests. The full suite was not rerun for this
smoke check.

The original database was inspected through an existing authenticated pgAdmin
query session using read-only SELECT statements. It contained three meetings,
three documents, four items, five evidence records, three PDF content records
and no canonical pages. All content remains unverified and pending, including
one placeholder hash. No orphan references, duplicate identity keys, missing
content links, invalid content hashes or storage keys, or stored URL
normalization mismatches were found in the checks. Physical storage for the
original was not verified.

The live history records successful V1 `-700134485`, V2 `-149604336` and V3
`246413449`. The supplied December 25 backup records V2 `703471429` with the
same installation timestamp and no V3. The change in the V2 history checksum
is confirmed, but the action or operator responsible is unknown. The exact
historical V2 SQL was not recovered from the available project artifacts.
The current working-tree V3 resolves to `-1749419245`; the committed V3 in
HEAD resolves to the live `246413449`. The current V3 therefore cannot validate
against the live history as it stands.

The live catalog matches the disposable current schema for all 53 columns,
32 constraints and 22 indexes. The live URL normalizer differs from the current
definition in its port-range validation and numeric default-port handling.
The existing stored URL keys matched the live normalizer. The recovery database
exists, but a separate authenticated query connection was unavailable. Its live
schema and history remain unverified.

### Reconciliation decision gate

Do not repair or migrate the original or recovery database yet. First obtain a
fresh backup and an authenticated read-only recovery preflight. Retain the
backup and original history as audit evidence. Review the corrected V3 and a
forward-only V4 that makes the normalizer definition explicit and idempotent.
Rehearse any proposed history reconciliation and V4 on a new isolated clone,
then compare schema, function, history, IDs, counts and references with the
fresh-install result. Inspect the full proposed Flyway repair effects before
approval, since repair can alter more than one history entry.

Keeping the corrected V3 would require an explicitly approved, documented V3
checksum repair for the original before validation can pass. That repair would
change history metadata without executing the corrected V3, so V4 must establish
the missing function change and the audit record must retain the original
checksum and SQL provenance. Restoring the committed V3 avoids that metadata
change but its unconditional identity constraint addition conflicts with a
fresh current V2. That alternative needs a separately reviewed fresh-install
strategy and a forward correction. No reconciliation action was performed on
the original or recovery database during this preflight.

Take a fresh custom-format backup of the original and preserve the existing
backup. Verify the archive with `pg_restore --list` and restore it into a new
isolated database. Capture its history and row/ID checks before rehearsing the
approved repair and V4. Check the entire history afterward, the normalizer,
all constraints and indexes, and the application workflows against the clone.
Keep original history and migration artifacts with the rehearsal evidence.

If validation fails, stop and retain the original database. For a failed
cutover, restore the verified backup into a separate database, validate it,
and obtain approval before switching the application to it. Account for writes
since the backup before any cutover. Flyway repair cannot roll back schema
changes or restore provenance. Any original-database history repair, migration
or cutover needs Michael's explicit approval after the clone rehearsal.

### V4 preparation and isolated rehearsal

The original and recovery databases were inspected through authenticated
read-only pgAdmin queries. Both record V1 `-700134485`, V2 `-149604336` and
V3 `246413449` as successful. Both have three meetings, three documents,
four items, five evidence records, three content records and no canonical
pages. The recovery catalog has the same columns, indexes and normalizer as
the original. Seven CHECK definitions render equivalent casts differently.
The checked identity and reference preconditions passed.

The prepared `V4__reconcile_url_normalizer.sql` installs the corrected
normalizer and rejects any stored document or meeting URL key that would
change. It does not rewrite keys or project data. Review this SQL before live
deployment. V1, V2 and the existing V3 file were not changed for this rehearsal.

The pgAdmin backup job stalled without a usable archive. A private read-only
logical snapshot of the original was used to construct a new isolated
PostgreSQL 17 clone. Before repair, every project row and history entry,
column, constraint, index, function and sequence state matched the snapshot.
This snapshot is not a substitute for a fresh full live backup.

Flyway validation on the clone identified the expected V3 checksum mismatch.
Flyway repair aligned exactly one entry, V3, with zero removed or deleted
entries. Only its checksum changed. V4 then applied successfully and Flyway
validation passed. All project rows, identifiers, columns, constraints, indexes
and sequences remained unchanged. The function matched the corrected
definition. A mismatched-key negative test failed as intended and rolled back.
The normalizer checks passed.

A pre-repair clone archive was restored into a separate disposable database.
Rows, history, columns, indexes, function and sequences matched the original
snapshot. CHECK definitions matched after accounting for PostgreSQL's
dump/restore cast rendering.

The approval gate above was satisfied for the original database only. The
following live verification supersedes the historical preflight and decision
gate. Recovery and integration databases remain untouched.

### Approved live reconciliation — 2026-12-26

Michael explicitly approved the original-only V3 checksum reconciliation and V4
migration after successful disposable rehearsal, subject to backup and preflight
checks. The fresh custom-format backup `city_decisions_tracker_final_backup.dump`
was restored successfully into an isolated PostgreSQL 17.12 cluster. Its SHA-256
was `a734ccac7c7c51346c2f80f930263d89de04a6686a16f474b539e09f8b488fbb`.
Restored records, columns, indexes, function and sequences matched the rehearsal
snapshot. All 32 constraints matched after accounting for equivalent cast
rendering. The isolated server was stopped.

Immediately before repair, the live read-only snapshot matched the rehearsal
in full. Flyway aligned only V3 from `246413449` to `-1749419245`, with zero
removed or deleted entries. The other history entries and all project data
remained unchanged. V4 then applied successfully, and full Flyway validation
passed. The final successful history is

| Version | Checksum |
| --- | --- |
| V1 | `-700134485` |
| V2 | `-149604336` |
| V3 | `-1749419245` |
| V4 | `590071189` |

Post-migration and post-startup comparisons preserved all project rows and IDs,
relationships, columns, constraints, indexes and sequences. Counts remained
3 meetings, 3 documents, 4 items, 5 evidence records, 3 PDF contents and 0
canonical pages. Read-only URL checks confirmed numeric default-port removal,
path and query preservation, and rejection of out-of-range ports. The Java 21
application started on loopback, returned HTTP 200 with health UP, and was
stopped after verification.

The V3 repair changed metadata only and did not execute corrected V3 SQL.
It does not prove recovery of the historical SQL artifact. The earlier V2
checksum discrepancy remains documented above. Preserve the verified backup
and rehearsal evidence for recovery and audit. No recovery or integration
database was changed, and no Git commit, merge or push was performed.

---

## Phase 19 — Final Application and Database Consolidation

### Objective

Consolidate the verified frontend, backend and database
implementations into a common application branch while
preserving existing functionality, migration history,
verification evidence and database integrity.

### Phase 19.1 — Repository Synchronization

Status: COMPLETED

The integration branch `integration/final-system-testing`
was synchronized with its remote counterpart at commit
`bce67c5`.

Michael's updated implementation was identified at commit
`52701d7` on `feature/frontend-integration`.

The main branch also contained the consolidated Week 1
frontend, backend and database deliverable evidence.

The Week 1 documentation merge into main does not establish
that the complete application implementation has been merged.

### Phase 19.2 — Implementation and Migration Comparison

Status: COMPLETED

The integration branch was compared directly with Michael's
updated implementation.

The comparison identified:

- Identical V1 and V2 migration files.
- Two additional database migrations, V3 and V4.
- Documentation updates covering implementation status,
  database reconciliation and verification history.
- Non-functional end-of-file differences in selected
  application source files.
- Frontend Firebase configuration present in the integration
  branch that must be preserved.

Selective incorporation was chosen to preserve the existing
verified integration implementation and frontend configuration.

This approach incorporates selected file contents without
creating a Git merge relationship between the branches.

Final branch ancestry and pull request strategy remain
subject to coordinated team review.

### Phase 19.3 — Independent Database Migration Verification

Status: COMPLETED

Verification date: December 28, 2026.

A custom-format PostgreSQL backup of the existing V2
integration database was created and restored into a
separate verification database.

#### Verification Environment

| Component | Configuration |
| --- | --- |
| Integration source commit | `bce67c5` |
| Migration source commit | `52701d7` |
| Java | 21.0.6 |
| Spring Boot | 4.2.0 |
| PostgreSQL | 17.12 |
| Verification branch | `verification/v3-v4-migrations` |
| Original database | `city_decisions_tracker_integration` |
| Verification database | `city_decisions_tracker_migration_test` |
| Verification application port | 8082 |
| Backup size | 35,678 bytes |
| Restore exit code | 0 |

#### Flyway Verification Results

| Version | Checksum | Result |
| --- | --- | --- |
| V1 | -700134485 | SUCCESS |
| V2 | -149604336 | SUCCESS |
| V3 | -1749419245 | SUCCESS |
| V4 | 590071189 | SUCCESS |

All four migrations were successfully validated.

V3 and V4 were applied normally through Flyway without
requiring checksum repair or manual history modification.

#### Record Preservation Results

| Table | Before | After | Result |
| --- | --- | --- | --- |
| meetings | 2 | 2 | PASS |
| documents | 3 | 3 | PASS |
| pdf_contents | 3 | 3 | PASS |
| pdf_content_pages | 12 | 12 | PASS |
| items | 0 | 0 | PASS |
| evidence | 0 | 0 | PASS |

All four populated table fingerprints matched between the
original and migrated databases.

Additional integrity checks confirmed:

- Zero document URL normalization mismatches.
- Zero meeting URL normalization mismatches.
- Zero orphaned documents.
- Zero orphaned extracted pages.
- Validated meeting identity constraint.
- Fallback unique index covering NULL and blank stable IDs.
- Successful JPA and reviewer authentication initialization.
- Application health status UP.

V3 and V4 were applied in 33 milliseconds.

Spring Boot started successfully in 5.349 seconds.

The original integration database was not upgraded.

#### Verification Limitations

- No populated item or evidence records were present in
  the restored migration dataset.
- Physical PDF files were outside the migration test scope.
- The full automated regression suite was not repeated.
- Exhaustive URL normalization and uniqueness behavior
  testing was outside this verification scope.
- Existing document provenance questions are separate from migration compatibility. The subsequent Phase 19.5.3 read-only investigation confirmed one incorrect document association and matching extracted text fingerprints for the November 17 minutes despite a different PDF binary fingerprint. Corrective data operations remain subject to explicit team authorization.

Detailed migration evidence is recorded in:

- [API Contract](../API_Contract.md)
- [Database Design Decisions](DATABASE_DESIGN_DECISIONS.md)
- [Project README](../README.md)

### Phase 19.4 — Application Branch Consolidation

Status: IN PROGRESS

The verified V3 and V4 migration files are being incorporated
from commit `52701d7` into `integration/final-system-testing`.

The following documentation is being reconciled:

- API_Contract.md
- README.md
- docs/DATABASE_DESIGN_DECISIONS.md
- docs/IMPLEMENTATION_PLAN.md

Consolidation must preserve:

- Existing verified backend workflows.
- Frontend integration and Firebase configuration.
- V1 and V2 migration integrity.
- Michael's historical database reconciliation evidence.
- Edward's independent migration verification evidence.
- Existing database approval and authorization boundaries.

The consolidated changes must be reviewed before committing
and pushing the integration branch.

### Phase 19.5 — Outstanding Issue Resolution

Status: PENDING

Investigate and resolve the remaining identified issues:

1. Undefined API route error handling — RESOLVED AND VERIFIED
   IN ISOLATION (December 28, 2026).

   - Reproduced the reported HTTP 500 response.
   - Confirmed NoResourceFoundException as the root cause.
   - Added specific exception handling for
     NoResourceFoundException and NoHandlerFoundException.
   - Preserved the existing generic HTTP 500 exception handler.
   - Successfully compiled 88 Java source files using Java 21.
   - Passed all four targeted runtime verification checks.
   - Preserved the verified correction in commit ef00e21.
   - Incorporated the correction into the consolidated
     integration workspace without merge conflicts.
   - No database schema changes were required.
   - Consolidated application verification remains pending
     under Phase 19.6.

2. Intermittent CSRF-related HTTP 403 response — investigation completed; original cause unconfirmed.

   Independent investigation completed on December 28, 2026.

   - Reviewed frontend CSRF management, login handling, reviewer operation safeguards, backend security configuration and the   authentication controller.
   - Executed 11 targeted security checks against the isolated V4 application on port 8082.
   - All 11 executed checks passed, with zero failures.
   - Confirmed rejection of stale pre-login CSRF tokens with HTTP 403.
   - Confirmed preservation of authenticated sessions following rejected requests.
   - Confirmed acceptance of fresh CSRF tokens and successful session invalidation after logout.
   - No security implementation changes were required based on the verified scenarios.
   - No database records, schema definitions or migration history were modified.
   - The original intermittent browser failure and its possible relationship to the subsequent duplicate item conflict remain unconfirmed.
   - Natural session expiration and browser-based reviewer save recovery remain outstanding verification considerations.
   - Focused reviewer workflow verification is retained under Phase 19.6.
3. Original integration document provenance investigation — COMPLETE (December 29, 2026).
   - All three registered physical PDFs match their recorded database SHA-256 fingerprints.
   - Document 1 matches the official December 1 agenda fixture.
   - Document 2 is an incorrectly associated Computer Basics Class Recap internship project brief.
   - Document 3 has matching extracted text fingerprints across all four pages, totaling 5339 characters, despite a different PDF binary fingerprint from the official November 17 minutes fixture.
   - Documents 2 and 3 have zero evidence references and zero other document associations sharing their respective PDF content.
   - Preserve Documents 1 and 3.
   - Controlled cleanup of Document 2 remains pending explicit team authorization.
   - No database records or physical files were modified.
Any modifications must preserve existing security controls,
database integrity and verified application functionality.

### Phase 19.6 — Targeted Consolidated Application Verification

Status: PENDING

Perform targeted verification of the consolidated application
in an approved isolated environment.

Verification should prioritize:

- Successful application startup with V1 through V4.
- Reviewer authentication and CSRF protection.
- Undefined API route error handling.
- Document upload and retrieval.
- Duplicate and conflict response behavior.
- Item and evidence management.
- Publication and public search.
- Public item details and JSON export.

Reuse existing verification evidence where appropriate.

Additional regression testing should be proportionate to the
changes introduced during consolidation and issue resolution.

Do not run database-writing tests against the original
integration database.

### Phase 19.7 — Coordinated Team Acceptance

Status: PENDING

Coordinate final application acceptance with:

- Sam: Frontend implementation and user workflows.
- Edward: Backend APIs, security and application integration.
- Michael: Database migrations, constraints and data integrity.

Confirm the final application branch, pull request strategy,
database upgrade procedure and remaining acceptance criteria.

No final application merge into main should occur without
coordinated team approval.

### Phase 19.8 — Final Documentation and Handover

Status: PENDING

Prepare the final project handover, including:

- Application architecture and implementation summary.
- Environment setup instructions.
- Database migration and recovery procedures.
- API contract documentation.
- Frontend integration instructions.
- Verification and regression evidence.
- Known limitations and outstanding issues.
- Final team acceptance record.

Ensure that documentation accurately distinguishes verified
results, reported results and pending activities.

### Database Upgrade Authorization

Michael's December 26 approval applied to the specific
original database reconciliation documented in his environment.

Edward's December 28 verification did not require Flyway
repair and does not authorize upgrading the original
integration database.

Any future upgrade requires explicit approval, a verified
backup, appropriate preflight checks and a recovery procedure.

Flyway repair must not be performed merely because another
database environment previously required it.

## Phase 19.5 — Outstanding Issue Investigation Completion

**Completion date:** December 29, 2026

**Investigation status:** COMPLETE

### Phase 19.5.1 — Undefined API Route Handling

Status: COMPLETE

- Identified the cause of undefined API routes incorrectly returning HTTP 500.
- Implemented targeted exception handling to return HTTP 404.
- Passed all four targeted runtime verification checks in the isolated migration verification environment.
- Consolidated the correction into the integration branch.

Integration commit: `7f0cdb1`

### Phase 19.5.2 — CSRF and Reviewer Security Investigation

Status: COMPLETE

- Reviewed frontend CSRF handling, backend security configuration, authentication lifecycle and reviewer workflow controls.
- Passed all eleven targeted security verification checks.
- Confirmed expected authentication and CSRF enforcement behavior.
- Retained the existing security implementation because no reproducible implementation defect was established.
- The original intermittent browser HTTP 403 root cause remains unconfirmed.
- Focused browser-based reviewer workflow verification remains scheduled for Phase 19.6.

Integration commit: `653c08f`

### Phase 19.5.3 — Original Integration Document Provenance

Status: COMPLETE

| Subphase | Activity | Status |
|---|---|---|
| 19.5.3.1 | Document metadata verification | COMPLETE |
| 19.5.3.2 | Extracted content inspection | COMPLETE |
| 19.5.3.3 | Physical PDF and fixture comparison | COMPLETE |
| 19.5.3.4 | Resolution assessment | COMPLETE |
| 19.5.3.5 | Documentation and consolidation | COMPLETE |

The investigation established:

- All three registered physical PDFs match their recorded database fingerprints.
- Document 1 matches the official December 1 agenda fixture.
- Document 2 contains an unrelated internship project brief incorrectly associated with Dublin City Council minutes.
- Document 3 has matching extracted text fingerprints across all four pages despite a different binary fingerprint from the official fixture.
- Documents 2 and 3 have no evidence references or other document associations sharing their respective PDF content.
- Fifteen additional small PDFs were identified but not conclusively classified.
- No database records, physical files or migration history were modified during the provenance investigation.

Detailed findings are documented in API_Contract.md and README.md.

### Deferred Corrective Actions and Authorization Requirements

The following operations remain outside the completed investigation scope:

- Controlled cleanup of the incorrect Document 2 association and its exclusively associated content, subject to team authorization, backup safeguards and dependency revalidation.
- Any replacement of Document 3 or other existing physical PDFs.
- Removal of additional suspected testing artifacts.
- Application of Flyway V3 and V4 to the original integration database.
- Any original database migration history repair.
- Coordinated team acceptance and final integration approval.

No replacement of Document 3 is recommended on the available evidence. Its binary fingerprint discrepancy remains documented.

### Phase 19 Consolidated Progress

| Phase | Activity | Status |
|---|---|---|
| 19.1 | Repository synchronization and branch assessment | COMPLETE |
| 19.2 | Incoming implementation and migration review | COMPLETE |
| 19.3 | Isolated V3 and V4 migration verification | COMPLETE |
| 19.4 | Implementation and documentation consolidation | COMPLETE |
| 19.5 | Outstanding issue investigation and resolution assessment | COMPLETE |
| 19.6 | Targeted consolidated application verification | PENDING |
| 19.7 | Coordinated team acceptance | PENDING |
| 19.8 | Final documentation and project handover | PENDING |

Phase 19.5 investigation activities are complete. Deferred corrective operations remain separately tracked and must not be performed without explicit authorization.

The next activity is Phase 19.6 targeted consolidated application verification. Verification must use an appropriately isolated environment and must not trigger unauthorized migrations against the original integration database.

---

## Backend Refinement — Implementation and Verification Completion Report

- **Date:** December 30, 2026
- **Responsible developer:** Edward Ssevume
- **Shared baseline:** `12df6d7`
- **Working branch:** `feature/backend-refinement`
- **Status:** Implementation and regression verification completed; final publication pending.

### 1. Team Coordination and Agreed Scope

Following the consolidation of the shared repository, the team agreed to refine the existing implementation while preserving all completed contributions and Week 1 deliverable evidence.

Responsibilities were allocated as follows:

- Sam: Frontend refinement.
- Edward: Backend refinement.
- Michael: Database refinement.

The backend refinement focused on code quality, defensive programming, maintainability and regression verification without introducing unnecessary architectural or functional changes.

### 2. Backend Implementation Progress

| Activity | Description | Status |
|---|---|---|
| B0 | Repository preparation and shared baseline synchronization | Complete |
| B1 | Backend code inspection and assessment | Complete |
| B2 | Targeted backend code corrections | Complete |
| B3 | Outstanding backend and API issue assessment | Complete |
| B4 | PDF processing and storage assessment | Complete |
| B5 | Existing backend functionality assessment | Complete |
| B6 | Final backend regression verification | Complete |
| B7 | Documentation, publication and team communication | In progress |

### 3. Implemented Code Corrections

The following three narrowly scoped corrections were completed:

1. Added null-authority filtering in `AuthController.java` to prevent potential null-pointer errors during role extraction.
2. Removed a duplicate `Meeting` import from `DocumentUploadService.java`.
3. Removed a redundant scheme null check from `HttpUrlValidator.java` while preserving existing URL validation behavior.

The application source changes comprised three insertions and three deletions across three Java files.

No database migration scripts, test source files, frontend files or established API structures were modified during this backend refinement.

### 4. Regression Verification Results

| Verification activity | Result |
|---|---|
| Targeted backend unit tests | 56/56 passed |
| Initial comprehensive regression | 286 passed; 31 configuration errors |
| Corrected comprehensive regression | 311 passed; 6 configuration errors |
| Targeted authentication regression | 6/6 passed |
| Consolidated distinct backend tests | 317/317 passed |
| Assertion failures | 0 |
| Unresolved automated test errors | 0 |
| Skipped tests in the corrected comprehensive run | 0 |
| Official Dublin fixture integration tests | 4/4 passed |
| Flyway migration validation | 4/4 successful |

The initial regression encountered missing Flyway database credentials. After correcting the database configuration, the remaining authentication errors were traced to missing reviewer environment variables.

Both configuration issues were resolved without further application source code modifications.

All 317 distinct backend tests passed across the corrected comprehensive regression and targeted authentication regression. A single successful comprehensive execution of all 317 tests was not performed.

The final targeted authentication regression returned `BUILD SUCCESS` with Maven exit code `0`.

### 5. Database and Storage Safety

Regression testing used the authorized disposable PostgreSQL database `city_decisions_tracker_test` and separate automated PDF storage.

Flyway successfully validated all four migrations and upgraded the test database from V2 to V4.

Subsequent authentication testing confirmed that the database remained at V4, with no further migration required.

Temporary testing environment variables were restored following execution.

No original project database modifications, migration repairs or schema resets were performed as part of the backend refinement regression procedure.

### 6. Outstanding Matters

| Matter | Status |
|---|---|
| Undefined API endpoints returning HTTP 500 | Previously corrected and verified; correction preserved |
| Intermittent browser HTTP 403 behavior | Original root cause remains unconfirmed |
| Document provenance and classification concerns | Pending separate authorized data reconciliation |
| Backend Git publication | Pending |
| Coordinated team acceptance | Pending |

The successful automated regression results do not establish that the outstanding browser behavior or document provenance concerns have been resolved.

### 7. Completion and Handover Criteria

The remaining backend refinement activities are:

- Complete and review the updated project documentation.
- Verify the final repository changes and whitespace consistency.
- Commit the approved backend refinements and documentation.
- Publish the backend refinement branch.
- Communicate the completed work and verification results to the team.
- Support coordinated team acceptance and integration into the shared main branch.

The backend implementation and regression verification are complete within the agreed refinement scope. No additional application source changes or regression executions are planned unless new defects, integration conflicts or acceptance requirements arise.


## Integrated verification update - December 31, 2026

This update supersedes the earlier pending-publication and browser-investigation status for the merged candidate. Michael's `663b133` and Edward's `f8ef30e` are included. One full backend run passed 319 tests, frontend tests passed 15 checks, and live API testing passed 82 checks. See [integration verification at commit 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md) for results and remaining data-access limitations.

CSRF failures now return HTTP **403** with JSON code **`CSRF_INVALID`**. A normal authorization failure still uses **`FORBIDDEN`**. Endpoint paths, DTO fields and HTTP statuses remain unchanged. The browser refreshes `/api/auth/csrf` and retries a modifying request **once only** when the code is `CSRF_INVALID`; it preserves the original JSON or multipart body. It never replays a permission failure, HTTP 500 or uncertain network failure. Missing routes return HTTP 404; the frontend favicon is served successfully. Expired private-page sessions show a sign-in message.

This addresses the reproduced stale-token scenario across tabs; it does not prove every possible historical HTTP 403 had that cause. CSRF remains enabled, including rejection of missing and stale tokens. Spring's [CSRF documentation](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) describes token clearing on authentication and rejection before the controller is invoked.

The local official PDFs pass physical-file, hash, byte-size and extracted-page checks. Edward's separate historical integration database and extra files were not available, so those provenance concerns remain unverified. The read-only `scripts/Verify-Dublin-Provenance.ps1` utility identifies fixture mismatches without overwriting content or deleting evidence. Final demo recording and team acceptance remain pending.
