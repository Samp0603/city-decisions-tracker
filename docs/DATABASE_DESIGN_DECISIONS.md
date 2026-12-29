# Database Design Decisions

**Status:** The Database V2 architecture decisions recorded below were approved by Michael on **2026-12-16**. Approval records the architecture direction; it does not mean Database V2 is implemented or authorize database changes.

## Approval register

| Decision | Approval status | Approval date |
| --- | --- | --- |
| A. Shared PDF content and shared extracted pages | Approved | 2026-12-16 |
| B. Evidence remains attached to document associations; cross-meeting references remain possible | Approved | 2026-12-16 |
| C. Immutable content and duplicate/replacement behavior | Approved | 2026-12-16 |
| D. Separate storage and extraction lifecycle; verify content-addressed storage | Approved | 2026-12-16 |
| E. Conservative official document URL normalization for association matching | Approved | 2026-12-16 |
| F. Preserve document-oriented API IDs and page response shape | Approved | 2026-12-16 |
| G. Meeting identity and fallback | Approved | 2026-12-16 |
| H. Document association uniqueness | Approved | 2026-12-16 |
| I. Updated PDF conflict behavior and deferred versioning | Approved | 2026-12-16 |
| J. Cross-meeting evidence at database level | Approved | 2026-12-16 |

## A. Approved: shared PDF content architecture

- Introduce `pdf_contents` as the record for unique PDF byte content, identified by a SHA-256 hash with a unique database constraint.
- Store shared PDF metadata and processing state on the content record.
- Introduce `pdf_content_pages` to store extracted page text once per unique PDF, keyed by content and page number.
- Add `pdf_content_id` to `documents`. Keep `documents` as the meeting-specific source association.
- Preserve existing document association IDs wherever possible. Do not replace a document row with a content row.
- Do not duplicate extracted page text for each meeting association.
- A matching SHA-256 identifies reusable content; it does not collapse distinct official URLs, meetings, document types or document IDs.
- Shared physical PDF storage, extraction state and canonical extracted pages are owned by the shared content record.

## B. Approved: evidence relationships

- Keep `evidence.document_id` referencing `documents.id`; do not point evidence directly to `pdf_contents`.
- Preserve the distinction between PDF content and its association with a meeting, official URL and document type.
- Permit cross-meeting evidence at the database level. Reviewer verification remains important; coordinate API and frontend policy with Edward and Sam.
- Do not introduce a database constraint that requires an evidence document to belong to the same meeting as its item.

## C. Approved: immutable content and duplicate behavior

| Situation | Approved behavior |
| --- | --- |
| Same meeting-specific association and same SHA-256 | Reuse the existing document association. |
| Different association and existing SHA-256 | Create a new document association pointing to the existing PDF content. |
| Same association but different SHA-256 | Return HTTP 409; do not silently replace the content association. |
| Different association and different SHA-256 | Create new PDF content and a new association. |

Additional approved requirements:

- Never overwrite existing PDF content or silently change an existing association's `pdf_content_id`.
- Preserve existing evidence and association relationships.
- Use database uniqueness constraints and safe conflict recovery for concurrent uploads.
- On a uniqueness conflict, re-read and resolve the existing record; do not blindly retry an insert or update an existing association.
- The HTTP 409 behavior is approved. Edward must still verify the endpoint implementation and finalize the full duplicate response status/body contract for non-conflict cases.

The approved association matching key uses meeting ID, normalized official URL and document type.

## D. Approved: storage and extraction lifecycle

- Keep physical storage state separate from extraction state.
- Store one physical PDF using a SHA-256-derived storage key and store extracted pages once in `pdf_content_pages`.
- Verify existing physical files by recalculating SHA-256, not by comparing file size alone.
- A missing or corrupt physical file is not `manual_required` extraction.
- Preserve the public extraction-state meanings already established by the API.
- Prevent concurrent workers from processing the same content simultaneously through an appropriate claim or lease mechanism.
- A retry or duplicate-processing attempt must not downgrade `manual_required` to `pending` without an explicitly approved retry transition.
- Exact internal processing metadata and state-transition mechanics may be refined during implementation. The separation of storage and extraction state is approved.

## E. Approved: conservative official URL normalization

Preserve the original `official_url` for provenance and display. A separate normalized value/key may be used for association matching. The approved normalization policy:

