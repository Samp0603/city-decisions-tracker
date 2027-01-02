# Database V2 Architecture Review

**Status:** Historical technical review. The proposals below describe the
pre-V2 codebase and are superseded by the approved
[Database Design Decisions](DATABASE_DESIGN_DECISIONS.md) and implemented
V1–V4 migrations. Current verification is in the
[Week 2 database summary](week-2/database-evidence/Database_Summary.md).

## Scope and findings

This review covers the project instructions, database decision and implementation-plan documents, `API_Contract.md`, V1 migration, relevant Java persistence and PDF-processing code, tests, and Dublin fixture seed and manifest. It is a read-only review; no tests were run and no files or database state were changed during the review.

V1 stores PDF hash and extraction state on each meeting-specific `documents` row. `document_pages` stores extracted text by document. `evidence.document_id` points to the document association. The hash index is non-unique, allowing one hash to appear on valid associations for different meetings or official URLs. See [V1 migration](../backend/src/main/resources/db/migration/V1__create_core_schema.sql).

The Java entities mirror this layout: `Document` owns the meeting, official URL, type, hash and extraction state; `DocumentPage` belongs to a document; `Evidence` refers independently to an item and document. Repositories are basic `JpaRepository` interfaces. See [Document](../backend/src/main/java/com/citytracker/entity/Document.java), [DocumentPage](../backend/src/main/java/com/citytracker/entity/DocumentPage.java), [Evidence](../backend/src/main/java/com/citytracker/entity/Evidence.java), and [DocumentPageRepository](../backend/src/main/java/com/citytracker/repository/DocumentPageRepository.java).

Hashing, content-addressed filesystem storage and PDF extraction exist as processing services. The inspected Java source has no document controller or orchestration service connecting those operations to database persistence; extraction returns page results but does not persist them. Thus the upload and retrieval endpoints in the API contract remain proposed behavior, not implemented database flows. See [PdfStorageService](../backend/src/main/java/com/citytracker/storage/PdfStorageService.java) and [PdfTextExtractionService](../backend/src/main/java/com/citytracker/extraction/PdfTextExtractionService.java).

The public DTOs provide a useful compatibility boundary: document responses identify the association; page responses include `documentId`, extraction state, and page number/text; upload responses include the association's `documentId` and `meetingId`, extraction state, and `duplicate`. See [DocumentResponse](../backend/src/main/java/com/citytracker/dto/DocumentResponse.java), [DocumentPagesResponse](../backend/src/main/java/com/citytracker/dto/DocumentPagesResponse.java), [DocumentPageResponse](../backend/src/main/java/com/citytracker/dto/DocumentPageResponse.java), and [DocumentUploadResponse](../backend/src/main/java/com/citytracker/dto/DocumentUploadResponse.java).

## Requirements and current contract tension

### Existing requirements

- SHA-256 identifies unique PDF byte content. Identical bytes should be stored once and extracted pages reused.
- Keep separate meeting-specific document associations, including each association's existing document ID, meeting, official URL and type.
- Preserve evidence foreign keys, page retrieval through document IDs, API response structures and official-source provenance.
- Permit cross-meeting evidence references.
- Changed PDF content must not silently replace existing content or evidence. A conflicting replacement is expected to return HTTP 409, pending Edward's verification.
- Meeting source URLs and document official URLs are separate values.

### Contract tension to resolve

V1 permits an evidence row to refer to any existing item and document; it does not impose a same-meeting constraint. The API contract proposes same-meeting filtering and enforcement, but also says the rule requires confirmation against project requirements. The project instructions and V2 requirements permit cross-meeting references. The current frontend filters evidence documents by the selected meeting and rejects a cross-meeting selection. This is an integration mismatch, not a reason to add a database restriction. See [V1 evidence constraints](../backend/src/main/resources/db/migration/V1__create_core_schema.sql), [API evidence consistency](../API_Contract.md), and [review.js](../frontend/js/review.js).

## Relationship model

**New design proposal:** separate source association from immutable content. Evidence should continue to point to the document association, not directly to shared content. The association preserves which official URL and meeting support a citation; a content row alone cannot identify the source used.

