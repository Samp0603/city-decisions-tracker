# Database refinement and verification

Historical refinement record. The integrated baseline and current results are in the [Week 2 database summary](week-2/database-evidence/Database_Summary.md).

## Scope and outcome

PASS for the database refinement and isolated verification described below. No original database records or storage files were changed. No migrations or application code were edited. The provenance decisions listed below remain open.

The work started from `origin/main` at `f2d6a66` on the separate local branch `feature/database-refinement`. The agreed baseline was `12df6d7`. The subsequent main change was Sam's README simplification. Edward's `feature/backend-refinement` at `18d61c3` was inspected and remains separate.

The original checkout and its existing local changes were preserved. The work was performed in a separate worktree. The Week 1 database summary and nine evidence screenshots, V1–V4, and the existing team documentation are present. No duplicate Week 1 evidence was added.

## SQL review and correction

Inspected the four Flyway scripts, Dublin seed, database configuration, entities, repositories and relevant persistence and upload services. V1–V4 remain unchanged. The seed is executable data setup and is not a migration.

The seed could resolve a stable meeting ID and its source URL to two different existing meetings, then attach the URL to the stable-ID row. A disposable reproduction confirmed the ambiguity. The seed now rejects that case before any updates. Existing matching URL-only meetings can still be promoted in place. The seed ran twice with identical results on a fresh disposable database, and the conflicting case failed without changing records.

## Schema and data verification

Read-only inspection of the local project database found successful Flyway entries for V1 `-700134485`, V2 `-149604336`, V3 `-1749419245` and V4 `590071189`. These entries agree with the current migration checksums. A fresh disposable database and a disposable V2-to-V4 upgrade both validated successfully.

The public column definitions, constraint definitions and validation flags, index definitions, and URL-normalization function produced identical catalog fingerprints on the local database and both disposable migration paths. No unvalidated constraints were found. The catalog comparison includes primary and foreign keys, unique and check constraints, partial indexes, column types, nullability and defaults.

The local database contained 3 meetings, 3 documents, 3 PDF content records, 11 canonical pages, 4 items and 5 evidence records. Read-only checks found no orphan documents, pages, items or evidence, duplicate document association keys, duplicate content hashes or URL normalization mismatches. There are no cross-meeting evidence rows in this local dataset. A separate disposable insert confirmed that a valid cross-meeting reference is accepted; the test transaction was rolled back.

## Dublin PDF verification

The two official fixture PDFs were uploaded through the authenticated application workflow using isolated storage and a disposable seeded database. Both uploads and page retrievals returned HTTP 200. Both uploads reused their seeded document associations. Repeating the minutes upload reused the same content. The isolated database retained two content records and 11 pages, and storage contained exactly two PDFs. Meeting, document, item and evidence records were unchanged by upload.

| Fixture | Bytes | Pages | SHA-256 |
| --- | ---: | ---: | --- |
| November 17 minutes | 188955 | 4 | `358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69` |
| December 1 agenda | 103177 | 7 | `54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a` |

Both files matched the fixture manifest and their content-addressed storage keys. Both isolated content records were `available` and `extracted`. All 11 page responses contained text.

Read-only checks of the local project's persistent storage confirmed the same sizes and SHA-256 hashes. Local documents 3 and 4 reference content records 1 and 2 respectively. Their stored page counts are 4 and 7, with nonempty text on every page. Ordered page-text fingerprints match the independently extracted isolated copies for both documents. The third local content record is an unverified, pending placeholder with no pages or byte size; no corresponding physical PDF was found. Its records were preserved.

## Document provenance

Edward's documented investigation concerns a different integration database. It found an incorrect association for document 2, whose content was a Computer Basics Class Recap project brief. The documented document 3 minutes had a different binary hash from the official fixture but matching text across all four pages. Fifteen additional small PDFs were unclassified. The cause of the binary difference and the provenance of those extra files remain unverified.

The local database inspected here has different document IDs and the two official PDFs match the manifest and isolated extracted text. Do not transfer Edward's document IDs or cleanup recommendations directly to this database. Review the local placeholder with its owner before any correction. Any change to the integration document association or unclassified files requires separate approval. No cleanup was performed.

## Regression and startup

The full backend Maven suite ran against isolated PostgreSQL 17.12 with the Dublin fixture directory configured. Result **317 tests, 0 failures, 0 errors, 0 skipped**, including the four Dublin fixture tests. Flyway validation passed on the isolated fresh and upgrade databases. Spring Boot started with Java 21 and `/actuator/health` returned HTTP 200 with status `UP`. The isolated application and PostgreSQL server were stopped after verification.

These results apply to main plus the seed correction. They do not include Edward's unmerged refinement branch.

## Verification checklist

| Requirement | Result |
| --- | --- |
| Read project instructions and design, plan, contract and README | PASS |
| Preserve original working tree and untracked files | PASS |
| Fetch and inspect main, establish separate refinement branch | PASS |
| Confirm baseline and Week 1 evidence | PASS |
| Inspect SQL, database code and configuration | PASS |
| Limit corrections to non-migration SQL | PASS |
| Preserve V1–V4 and API behavior | PASS |
| Verify PostgreSQL connectivity and live read-only history | PASS |
| Validate four migrations and checksums in isolation | PASS |
| Compare columns, keys, constraints and indexes | PASS |
| Check relationships, duplicates and orphan records | PASS |
| Verify cross-meeting evidence support | PASS |
| Verify both official PDF uploads, storage and extraction | PASS |
| Verify all 11 page texts and duplicate reuse | PASS |
| Preserve existing local document and evidence relationships | PASS |
| Review Edward's documented provenance findings | PASS |
| Independently recheck Edward's live integration records and extra files | NOT VERIFIED |
| Run persistence, Dublin fixture and full backend tests | PASS |
| Verify application startup and health | PASS |
| Prepare separate report without modifying team documentation | PASS |
| Leave changes separate for initial team review | PASS at review; subsequently committed as `663b133` |

## Changed files and outstanding work

- `backend/src/main/resources/db/seed/dublin_fixture_seed.sql` adds the split-identity preflight.
- `docs/DATABASE_REFINEMENT_REPORT.md` records the verification results.

The team must decide whether and how to correct the documented integration association, classify the additional files, and investigate the differing minutes binary. The local placeholder also needs provenance review. No new migration is indicated by the verified schema comparison. Edward's separate branch awaits team integration approval.


## Consolidation update - December 31, 2026

The database refinement and Edward's backend refinement are included in the shared integration candidate. The combined full suite now passes **319 tests in one run**, and the live API workflow passes **82 checks**. The seed preflight and repeat execution were independently verified; V1-V4 remain unchanged. Current local fixture storage passes the read-only provenance audit. The earlier findings about another computer's integration data remain historical and unverified here; no destructive data cleanup was performed. See [integration verification at commit 1df87ba](https://github.com/Samp0603/city-decisions-tracker/blob/1df87ba852c6000ba0e4ab9e2ce55cf0dbb03b79/docs/week-2/Week_2_Summary.md).
