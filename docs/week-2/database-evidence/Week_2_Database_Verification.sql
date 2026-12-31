-- Week 2 evidence. Run each SELECT separately in pgAdmin against the local
-- project database. All queries are read-only. Do not include credentials.

-- 01: Connection
SELECT current_database() AS database, current_user AS role,
       current_setting('server_version') AS postgres_version;

-- 02: Flyway history
SELECT installed_rank, version, description, checksum, success
FROM flyway_schema_history ORDER BY installed_rank;

-- 03: Meeting and document associations
SELECT m.id AS meeting_id, m.city, m.meeting_date, m.stable_source_id,
       d.id AS document_id, d.document_type, d.pdf_content_id
FROM meetings m LEFT JOIN documents d ON d.meeting_id = m.id
ORDER BY m.id, d.id;

-- 04: Content storage and extraction metadata
SELECT id, sha256, byte_size, storage_state, extraction_state, storage_key
FROM pdf_contents ORDER BY id;

-- 05: Persisted page counts and text coverage
SELECT c.id AS content_id, c.sha256, count(p.page_number) AS pages,
       count(p.page_number) FILTER (WHERE length(btrim(p.text)) > 0) AS pages_with_text
FROM pdf_contents c LEFT JOIN pdf_content_pages p ON p.pdf_content_id = c.id
GROUP BY c.id, c.sha256 ORDER BY c.id;

-- 06: Text from every extracted page (preview, not the full text)
SELECT p.pdf_content_id, p.page_number, length(p.text) AS characters,
       left(replace(p.text, chr(10), ' '), 100) AS text_preview
FROM pdf_content_pages p ORDER BY p.pdf_content_id, p.page_number;

-- 07: Item and evidence relationships, including cross-meeting references
SELECT i.id AS item_id, i.meeting_id AS item_meeting_id, i.title,
       i.decision_status, i.publication_state, e.id AS evidence_id,
       e.document_id, d.meeting_id AS document_meeting_id, e.page_or_section
FROM items i LEFT JOIN evidence e ON e.item_id = i.id
LEFT JOIN documents d ON d.id = e.document_id ORDER BY i.id, e.id;

-- 08: History, catalog fingerprints and integrity checks
SELECT 'history' AS check_name,
       string_agg(version || ':' || checksum || ':' || success::text, ', ' ORDER BY installed_rank) AS result
FROM flyway_schema_history
UNION ALL SELECT 'columns fingerprint',
  md5(string_agg(concat_ws('|',table_name,column_name,udt_name,character_maximum_length,is_nullable,column_default), E'\n' ORDER BY table_name,ordinal_position))
FROM information_schema.columns WHERE table_schema='public'
UNION ALL SELECT 'constraints fingerprint',
  md5(string_agg(concat_ws('|',c.relname,k.conname,pg_get_constraintdef(k.oid),k.convalidated), E'\n' ORDER BY c.relname,k.conname))
FROM pg_constraint k JOIN pg_class c ON c.oid=k.conrelid
JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public'
UNION ALL SELECT 'indexes fingerprint', md5(string_agg(indexdef,E'\n' ORDER BY tablename,indexname))
FROM pg_indexes WHERE schemaname='public'
UNION ALL SELECT 'function fingerprint', md5(pg_get_functiondef('public.cdt_normalize_http_url(text)'::regprocedure))
UNION ALL SELECT 'unvalidated constraints', count(*)::text
FROM pg_constraint k JOIN pg_namespace n ON n.oid=k.connamespace
WHERE n.nspname='public' AND NOT k.convalidated
UNION ALL SELECT 'counts meetings/documents/content/pages/items/evidence',
  concat_ws('/',(SELECT count(*) FROM meetings),(SELECT count(*) FROM documents),
    (SELECT count(*) FROM pdf_contents),(SELECT count(*) FROM pdf_content_pages),
    (SELECT count(*) FROM items),(SELECT count(*) FROM evidence))
UNION ALL SELECT 'orphan documents',count(*)::text FROM documents d
LEFT JOIN meetings m ON m.id=d.meeting_id LEFT JOIN pdf_contents c ON c.id=d.pdf_content_id
WHERE m.id IS NULL OR c.id IS NULL
UNION ALL SELECT 'orphan pages',count(*)::text FROM pdf_content_pages p
LEFT JOIN pdf_contents c ON c.id=p.pdf_content_id WHERE c.id IS NULL
UNION ALL SELECT 'orphan items',count(*)::text FROM items i
LEFT JOIN meetings m ON m.id=i.meeting_id WHERE m.id IS NULL
UNION ALL SELECT 'orphan evidence',count(*)::text FROM evidence e
LEFT JOIN items i ON i.id=e.item_id LEFT JOIN documents d ON d.id=e.document_id
WHERE i.id IS NULL OR d.id IS NULL
UNION ALL SELECT 'duplicate hashes',count(*)::text FROM
  (SELECT sha256 FROM pdf_contents GROUP BY sha256 HAVING count(*)>1) x
UNION ALL SELECT 'duplicate document keys',count(*)::text FROM
  (SELECT meeting_id,normalized_official_url,document_type FROM documents
   GROUP BY meeting_id,normalized_official_url,document_type HAVING count(*)>1) x
UNION ALL SELECT 'URL key mismatches',count(*)::text FROM documents
WHERE normalized_official_url IS DISTINCT FROM cdt_normalize_http_url(official_url)
UNION ALL SELECT 'cross-meeting evidence',count(*)::text FROM evidence e
JOIN items i ON i.id=e.item_id JOIN documents d ON d.id=e.document_id
WHERE i.meeting_id<>d.meeting_id;

-- 09: Public schema constraints
SELECT conrelid::regclass AS table_name, conname, contype, convalidated
FROM pg_constraint
WHERE connamespace = 'public'::regnamespace
ORDER BY conrelid::regclass::text, conname;

-- 10: Index definitions
SELECT tablename, indexname, indexdef FROM pg_indexes
WHERE schemaname = 'public' ORDER BY tablename, indexname;