```mermaid
erDiagram
    MEETINGS ||--o{ DOCUMENTS : has
    PDF_CONTENTS ||--o{ DOCUMENTS : backs
    PDF_CONTENTS ||--o{ PDF_CONTENT_PAGES : extracts
    ITEMS ||--o{ EVIDENCE : supports
    DOCUMENTS ||--o{ EVIDENCE : cites

    DOCUMENTS {
      bigint id PK
      bigint meeting_id FK
      string official_url
      string document_type
      bigint pdf_content_id FK
    }

    PDF_CONTENTS {
      bigint id PK
      string sha256 UK
      string storage_key
      bigint byte_size
      string extraction_state
    }

    PDF_CONTENT_PAGES {
      bigint pdf_content_id PK,FK
      int page_number PK
      text text
    }

    EVIDENCE {
      bigint id PK
      bigint item_id FK
      bigint document_id FK
      string page_or_section
      text excerpt
    }
```

Example: documents 41 and 72 can have different meeting IDs, official URLs and types while both referencing content 9. Evidence for an item at meeting A can refer to document 72 at meeting B. Document 72 remains the evidence foreign key and its official URL remains unambiguous. Page retrieval for either document resolves through its content ID.

## Database design alternatives

| Design | Advantages | Disadvantages and migration risks |
| --- | --- | --- |
| **A. Shared content and canonical shared pages.** Add `pdf_contents`; add `pdf_content_id` to existing documents; persist page text once in `pdf_content_pages`, uniquely keyed by content and page number. Resolve page retrieval by joining the requested document to its content. | Satisfies shared bytes and shared page storage. Preserves document IDs, meeting associations, official URLs, evidence FKs, and page retrieval by document ID. The response can echo the requested document ID while returning shared page text. Current page response does not include a page-row ID. | Requires page persistence and retrieval query changes. Existing page rows must be reconciled by hash/page number. Update the API contract's table description to distinguish the logical document-to-pages relationship from physical content-page storage. |
| **B. Shared content, copied page text per document.** Add `pdf_contents` and link documents to it, but retain `document_pages(document_id, page_number, text)` and copy page text for each association. | Smallest change to page entities and existing document-based queries. Keeps existing page-row IDs and can reuse one extraction result before copying it. | Duplicates page text in PostgreSQL, permits copies to drift, and does not make the persisted extracted pages shared. It is only acceptable if “reuse extracted pages” means reuse the computation and duplicated copies are explicitly acceptable. |
| **C. Shared canonical pages plus per-document compatibility mapping.** Store text in `pdf_content_pages`, while retaining each `document_pages` row as a mapping with its existing ID, document ID and page number to the canonical content page. | Shares page text and can preserve old internal page-row identifiers and direct document-page associations for legacy consumers. | Adds mapping rows, joins and constraints. The schema must enforce that each mapping references a page from the same content as its document. The current page response does not expose page-row IDs, so the extra compatibility layer may not justify its cost. |

### Recommendation

**Existing requirement:** preserve association IDs, evidence references, document-ID page retrieval and API responses.

**New design proposal:** use Design A as the V2 end state. If Michael identifies a consumer that relies on `document_pages.id`, use Design C as a migration bridge and retain it only for the period that consumer needs. The current `DocumentPageResponse` contains page number and text, not a page ID; therefore preserving public page retrieval does not require preserving an internal page-row ID.

For Design A, page lookup can follow this pattern:

```sql
SELECT p.page_number, p.text
FROM documents d
JOIN pdf_content_pages p
  ON p.pdf_content_id = d.pdf_content_id
WHERE d.id = :document_id
ORDER BY p.page_number;
```

The handler returns the requested `document_id`, the content's extraction state, and the ordered pages. It should not expose `pdf_content_id` or storage keys. The concrete `DocumentResponse` omits `fileHash`; its serialization tests also assert that internal storage information is not exposed. Preserve that behavior unless a separately approved API change says otherwise. See [DocumentPageResponse](../backend/src/main/java/com/citytracker/dto/DocumentPageResponse.java) and [DocumentResponseSerializationTest](../backend/src/test/java/com/citytracker/dto/DocumentResponseSerializationTest.java).

## Extraction-state ownership

**Existing requirement:** identical content reuses extracted pages; the API state values are `pending`, `extracted` and `manual_required`. V1 currently puts `extraction_state` on `documents`. The extraction service returns a result but does not persist it. See [V1 migration](../backend/src/main/resources/db/migration/V1__create_core_schema.sql) and [ExtractionState](../backend/src/main/java/com/citytracker/enums/ExtractionState.java).