- Trim outer whitespace.
- Require an absolute HTTP or HTTPS URL with a hostname; reject user-info credentials.
- Lowercase scheme and hostname and remove the corresponding default port (`:80` for HTTP and `:443` for HTTPS).
- Preserve path case, trailing slash, percent encoding, query order, repeated parameters, query values and fragments.
- Do not switch HTTP to HTTPS, follow redirects to establish identity, remove query parameters, or assume tracking parameters are irrelevant.

The objective is to avoid incorrectly merging distinct official document URLs. Apply these same conservative transformations when matching normalized meeting source URLs: trim outer whitespace, require an absolute HTTP/HTTPS URL with a hostname and no user-info, lowercase scheme/hostname, remove only the corresponding default port, and preserve path case, trailing slash, percent encoding, query order/values/repetition and fragments. Preserve each original URL separately for provenance.

## F. Approved: API compatibility and identifiers

- Preserve the existing `documentId`, `meetingId` and `officialUrl` behavior.
- Do not expose internal `pdf_content_id` or storage keys through public responses unless separately approved.
- Preserve the document-pages endpoint's document-specific identity and response shape.
- Keep `DocumentPageResponse` compatible with the concrete response contract: page number and text.
- Keep `DocumentPagesResponse` associated with the requested document ID and its public extraction state.
- Do not preserve database page-row IDs solely for compatibility unless a real consumer is identified.
- Record and resolve the API contract's DocumentPage `id` field inconsistency as a contract cleanup task. It is not grounds for adding a page mapping table without evidence of a consumer.

## G. Approved: meeting identity and fallback

**Approval status:** Approved. **Approval date:** 2026-12-16.

- Primary meeting identity is `(city, stable_source_id)`.
- If a stable source ID is unavailable, use `(city, normalized meetingSourceUrl)` as the fallback identity.
- Meeting date is descriptive metadata, not a unique identity field.
- Preserve the original `meetingSourceUrl` separately from a document's `officialUrl`.
- Do not introduce a mandatory `sourceSystem` field in this implementation. Do not introduce other mandatory identity fields without approval.
- Meeting input must provide `city` and either `stableSourceId` or the fallback `meetingSourceUrl`. `meetingDate` remains descriptive metadata.

## H. Approved: document association uniqueness

**Approval status:** Approved. **Approval date:** 2026-12-16.

- A document association is unique by `(meeting_id, normalized official_url, document_type)`.
- Preserve the original `official_url`; use a separate normalized matching value/key for uniqueness.
- Apply the conservative official URL normalization rules in Decision E. Sharing PDF bytes alone does not merge associations.

## I. Approved: updated PDFs and deferred versioning

**Approval status:** Approved. **Approval date:** 2026-12-16.

- Never silently overwrite existing PDF content or evidence.
- If an existing association receives different PDF content, return HTTP 409 and leave its association, content and evidence unchanged.
- Defer the `document_versions` table and revision approval workflow until after the immediate end-to-end workflow.

## J. Approved: cross-meeting evidence

**Approval status:** Approved. **Approval date:** 2026-12-16.

- Permit cross-meeting evidence references at the database level, subject to reviewer verification.
- Evidence continues referencing a document association, which retains its own meeting relationship.
- API validation and frontend selection must not imply a database same-meeting restriction.

## Historical findings from the pre-V2 review

The bullets in this subsection describe the repository at the time of the original architecture review. Current repository and backup-snapshot findings are recorded below; where they conflict, the dated findings below supersede the historical statements.

- The only migration is `V1__create_core_schema.sql`. It defines `meetings`, `documents`, `document_pages`, `items` and `evidence`.
- V1 `documents` stores `meeting_id`, `official_url`, `document_type`, `file_hash` and `extraction_state` on each association. `file_hash` has a non-unique index; there is no association uniqueness constraint.
- V1 `document_pages` belongs directly to a document, has unique `(document_id, page_number)`, and is cascade-deleted with its document.
- V1 `meetings.stable_source_id` is nullable and not unique. The table does not store a meeting source URL or jurisdiction/source namespace.
- V1 `items` is unique by `(meeting_id, official_item_number)`. Evidence has independent item and document FKs and no same-meeting constraint.
- JPA entities mirror V1. Repositories are plain `JpaRepository` interfaces without custom lookup methods.
- `FileHashUtil` calculates SHA-256. `PdfStorageService` stores PDFs at hash-derived keys and publishes without overwriting existing files. Its current reuse check compares size, not SHA-256.
- `PdfTextExtractionService` extracts normalized text page by page and returns `manual_required` for unavailable, encrypted, empty or unreadable PDFs. Extracted content is not persisted by the reviewed service.
- No document REST controller or upload/retrieval orchestration service was found. DTOs and validation/error handling exist, but repository persistence is not connected to endpoints. No HTTP 409 handler was found.
- The API contract documents upload/retrieval behavior as proposals and leaves duplicate response details for coordination.
- The live database was not inspected during that original review. A previous local readiness check found no PostgreSQL response; persisted meeting/page counts and storage state were then unknown.

