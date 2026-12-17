# Project Instructions

## Ownership and scope

- Michael owns database design and implementation. Edward owns backend document processing and APIs. Sam owns frontend integration.
- Before every significant implementation task, read `docs/DATABASE_DESIGN_DECISIONS.md` and `docs/IMPLEMENTATION_PLAN.md`; follow their current approval status and recorded decisions.
- Coordinate cross-layer changes with the relevant owner. Database proposals remain proposals until Michael approves them.
- Do not change application code, existing migrations, fixture data, or a database unless the user explicitly authorizes that work.

## Architecture protection

- PDF SHA-256 identifies content. Store identical bytes once and reuse their stored content and extraction when available.
- Keep meeting-specific document associations distinct from shared PDF content. Preserve each association's meeting, official URL, type, and existing API document ID.
- Meeting source URLs and document official URLs are different fields and must remain separate.
- Content-addressed storage must not replace bytes at an existing hash path. New content is a new immutable content record; never silently replace evidence.
- Evidence may reference a document associated with another meeting. Do not add same-meeting restrictions without an explicit product decision.
- Preserve the established REST fields, identifier meanings, and response structure. Review API_Contract.md and frontend callers before changing them.
- A conflicting replacement of an existing document association is expected to return HTTP 409, pending verification with Edward and approval of the final behavior.

## Migration safety

- Use forward-only Flyway migrations. Never edit an applied migration or use Hibernate schema mutation in production.
- Before adding uniqueness or foreign-key constraints, inspect existing data for duplicates, nulls, invalid hashes, orphaned rows, and conflicting associations.
- Plan rollback/recovery and preserve document, item, evidence, and page identifiers wherever the API exposes them.
- Move existing document hashes into shared content records without deleting associations. Preserve page text and links to evidence.
- Do not run migrations, seed SQL, or database-writing integration tests without explicit authorization and a known disposable database.
- Review migration SQL with Michael before implementation.

## Testing and integration

- Run targeted unit tests for changed behavior, then the full backend suite when its database configuration is safe and available.
- Dublin fixture integration tests require `CITY_TRACKER_FIXTURE_DIR`; report them as skipped when the variable is absent.
- Verify PDF hashes, sizes, page counts, extraction state, and API serialization against the fixture manifest.
- Coordinate endpoint status/body changes with Edward and frontend callers with Sam. Confirm duplicate response semantics and the 409 conflict path across all three layers.
- Do not claim fixture PDFs are deployed into application storage merely because copies exist under `dublin-fixtures/source-pdfs/`.

## Branch safety and approvals

- Inspect `git status` before work and preserve unrelated user changes.
- `git diff --check` does not inspect untracked files unless staged. Check untracked files separately before reporting whitespace verification.
- Do not fetch, switch branches, merge, rebase, reset, or push without explicit authorization. Compare only locally available refs when remote updates are not approved.
- Do not commit unless requested.
- Treat proposed architecture as unapproved until Michael's review. Stop before application implementation when awaiting that approval.