**New design proposal:** make extraction state and extracted pages properties of `pdf_contents`. For identical bytes, associations should not independently report inconsistent extraction results. Document endpoints can expose the shared state after resolving the document's content.

Track operational metadata such as extraction timestamp and extractor/version. Keep transient storage or processing failures distinguishable internally from a completed “manual evidence required” result. Otherwise, a temporary missing file or parser failure could mark shared content as permanently requiring manual review.

During migration, do not silently select one state when documents with the same hash have different states or page text. Inventory pages and states by hash. Where they disagree, verify against stored bytes or re-extract with a known parser version before selecting canonical pages.

## Duplicate upload and concurrency behavior

**Existing requirements:** identical PDFs reuse content while valid meeting and URL associations remain distinct. The API contract describes `duplicate` as matching content, not necessarily returning the same document row. Its proposed statuses are HTTP 200 for an existing association and HTTP 201 for a new association using existing content; these details remain unfinalized. See [API duplicate handling](../API_Contract.md).

**New design proposal:** identify an association using an approved key, likely meeting ID, conservatively normalized official URL and document type. Preserve the submitted URL in `documents.official_url`. Michael must approve normalization and the uniqueness key; V1 defines neither.

| Upload case | Proposed behavior |
| --- | --- |
| Same association key, same hash | Return the existing document ID and meeting ID; report duplicate content. |
| New association key, existing hash | Create a new document ID with its own meeting and official URL; point to the existing content and reuse its pages and extraction. |
| Same association key, different hash | Return HTTP 409 under the current project expectation; leave the existing association and evidence unchanged. |
| Different association key, different hash | Create a separate content row and document association. |

HTTP 409 is an expected project behavior pending verification with Edward; the API contract does not yet define the document-replacement conflict response.

**New design proposal for concurrency:** enforce uniqueness in PostgreSQL rather than relying on check-then-insert application code:

- Unique normalized SHA-256 in `pdf_contents`.
- Unique approved association key in `documents`.
- On a content insert conflict, select and reuse the winning content row.
- On an association insert conflict, re-read and compare hashes. Return the existing association for the same hash; return 409 for different content.
- Never use an upsert that changes the association's `pdf_content_id` on a hash conflict.

The storage test covers concurrent filesystem writes and expects one physical file; it does not cover concurrent database content or association creation. See [PdfStorageServiceTest](../backend/src/test/java/com/citytracker/storage/PdfStorageServiceTest.java).

## Filesystem and database consistency

**Existing fact:** `PdfStorageService` uses a hash-derived path, a temporary file, and a no-overwrite publish operation. Reuse checks regular-file status and size, but do not re-hash an existing file to detect same-size corruption. See [PdfStorageService](../backend/src/main/java/com/citytracker/storage/PdfStorageService.java).

**New design proposal:** treat PostgreSQL and filesystem storage as separate resources; do not assume one transaction can make both atomic.

1. Validate the upload and calculate its hash.
2. Check the association key where possible. If the same association already has the same hash, return its duplicate result; if it has different content, reject before writing where that check is conclusive.
3. Store content using atomic put-if-absent semantics and verify the stored bytes against hash and size.
4. In a database transaction, insert or resolve the unique content row, then insert the distinct document association.
5. Persist extracted pages as one content-level result and update the content extraction state.
6. If the database transaction fails after the file write, leave the immutable file for delayed orphan reconciliation. Do not delete immediately because a concurrent request may reference it.

The preliminary association check cannot replace database uniqueness because requests may race. Define recovery for orphan and missing/corrupt files. Deleting a document association must not cascade-delete content or pages while another association references them; content cleanup should require no remaining document references.

## Cross-meeting evidence and API compatibility

**Existing requirement:** cross-meeting evidence references are permitted. Keep `evidence.document_id → documents.id`; avoid adding a database same-meeting constraint. This retains source provenance where the cited document belongs to a different meeting.

**New design proposal:** reconcile the API contract and frontend with this requirement. The frontend may keep same-meeting documents as the default selection, but should permit an explicitly chosen cross-meeting source. Backend validation should verify that item and document exist and that the reviewer may use them, without rejecting solely because their meeting IDs differ. Coordinate the behavior with Sam and Edward. See [API evidence consistency](../API_Contract.md) and [review.js](../frontend/js/review.js).

