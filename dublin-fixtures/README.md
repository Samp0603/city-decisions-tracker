# Dublin City Council fixtures

The [manifest](dublin-fixtures.json) records the two official Dublin PDFs,
source URLs, hashes, byte sizes, page counts, items and evidence references.
The manifest is descriptive data. The executable, idempotent seed is
[the Dublin seed](../backend/src/main/resources/db/seed/dublin_fixture_seed.sql).

| Fixture | Bytes | Pages |
| --- | ---: | ---: |
| November 17 minutes | 188955 | 4 |
| December 1 agenda | 103177 | 7 |

The manifest includes Winter Storm Season Preparation (not verified), the
Emergency Operations Plan (approved), and Zoning Regulations for Data Centers
(discussed). Their fixture publication state is draft.

## Using the fixtures

1. Use an authorized disposable PostgreSQL database with Flyway V1–V4 applied.
2. Run `psql -v ON_ERROR_STOP=1 -f backend/src/main/resources/db/seed/dublin_fixture_seed.sql`
   with the approved connection settings. The seed preserves existing IDs and rejects conflicting meeting
   identities. It creates content metadata in `unverified`/`pending` state.
3. Upload the PDFs from `source-pdfs/` through the authenticated application
   workflow using the manifest's meeting and document URLs. The application
   verifies storage and extracts canonical pages. A repository copy alone does
   not establish application storage availability.
4. Verify hashes, sizes, states, pages and relationships using the
   [read-only verification queries](../docs/week-2/database-evidence/Week_2_Database_Verification.sql).

The four Dublin fixture tests require `CITY_TRACKER_FIXTURE_DIR` to point to
`source-pdfs`. Use only isolated test storage and a disposable test database.
Do not run the seed against an existing project database without approval.

The manifest's historical status describes its original preparation. Publication
state and current database contents are determined by the database and
reviewer workflow. For provenance concerns, preserve existing files and consult
the [Week 2 database summary](../docs/week-2/database-evidence/Database_Summary.md).
