BEGIN;

-- Dublin council meetings. Stable source IDs are the primary identities;
-- meeting source URLs remain separate from document official URLs.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (VALUES
            ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
            ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
        ) AS v(stable_source_id, meeting_source_url)
        WHERE (SELECT count(*)
               FROM meetings m
               WHERE lower(m.city) = 'dublin'
                 AND m.normalized_meeting_source_url =
                     cdt_normalize_http_url(v.meeting_source_url)) > 1
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: a meeting source URL resolves to multiple existing meetings';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM meetings m
        JOIN (VALUES
            ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
            ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
        ) AS v(stable_source_id, meeting_source_url)
          ON lower(m.city) = 'dublin'
         AND m.normalized_meeting_source_url = cdt_normalize_http_url(v.meeting_source_url)
        WHERE m.stable_source_id IS NOT NULL
          AND btrim(m.stable_source_id) <> ''
          AND m.stable_source_id <> v.stable_source_id
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: a meeting source URL belongs to a different stable meeting identity';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM meetings m
        JOIN (VALUES
            ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
            ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
        ) AS v(stable_source_id, meeting_source_url)
          ON lower(m.city) = 'dublin'
         AND m.stable_source_id = v.stable_source_id
        WHERE m.normalized_meeting_source_url IS NOT NULL
          AND m.normalized_meeting_source_url <>
              cdt_normalize_http_url(v.meeting_source_url)
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: an existing stable meeting identity has a conflicting meeting source URL';
    END IF;

    -- A stable ID and a URL may each resolve to a different existing row.
    -- Do not attach the URL to the stable-ID row in that case.
    IF EXISTS (
        SELECT 1
        FROM (VALUES
            ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
            ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
        ) AS v(stable_source_id, meeting_source_url)
        JOIN meetings stable_match
          ON lower(stable_match.city) = 'dublin'
         AND stable_match.stable_source_id = v.stable_source_id
        JOIN meetings url_match
          ON lower(url_match.city) = 'dublin'
         AND url_match.normalized_meeting_source_url =
             cdt_normalize_http_url(v.meeting_source_url)
        WHERE stable_match.id <> url_match.id
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: stable ID and source URL resolve to different meetings';
    END IF;
END;
$$;

-- Promote a matching URL-only meeting to its stable ID in place so existing
-- meeting IDs, item links and evidence-related associations remain intact.
UPDATE meetings m
SET stable_source_id = v.stable_source_id,
    meeting_source_url = coalesce(m.meeting_source_url, v.meeting_source_url),
    normalized_meeting_source_url = cdt_normalize_http_url(v.meeting_source_url)
FROM (VALUES
    ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
    ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
) AS v(stable_source_id, meeting_source_url)
WHERE lower(m.city) = 'dublin'
  AND m.normalized_meeting_source_url = cdt_normalize_http_url(v.meeting_source_url)
  AND (m.stable_source_id IS NULL OR btrim(m.stable_source_id) = '')
  AND NOT EXISTS (
      SELECT 1 FROM meetings stable_match
      WHERE lower(stable_match.city) = 'dublin'
        AND stable_match.stable_source_id = v.stable_source_id
  );

-- Retain existing stable meeting IDs and original source URLs while filling
-- URL metadata when it is absent.
UPDATE meetings m
SET meeting_source_url = v.meeting_source_url,
    normalized_meeting_source_url = cdt_normalize_http_url(v.meeting_source_url)
FROM (VALUES
    ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
    ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
) AS v(stable_source_id, meeting_source_url)
WHERE lower(m.city) = 'dublin'
  AND m.stable_source_id = v.stable_source_id
  AND m.meeting_source_url IS NULL;

-- Insert only when neither the approved primary nor fallback identity exists.
INSERT INTO meetings (
    city, meeting_date, stable_source_id,
    meeting_source_url, normalized_meeting_source_url
)
SELECT v.city, v.meeting_date, v.stable_source_id,
       v.meeting_source_url, cdt_normalize_http_url(v.meeting_source_url)
FROM (VALUES
    ('Dublin', DATE '2026-11-17', 'DUB-CC-2026-11-17',
     'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
    ('Dublin', DATE '2026-12-01', 'DUB-CC-2026-12-01',
     'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
) AS v(city, meeting_date, stable_source_id, meeting_source_url)
WHERE NOT EXISTS (
    SELECT 1
    FROM meetings m
    WHERE lower(m.city) = lower(v.city)
      AND (m.stable_source_id = v.stable_source_id
           OR m.normalized_meeting_source_url =
              cdt_normalize_http_url(v.meeting_source_url))
);

-- One shared content row per verified fixture PDF. 'unverified' and
-- 'pending' are deliberate: the seed does not assert the bytes are present
-- in application storage or that extraction has run.
INSERT INTO pdf_contents (
    sha256, byte_size, storage_key, storage_state, extraction_state
)
VALUES
    (
        '358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69',
        188955,
        'pdfs/35/358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69.pdf',
        'unverified', 'pending'
    ),
    (
        '54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a',
        103177,
        'pdfs/54/54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a.pdf',
        'unverified', 'pending'
    )
ON CONFLICT (sha256) DO NOTHING;

-- Do not silently accept a content row with metadata that disagrees with the
-- verified fixture manifest. Existing lifecycle states are intentionally not
-- overwritten by this idempotent seed.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (VALUES
            ('358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69', 188955::BIGINT,
             'pdfs/35/358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69.pdf'),
            ('54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a', 103177::BIGINT,
             'pdfs/54/54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a.pdf')
        ) AS v(sha256, byte_size, storage_key)
        LEFT JOIN pdf_contents pc ON pc.sha256 = v.sha256
        WHERE pc.id IS NULL
           OR pc.byte_size IS DISTINCT FROM v.byte_size
           OR pc.storage_key IS DISTINCT FROM v.storage_key
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: PDF content metadata does not match the verified fixture manifest';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM meetings m
        JOIN (VALUES
            ('DUB-CC-2026-11-17', 'https://www.dublin.ca.gov/m/calendar/event/detail/7886'),
            ('DUB-CC-2026-12-01', 'https://www.dublin.ca.gov/m/calendar/event/detail/7876')
        ) AS v(stable_source_id, meeting_source_url)
          ON lower(m.city) = 'dublin'
         AND m.stable_source_id = v.stable_source_id
        WHERE m.meeting_source_url IS NULL
           OR cdt_normalize_http_url(m.meeting_source_url)
              <> cdt_normalize_http_url(v.meeting_source_url)
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: meeting identity resolution failed';
    END IF;
END;
$$;

-- Meeting-specific document associations point to shared PDF content. Keep
-- the original official URLs and do not populate the legacy V1 hash/state
-- columns on documents.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (VALUES
            ('DUB-CC-2026-11-17',
             'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
             'minutes', '358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69'),
            ('DUB-CC-2026-12-01',
             'https://dublin.legistar.com/View.ashx?M=A&ID=1441203&GUID=7DE6B6CE-26D6-4871-8356-1E2CA25BBDBF',
             'agenda', '54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a')
        ) AS v(stable_source_id, official_url, document_type, sha256)
        JOIN meetings m
          ON lower(m.city) = 'dublin'
         AND m.stable_source_id = v.stable_source_id
        JOIN documents d
          ON d.meeting_id = m.id
         AND d.normalized_official_url = cdt_normalize_http_url(v.official_url)
         AND d.document_type = v.document_type
        JOIN pdf_contents pc ON pc.id = d.pdf_content_id
        WHERE pc.sha256 <> v.sha256
    ) THEN
        RAISE EXCEPTION 'Dublin fixture seed: an existing document association points to different PDF content';
    END IF;
END;
$$;

INSERT INTO documents (
    meeting_id, official_url, normalized_official_url,
    document_type, pdf_content_id
)
SELECT m.id, v.official_url, cdt_normalize_http_url(v.official_url),
       v.document_type, pc.id
FROM (VALUES
    ('DUB-CC-2026-11-17',
     'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
     'minutes', '358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69'),
    ('DUB-CC-2026-12-01',
     'https://dublin.legistar.com/View.ashx?M=A&ID=1441203&GUID=7DE6B6CE-26D6-4871-8356-1E2CA25BBDBF',
     'agenda', '54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a')
) AS v(stable_source_id, official_url, document_type, sha256)
JOIN meetings m
  ON m.stable_source_id = v.stable_source_id
 AND lower(m.city) = 'dublin'
JOIN pdf_contents pc ON pc.sha256 = v.sha256
WHERE NOT EXISTS (
    SELECT 1
    FROM documents d
    WHERE d.meeting_id = m.id
      AND d.normalized_official_url = cdt_normalize_http_url(v.official_url)
      AND d.document_type = v.document_type
);

-- Council items; conflict handling preserves existing item IDs and values.
INSERT INTO items (
    meeting_id, official_item_number, title, topic,
    decision_status, publication_state, resident_guidance_url
)
SELECT m.id, v.item_number, v.title, v.topic, v.status, 'draft', v.guidance_url
FROM (VALUES
    ('DUB-CC-2026-12-01', '8.2', 'Winter Storm Season Preparation',
     'Emergency Preparedness', 'not_verified', 'https://dublin.ca.gov/1597'),
    ('DUB-CC-2026-11-17', '5.2', 'Approval of City of Dublin Emergency Operations Plan',
     'Emergency Management', 'approved', NULL),
    ('DUB-CC-2026-11-17', '8.1', 'Zoning Regulations for Data Centers',
     'Land Use and Zoning', 'discussed', NULL)
) AS v(stable_source_id, item_number, title, topic, status, guidance_url)
JOIN meetings m
  ON m.stable_source_id = v.stable_source_id
 AND lower(m.city) = 'dublin'
ON CONFLICT (meeting_id, official_item_number) DO NOTHING;

-- Evidence remains attached to the meeting-specific document association.
INSERT INTO evidence (
    item_id, document_id, page_or_section, excerpt, source_type
)
SELECT i.id, d.id, v.page_ref, v.excerpt, v.document_type
FROM (VALUES
    (
        'DUB-CC-2026-12-01', '8.2',
        'https://dublin.legistar.com/View.ashx?M=A&ID=1441203&GUID=7DE6B6CE-26D6-4871-8356-1E2CA25BBDBF',
        'agenda', '5',
        'The City Council will receive a report on how the City is preparing for the 2026-27 El Niño storm season and what residents and businesses can do to prepare. STAFF RECOMMENDATION: Receive the report.'
    ),
    (
        'DUB-CC-2026-11-17', '5.2',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        'minutes', '2',
        'Adopted Resolution No. 99-26 titled, "Approving the City of Dublin Emergency Operations Plan."'
    ),
    (
        'DUB-CC-2026-11-17', '5.2',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        'minutes', '3',
        'On a motion by Councilmember McCorriston, seconded by Councilmember Qaadri, and by unanimous roll-call vote, the City Council adopted the Consent Calendar.'
    ),
    (
        'DUB-CC-2026-11-17', '8.1',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        'minutes', '3',
        'By consensus, the City Council directed Staff to bring back a 45-day moratorium on data centers while Staff does additional research on potential zoning regulation updates.'
    )
) AS v(stable_source_id, item_number, official_url, document_type,
       page_ref, excerpt)
JOIN meetings m
  ON m.stable_source_id = v.stable_source_id
 AND lower(m.city) = 'dublin'
JOIN items i
  ON i.meeting_id = m.id
 AND i.official_item_number = v.item_number
JOIN documents d
  ON d.meeting_id = m.id
 AND d.normalized_official_url = cdt_normalize_http_url(v.official_url)
 AND d.document_type = v.document_type
WHERE NOT EXISTS (
    SELECT 1
    FROM evidence e
    WHERE e.item_id = i.id
      AND e.document_id = d.id
      AND e.page_or_section = v.page_ref
      AND e.excerpt = v.excerpt
      AND e.source_type = v.document_type
);

COMMIT;

-- Verification: expected 2 meetings, 2 documents/content records, 3 items,
-- and 4 evidence rows. No extracted pages are seeded before PDF processing.
SELECT m.stable_source_id, m.meeting_date, m.meeting_source_url,
       count(DISTINCT d.id) AS document_count,
       count(DISTINCT i.id) AS item_count
FROM meetings m
LEFT JOIN documents d ON d.meeting_id = m.id
LEFT JOIN items i ON i.meeting_id = m.id
WHERE lower(m.city) = 'dublin'
  AND m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01')
GROUP BY m.id, m.stable_source_id, m.meeting_date, m.meeting_source_url
ORDER BY m.meeting_date;

SELECT m.stable_source_id, d.id AS document_id, d.official_url,
       d.document_type, pc.sha256, pc.byte_size, pc.storage_key,
       pc.storage_state, pc.extraction_state,
       count(DISTINCT p.page_number) AS extracted_page_count
FROM documents d
JOIN meetings m ON m.id = d.meeting_id
JOIN pdf_contents pc ON pc.id = d.pdf_content_id
LEFT JOIN pdf_content_pages p ON p.pdf_content_id = pc.id
WHERE lower(m.city) = 'dublin'
  AND m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01')
GROUP BY m.stable_source_id, d.id, d.official_url, d.document_type,
         pc.sha256, pc.byte_size, pc.storage_key,
         pc.storage_state, pc.extraction_state
ORDER BY m.stable_source_id;

SELECT m.stable_source_id, i.official_item_number, i.title,
       i.decision_status, i.publication_state,
       count(e.id) AS evidence_count
FROM items i
JOIN meetings m ON m.id = i.meeting_id
LEFT JOIN evidence e ON e.item_id = i.id
WHERE lower(m.city) = 'dublin'
  AND m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01')
GROUP BY m.stable_source_id, i.id, i.official_item_number, i.title,
         i.decision_status, i.publication_state
ORDER BY m.stable_source_id, i.official_item_number;

SELECT count(*) AS fixture_evidence_count
FROM evidence e
JOIN items i ON i.id = e.item_id
JOIN meetings m ON m.id = i.meeting_id
WHERE lower(m.city) = 'dublin'
  AND m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01');