## Repository and database snapshot findings — 2026-12-26

The following findings describe Michael's database development
and reconciliation environments as recorded on December 26,
2026. They are retained as historical evidence and do not
describe the current state of Edward's integration workspace.

Later reconciliation outcomes are recorded in the dated
handover section below.

- The primary workspace is on `feature/frontend-integration` at `ec90d1a`, one commit ahead of `origin/feature/frontend-integration` at `c2eed67`. The working tree also has an unrelated untracked `.vscode/` directory; it was left untouched.
- The primary workspace contains V1, V2 and `V3__reconcile_meeting_and_document_schema.sql`. The separate integration-test workspace is detached at `bce67c5`; its tree has no V3 migration. With Michael's approval, its reviewer item and evidence APIs, public item search/detail/export APIs, related DTOs/services/tests, and frontend/API-contract updates have been ported as unstaged working-tree edits. No Git merge command was run.
- The primary backend now includes PDF upload, shared-content/page retrieval, reviewer authentication, and the ported item/evidence/public workflows. The port is still subject to a full database-backed test run.
- The supplied custom-format backup `city_decisions_tracker_before_flyway_recovery.dump` is readable by `pg_restore --list`; it reports a PostgreSQL 17.12 dump created on 2026-12-25 at 23:03 and includes project table data and `flyway_schema_history`. The dump records successful V1 checksum `-700134485` and V2 checksum `703471429`; it contains no V3 history row. This is a backup snapshot, not verification of the current live database.
- Read-only inspection of that backup snapshot found 3 meetings, 3 documents, 4 items, 5 evidence records, 3 `pdf_contents` rows and 0 `pdf_content_pages` rows. All documents were `pending`; all PDF contents were `unverified` and `pending`. Document-to-content hashes matched, association keys had no duplicates, and all meetings satisfied V3's identity condition. No data was changed.
- The backup schema has `meetings.meeting_source_url` and `normalized_meeting_source_url` as `VARCHAR(2048)`, lacks `ck_meetings_identity_present`, keeps `documents.file_hash` `NOT NULL`, and keeps `documents.extraction_state` `NOT NULL DEFAULT 'pending'`. Its fallback meeting URL index covers only `stable_source_id IS NULL`, while current V2 includes null or blank IDs.
- The backup's `cdt_normalize_http_url` function differs from current V2: it does not reject ports outside 1–65535, and it removes default ports only when their text is exactly `80` or `443`; current V2 validates the range and compares ports numerically. V3 now replaces the older function. In the backup's existing document and meeting source URLs, 0 stored normalized values differ under the current function, so the function replacement did not require rewriting those keys.
- V3 was confirmed by Michael as not applied to any database before it was updated. Its working-tree version conditionally adds the meeting identity check and replaces the older URL normalizer with current V2's definition. It was verified both on a clean V1+V2 disposable database through Flyway and on a separate disposable clone of the supplied backup through a single-transaction SQL run. The clone's resulting schema-only dump matched the clean V1+V2+V3 schema except for PostgreSQL's different textual rendering of equivalent check expressions and dump-specific `\\restrict` tokens. It validates meeting identities and rebuilds the fallback index; the backup clone passed, with counts unchanged at 3 meetings, 3 documents, 4 items, 5 evidence rows, 3 content rows and 0 canonical pages. Its Flyway history was intentionally not rewritten by the direct SQL replay. The live original and recovery databases were not contacted.
- The default runtime is Java 25.0.2; Java 21.0.10 is also installed. The full Maven suite ran with Java 21 against the fresh disposable PostgreSQL 17.12 database: 317 tests passed, 0 failures, 0 errors, 0 skipped. All four Dublin fixture tests ran and passed (`shouldProcessOfficialDublinAgenda`, `shouldStoreBothOfficialDocumentsIndependently`, `shouldProcessOfficialDublinMinutes`, `shouldReuseIdenticalOfficialDublinPdf`). These fixture tests verify physical storage and extraction; the separate upload integration tests use generated PDFs. The temporary PostgreSQL server is stopped.
- No Flyway repair, migration, seed or write was run against the original, recovery or integration-test database. No Git merge, commit or push was performed. The fresh disposable test database and backup clone were the only databases modified.

