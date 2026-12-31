# Week 2 — Database verification

Michael verified the integrated database implementation at baseline `09fc2c7`.
The approved shared PDF content, canonical pages, meeting-specific documents and
document-based evidence relationships remain in place. V1–V4 were unchanged.

## Results

| Check | Result |
| --- | --- |
| PostgreSQL connectivity and Flyway history | PASS — PostgreSQL 17.12, V1–V4 successful |
| Flyway checksums | PASS — `-700134485`, `-149604336`, `-1749419245`, `590071189` |
| Fresh install and V2-to-V4 upgrade | PASS — Flyway validation and catalog fingerprints match |
| Schema and integrity | PASS — local and isolated column, constraint, index and URL-function fingerprints match; no orphan references or duplicate keys |
| Application startup | PASS — isolated Java 21 startup, health HTTP 200 / UP |
| Reviewer and public workflow | PASS — authenticated item and evidence creation HTTP 201, update and publication HTTP 200, public search/detail/export HTTP 200; persisted relationships checked |
| Backend regression | PASS — 319 tests, 0 failures, 0 errors, 0 skipped, including 4 Dublin fixture tests |

The read-only local inspection found 3 meetings, 3 documents, 3 content records,
11 canonical pages, 4 items and 5 evidence records. One content record is an
unverified, pending placeholder with no byte size or pages. It was left intact.
No cross-meeting references occur in these local rows; a valid cross-meeting
reference was accepted in a disposable transaction and rolled back.

## Official PDFs

| Fixture | Bytes | Pages with text | Storage / extraction |
| --- | ---: | ---: | --- |
| November 17 minutes | 188955 | 4 | available / extracted |
| December 1 agenda | 103177 | 7 | available / extracted |

Physical files and fixture files matched the manifest SHA-256 values. Ordered
page-text fingerprints in the local database matched independent extraction
from the same PDFs in isolated storage. Authenticated uploads reused the seeded
document IDs, a repeated upload reused content, and the isolated database kept
two content records and 11 pages with two physical files. Existing meeting,
document, item and evidence rows remained unchanged by the uploads.

## Evidence

| Capture | Result |
| --- | --- |
| [01](01-postgresql-connectivity.jpg) | Connection and server version |
| [02](02-flyway-history.jpg) | Successful migration history |
| [03](03-meetings-and-documents.jpg) | Meeting and document associations |
| [04](04-pdf-content-states.jpg) | Hashes, sizes and storage/extraction states |
| [05](05-page-counts.jpg) | Four and seven pages with text |
| [06](06-extracted-page-text.jpg) | Previews from all eleven pages |
| [07](07-item-evidence-relationships.jpg) | Item, evidence and document links |
| [08](08-integrity-and-history.jpg) | Catalog fingerprints and integrity checks |

These are pgAdmin result captures from read-only queries on the local project
database. The [SQL](Week_2_Database_Verification.sql) can reproduce the checks.
Database writes, migrations and HTTP workflow tests used a separate disposable
PostgreSQL cluster and temporary storage. The temporary services were stopped.

## Provenance and limits

Edward's documented historical integration database reported an incorrectly
associated Computer Basics Class Recap document, a minutes binary with different
bytes but matching extracted text, and fifteen unclassified small PDFs. Those
findings concern a different environment and were not independently rechecked
here. The two official local PDFs match their manifest and isolated extraction.
The local placeholder needs owner review. No records or files were deleted,
replaced or reassociated. Corrective action requires separate approval.
