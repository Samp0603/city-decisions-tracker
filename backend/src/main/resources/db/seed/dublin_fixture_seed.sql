BEGIN;

-- Dublin council meetings
INSERT INTO meetings (city, meeting_date, stable_source_id)
SELECT v.city, v.meeting_date, v.stable_source_id
FROM (VALUES
    ('Dublin', DATE '2026-11-17', 'DUB-CC-2026-11-17'),
    ('Dublin', DATE '2026-12-01', 'DUB-CC-2026-12-01')
) AS v(city, meeting_date, stable_source_id)
WHERE NOT EXISTS (
    SELECT 1
    FROM meetings m
    WHERE lower(m.city) = lower(v.city)
      AND m.stable_source_id = v.stable_source_id
);

-- Official source documents
INSERT INTO documents (
    meeting_id, official_url, document_type, file_hash, extraction_state
)
SELECT m.id, v.official_url, v.document_type, v.file_hash, 'pending'
FROM (VALUES
    (
        'DUB-CC-2026-11-17',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        'minutes',
        '358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69'
    ),
    (
        'DUB-CC-2026-12-01',
        'https://dublin.legistar.com/View.ashx?M=A&ID=1441203&GUID=7DE6B6CE-26D6-4871-8356-1E2CA25BBDBF',
        'agenda',
        '54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a'
    )
) AS v(stable_source_id, official_url, document_type, file_hash)
JOIN meetings m
  ON m.stable_source_id = v.stable_source_id
 AND lower(m.city) = 'dublin'
WHERE NOT EXISTS (
    SELECT 1
    FROM documents d
    WHERE d.meeting_id = m.id
      AND d.official_url = v.official_url
      AND d.document_type = v.document_type
);

-- Council items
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

-- Evidence references
INSERT INTO evidence (
    item_id, document_id, page_or_section, excerpt, source_type
)
SELECT i.id, d.id, v.page_ref, v.excerpt, v.source_type
FROM (VALUES
    (
        'DUB-CC-2026-12-01', '8.2',
        'https://dublin.legistar.com/View.ashx?M=A&ID=1441203&GUID=7DE6B6CE-26D6-4871-8356-1E2CA25BBDBF',
        '5',
        'The City Council will receive a report on how the City is preparing for the 2026-27 El Niño storm season and what residents and businesses can do to prepare. STAFF RECOMMENDATION: Receive the report.',
        'agenda'
    ),
    (
        'DUB-CC-2026-11-17', '5.2',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        '2',
        'Adopted Resolution No. 99-26 titled, "Approving the City of Dublin Emergency Operations Plan."',
        'minutes'
    ),
    (
        'DUB-CC-2026-11-17', '5.2',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        '3',
        'On a motion by Councilmember McCorriston, seconded by Councilmember Qaadri, and by unanimous roll-call vote, the City Council adopted the Consent Calendar.',
        'minutes'
    ),
    (
        'DUB-CC-2026-11-17', '8.1',
        'https://dublin.legistar.com/gateway.aspx?M=F&ID=bc838724-6916-4247-8af7-f6402464f0c0.pdf',
        '3',
        'By consensus, the City Council directed Staff to bring back a 45-day moratorium on data centers while Staff does additional research on potential zoning regulation updates.',
        'minutes'
    )
) AS v(stable_source_id, item_number, official_url, page_ref, excerpt, source_type)
JOIN meetings m
  ON m.stable_source_id = v.stable_source_id
 AND lower(m.city) = 'dublin'
JOIN items i
  ON i.meeting_id = m.id
 AND i.official_item_number = v.item_number
JOIN documents d
  ON d.meeting_id = m.id
 AND d.official_url = v.official_url
WHERE NOT EXISTS (
    SELECT 1
    FROM evidence e
    WHERE e.item_id = i.id
      AND e.document_id = d.id
      AND e.page_or_section = v.page_ref
      AND e.excerpt = v.excerpt
);

COMMIT;

-- Verification: expected 2 fixture meetings, 2 documents, 3 items and 4 evidence rows.
SELECT m.stable_source_id, m.meeting_date,
       count(DISTINCT d.id) AS document_count,
       count(DISTINCT i.id) AS item_count
FROM meetings m
LEFT JOIN documents d ON d.meeting_id = m.id
LEFT JOIN items i ON i.meeting_id = m.id
WHERE m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01')
GROUP BY m.id, m.stable_source_id, m.meeting_date
ORDER BY m.meeting_date;

SELECT m.stable_source_id, i.official_item_number, i.title,
       i.decision_status, i.publication_state, count(e.id) AS evidence_count
FROM items i
JOIN meetings m ON m.id = i.meeting_id
LEFT JOIN evidence e ON e.item_id = i.id
WHERE m.stable_source_id IN ('DUB-CC-2026-11-17', 'DUB-CC-2026-12-01')
GROUP BY m.stable_source_id, i.id, i.official_item_number, i.title,
         i.decision_status, i.publication_state
ORDER BY m.stable_source_id, i.official_item_number;