## Coordination and verification tasks

The architecture decisions above are approved. The following integration work remains to be coordinated; it does not reopen those decisions:

- The current upload request has `city`, `meetingDate`, `officialUrl`, `documentType`, optional `stableSourceId` and a file, but no `meetingSourceUrl`. Align the request and API contract so it accepts the approved primary identity or fallback. Do not require `sourceSystem`, jurisdiction or other unapproved identity fields.
- Confirm compatibility for existing clients that provide a stable ID and for requests using the fallback URL. Keep `meetingSourceUrl` separate from document `officialUrl`.
- **Edward:** verify HTTP 409 behavior and finalize duplicate-upload response statuses/bodies for other cases.
- **Edward and Sam:** align cross-meeting evidence policy with reviewer verification, API validation and frontend selection.
- **Edward and Sam:** resolve the DocumentPage `id` inconsistency in the API contract; do not add a page-ID mapping absent a real consumer.
- **Edward and Michael:** confirm Dublin fixture storage import/verification and extraction seeding workflow. Do not represent source fixture PDFs as already present in application storage.

## Migration risks and compatibility notes

- Existing hashes are non-unique and may repeat across valid associations. A unique constraint on `documents.file_hash` would incorrectly collapse associations.
- Existing document IDs are API identifiers and evidence FKs. Replacing rows or regenerating IDs would break references and clients.
- Existing document pages and delete behavior are document-owned. Moving page text requires careful handling of existing rows, but current API page DTOs do not expose row IDs.
- V1 does not store meeting source URLs or enforce meeting identity uniqueness. Migration must implement the approved city/stable-ID primary identity and city/normalized-meeting-source-URL fallback without adding a mandatory source-system field.
- URL over-normalization can merge distinct official sources; the approved policy deliberately preserves path and query distinctions.
- The filesystem is outside PostgreSQL. A database hash cannot prove a physical file exists or matches it. Missing/unverifiable files must remain distinguishable from verified available content.
- Existing extraction states/pages may conflict among documents with identical hashes. Inventory and resolve those conflicts before backfill; do not select one silently.
- V1 has no unique association key. Inspect duplicate association candidates before adding approved association uniqueness constraints.
- Dublin seed SQL writes hash and extraction state directly to `documents` and does not seed meeting source URLs or extracted pages. It needs a reviewed content-first update during implementation.
- Filesystem and database writes are separate resources; define recovery for orphan files and missing/corrupt storage.

## Handover reconciliation status — 2026-12-26

This section records Michael's reported database reconciliation
activities in his original database environment. References to
the original, recovery and integration databases in this section
relate to his verification environments.

These activities are separate from Edward's December 28
independent migration verification.

The approved architecture remains unchanged. Earlier read-only inspection found
V2 checksum `-149604336` and V3 checksum `246413449` in the original database.
The December 25 backup records V2 `703471429`. The cause of that historical
change remains unverified, and the exact historical V2 SQL has not been recovered.

Following a successful isolated rehearsal, Michael explicitly approved the
original-only V3 checksum reconciliation and V4 migration, conditional on a
verified fresh backup and matching preflight. The live preflight matched the
rehearsed snapshot. V3's recorded checksum was repaired from `246413449` to
`-1749419245`, and V4 was applied. Repair changed history metadata without
executing the corrected V3 SQL. It does not establish recovery of historical
migration artifacts. V4 installed the corrected normalizer and checked stored
URL keys. Full Flyway validation and the application health check passed.
Project records, IDs, relationships, constraints, indexes and sequences were
preserved. The recovery and integration databases were not modified. See the
implementation plan for the backup and verification record.

---

## Independent V3 and V4 migration verification — 2026-12-28

### Objective

Independently verify the compatibility of Michael's V3 and V4
Flyway migrations with Edward's existing V2 integration database
without modifying the original database or its stored records.

### Verification Environment

