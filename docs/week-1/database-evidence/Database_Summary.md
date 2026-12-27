# Week 1 — Database evidence

Michael implemented the PostgreSQL foundation and verified the Dublin fixture records and PDF processing in the local project database.

- Flyway V1–V4 completed and validated. The approved V3 checksum reconciliation and V4 URL normalizer correction are recorded in the project documentation.
- The authenticated upload workflow reused existing document and content IDs. The November 17 minutes stored 188955 bytes and 4 pages. The December 1 agenda stored 103177 bytes and 7 pages.
- Both files matched their SHA-256 hashes. Storage was available and extraction was complete. Existing meeting, document, item and evidence relationships were preserved.

## Screenshots

| Evidence | What it shows |
| --- | --- |
| [01](01-postgresql-database-connection.png) | Local PostgreSQL connection |
| [02](02-dublin-meeting-records.png) | Dublin meetings |
| [03](03-dublin-document-records.png) | Document and content associations |
| [04](04-dublin-items-evidence.png) | Items and evidence |
| [05](05-evidence-relationship-integrity.png) | No meeting mismatches in the current evidence rows |
| [06](06-pdf-storage-byte-size-extraction-status.png) | PDF sizes and processing states |
| [07](07-pdf-extracted-page-counts.png) | Four and seven pages with text |
| [08](08-pdf-extracted-text-evidence.png) | Persisted page text |
| [09](09-flyway-migration-verification.png) | Successful Flyway history |