Preserve the current response structure:

- Document responses continue to describe the meeting-specific association.
- Upload responses return that association's document and meeting IDs; `duplicate` indicates content reuse.
- Page responses return the requested document ID, shared extraction state and ordered page number/text pairs.
- Evidence responses keep the document ID and official URL resolved through the association.

The API contract's document model table lists `fileHash`, while the concrete `DocumentResponse` omits it. V2 should preserve the concrete DTO and avoid exposing content IDs, storage keys or other internal content metadata without an approved API change. See [DocumentResponse](../backend/src/main/java/com/citytracker/dto/DocumentResponse.java) and [API document model](../API_Contract.md).

## Migration and fixture risks

**New design proposal:** use an additive, forward-only migration and backfill before enforcing final constraints:

1. Inventory duplicate hashes, association-key collisions, page rows and extraction states in an authorized database snapshot.
2. Verify physical files and their hashes; a database hash alone does not prove that a file exists or matches.
3. Create one `pdf_contents` row per normalized SHA-256.
4. Add and backfill `documents.pdf_content_id` without replacing document rows or IDs. Leave `evidence.document_id` unchanged.
5. Reconcile page text and states for documents sharing a hash; populate canonical pages only after conflicts are resolved.
6. Verify row counts, document-to-content mapping, evidence references, page retrieval by document ID and unchanged response JSON.
7. Add final not-null and uniqueness constraints only after conflict review. Retain legacy columns during a defined compatibility window if needed.

Risks include uppercase/lowercase hash normalization, existing duplicate association keys, inconsistent page text or extraction state for equal hashes, and external use of page-row IDs. The current page response has no page ID, but the API contract's data model table does describe one. Confirm whether a consumer relies on it before dropping or remapping page IDs.

The Dublin seed inserts `file_hash` and `extraction_state` directly on documents, with both fixture states set to `pending`. It describes two meetings, two documents, three items and four evidence rows; V2 seed data will need a reviewed content-first mapping. Its evidence joins documents through the same meeting, so it does not demonstrate cross-meeting references. The manifest has separate meeting URLs and document official URLs, but V1's meetings table and seed do not persist those meeting URLs. See [Dublin fixture seed](../backend/src/main/resources/db/seed/dublin_fixture_seed.sql) and [fixture manifest](../dublin-fixtures/dublin-fixtures.json).

The Dublin integration tests verify fixture hashes, sizes, extraction page counts and physical reuse in temporary storage; they do not test V2 database relationships or seed integration. The JPA integration test verifies basic meeting/document/evidence/page persistence, not shared content or cross-meeting evidence. See [DublinFixtureIntegrationTest](../backend/src/test/java/com/citytracker/integration/DublinFixtureIntegrationTest.java) and [JpaPersistenceIntegrationTest](../backend/src/test/java/com/citytracker/repository/JpaPersistenceIntegrationTest.java).

## Recommendation summary

- **Existing requirement:** preserve each meeting-specific association and its ID; keep evidence pointed at that association; permit cross-meeting evidence references.
- **Existing requirement:** share identical PDF bytes and reuse extracted pages without changing page retrieval by document ID or response structure.
- **New design proposal:** add immutable `pdf_contents` keyed by unique normalized SHA-256 and reference it from existing `documents` rows.
- **New design proposal:** store extracted pages once in `pdf_content_pages`; resolve them through the requested document's content FK. Keep a temporary page mapping only if a confirmed consumer requires legacy page-row IDs.
- **New design proposal:** make extraction state content-owned and expose it through document responses; track parser version and distinguish transient storage/processing failures internally.
- **New design proposal:** enforce content and association uniqueness in the database, re-read on conflict, and return HTTP 409 for changed bytes at an existing association.
- **New design proposal:** write immutable filesystem content before committing references, verify stored bytes, and reconcile orphan files after a retention period.
- **Existing requirement needing integration correction:** cross-meeting evidence must remain possible; revise the same-meeting API/frontend restriction before treating that contract section as final.

This model separates source provenance from content reuse while preserving identifiers and foreign keys relied on by callers. Association normalization, state transitions, page-ID compatibility, migration conflict resolution and cross-meeting UI behavior remain decisions for Michael's review.