- Integration source commit: `bce67c5`
- Migration source commit: `52701d7`
- Integration branch: `integration/final-system-testing`
- Verification branch: `verification/v3-v4-migrations`
- Java: 21.0.6
- Spring Boot: 4.2.0
- PostgreSQL: 17.12
- Original database: `city_decisions_tracker_integration`
- Verification database: `city_decisions_tracker_migration_test`
- Verification application port: 8082

A PostgreSQL custom-format backup of the existing integration
database was created and restored into an isolated database.

The backup size was 35,678 bytes, and the restoration completed
successfully with exit code 0.

### Flyway Migration History

| Version | Description | Checksum | Result |
| --- | --- | --- | --- |
| V1 | Create core schema | -700134485 | SUCCESS |
| V2 | Shared PDF content and identity keys | -149604336 | SUCCESS |
| V3 | Reconcile meeting and document schema | -1749419245 | SUCCESS |
| V4 | Reconcile URL normalizer | 590071189 | SUCCESS |

Flyway successfully validated all four migrations and applied
V3 and V4 to the restored V2 database.

No Flyway checksum repair, manual migration history modification
or destructive clean operation was required.

### Database Record Preservation

| Table | Before | After | Result |
| --- | --- | --- | --- |
| meetings | 2 | 2 | PASS |
| documents | 3 | 3 | PASS |
| pdf_contents | 3 | 3 | PASS |
| pdf_content_pages | 12 | 12 | PASS |
| items | 0 | 0 | PASS |
| evidence | 0 | 0 | PASS |

### Record Fingerprint Verification

| Table | Matching MD5 fingerprint |
| --- | --- |
| meetings | 664b4571c5f223fec7336dd2462cf656 |
| documents | ec015a962f203263696e7180aee685fc |
| pdf_contents | e0fa274da33a4881def8743bbc919bbe |
| pdf_content_pages | a035d30890ba1de5b98d662042576528 |

All four populated table fingerprints matched between the
original integration database and the migrated verification
database.

This provides strong evidence that existing record IDs,
relationships, metadata and extracted PDF text were preserved.

### Database Constraint and Integrity Verification

| Verification | Result |
| --- | --- |
| Document URL normalization mismatches | 0 |
| Meeting URL normalization mismatches | 0 |
| Orphaned documents | 0 |
| Orphaned extracted pages | 0 |
| Meeting identity constraint validated | TRUE |
| Fallback unique index present | PASS |
| NULL stable source ID included in fallback predicate | PASS |
| Blank stable source ID included in fallback predicate | PASS |

The meeting identity constraint `ck_meetings_identity_present`
was confirmed as validated.

The fallback unique index
`uq_meetings_city_normalized_source_url_fallback`
was confirmed to cover meetings with NULL or blank stable
source IDs and non-null normalized meeting source URLs.

### Application Compatibility

- Production source files compiled: 88
- Test source files compiled: 30
- Flyway migrations validated: 4
- New migrations applied: 2
- Migration execution time: 33 milliseconds
- Application startup time: 5.349 seconds
- JPA initialization: SUCCESS
- Reviewer authentication initialization: SUCCESS
- Application health: UP

### Distinction Between Reconciliation Environments

Michael's December 26 reconciliation involved an approved
repair of the recorded V3 checksum in his original database,
followed by application of V4.

Edward's December 28 verification started from an existing
V2 database with matching V1 and V2 migration checksums.

Both V3 and V4 were applied normally through Flyway without
requiring checksum repair.

These are separate verification activities against different
database histories and must not be treated as interchangeable.

Historical checksum discrepancies in Michael's environment
do not establish a checksum discrepancy in Edward's
integration database.

### Verification Limitations

- The migration dataset contained no item or evidence records.
  Preservation of populated item and evidence tables was not
  independently demonstrated.
- Physical PDF files were outside the scope of this migration
  verification.
- The full automated regression suite was not repeated.
- The fallback index definition was inspected, but exhaustive
  behavioral testing of its uniqueness rules was not performed.
- Existing source provenance questions remain separate from
  migration compatibility verification.

### Architecture and Migration Approval Status

The approved database architecture remains unchanged.

V3 and V4 demonstrated compatibility with the verified V2
integration dataset and are suitable for incorporation into
the consolidated application branch.

The original integration database remains at V2 and was not
upgraded during this verification.

Any upgrade of the original integration database requires
explicit approval, a verified backup and an appropriate
recovery procedure.

Coordinated team acceptance remains pending.

Additional verification details are recorded in
[API_Contract.md](../API_Contract.md) and
[README.md](../README.md).
