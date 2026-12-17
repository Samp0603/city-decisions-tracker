# Database V2 Implementation Specification

**Status:** Ordered implementation specification for Michael's direction. The architecture decisions listed as Approved in `DATABASE_DESIGN_DECISIONS.md` were approved on 2026-12-16. This plan does not authorize execution, a database migration, or a production rollout. Obtain separate authorization before implementation and before any database-writing operation.

## Implementation roles

- Codex performs repository implementation under Michael's direction after separate implementation authorization and completion of the Phase 0 coordination prerequisites.
- Michael directs database design and approves database decisions, migration SQL, data mappings and migration results.
- Edward coordinates and verifies backend API integration, including upload conflict behavior, duplicate response contract, extraction lifecycle and endpoint verification.
- Sam coordinates frontend integration, including document-ID/page behavior, duplicate feedback and cross-meeting evidence selection.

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

## Current verification baseline

- The repository contains 127 `@Test` annotations. Four Dublin fixture integration tests are gated by `CITY_TRACKER_FIXTURE_DIR` and are skipped when it is unset.
- A prior report of 197 tests and four skips is historical and was not reproduced.
- The previous `./mvnw -o test` attempt could not start because Maven failed to open a lock under the user-level `~/.m2/repository`; no tests ran. Database connection variables were unset and no database was inspected or changed during that attempt.
- A successful baseline remains required before implementation sign-off. Use an approved Maven cache and disposable PostgreSQL test configuration so tests cannot touch a developer database.
- Git verification note: `git diff --check` checks tracked changes but does not inspect untracked files unless staged. Check untracked files separately before reporting whitespace verification.

## Authorization boundary

This specification is documentation only. Approval of the architecture is not authorization to implement it, execute migrations, run database-writing tests, seed a database, or deploy. Stop after this specification and wait for Michael's separate implementation authorization.
