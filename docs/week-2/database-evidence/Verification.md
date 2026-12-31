# Database verification - Michael / database

The acceptance database was created separately for this run. Existing demo and original local records were preserved.

- Two official document associations, two stored PDF contents and eleven extracted pages verified.
- Minutes: 188,955 bytes, 4 pages, SHA-256 `358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69`.
- Agenda: 103,177 bytes, 7 pages, SHA-256 `54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a`.
- Physical files, database metadata, canonical fixture hashes and nonempty extracted text all agree. [Acceptance audit](Acceptance_Provenance.txt).
- The two official fixtures also pass read-only checks in the existing local demo and original local database. [Demo audit](Existing_Demo_Provenance.txt), [original local audit](Original_Local_Provenance.txt).
- Seed executed twice after upload and publication. Full-record fingerprints for meetings, documents, PDF contents, items and evidence stayed unchanged. [Result](Seed_Verification.txt).
- The actual seed preflight was also run against temporary matching, URL-only and split-identity cases. Matching and URL-only identities were accepted; split identities raised the expected exception. Temporary tables and transactions were rolled back.

## Check another installation

From the repository root in PowerShell, configure the same `CITY_TRACKER_DB_URL`, `CITY_TRACKER_DB_USERNAME`, `CITY_TRACKER_DB_PASSWORD` and `CITY_TRACKER_STORAGE_DIR` used by that backend, then run:

```powershell
.\scripts\Verify-Dublin-Provenance.ps1
```

`psql` must be on PATH, or pass `-Psql "C:\Program Files\PostgreSQL\17\bin\psql.exe"`. The script reads records and files without changing them. A `REVIEW` result means inspect the official source and existing evidence before correcting the association; do not replace content or delete files based only on a document number from another database.

Edward's historical integration data and extra PDFs were not accessible for this run. Their classification and any correction remain unverified. The local PASS results do not remove that limitation.
