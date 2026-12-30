-- Database V2 expand/backfill migration.
-- V1 is intentionally left unchanged. Ambiguous historical data aborts this
-- migration rather than being silently merged or overwritten.

CREATE FUNCTION cdt_normalize_http_url(input_url TEXT)
RETURNS TEXT
LANGUAGE plpgsql
IMMUTABLE
STRICT
AS $$
DECLARE
    cleaned TEXT := btrim(input_url);
    parts TEXT[];
    scheme TEXT;
    authority TEXT;
    suffix TEXT;
    host TEXT;
    port_text TEXT := NULL;
    remainder TEXT;
BEGIN
    IF cleaned = '' OR cleaned ~ '[[:space:]]' THEN
        RAISE EXCEPTION 'URL is blank or contains unescaped whitespace';
    END IF;

    parts := regexp_match(cleaned, '^([A-Za-z][A-Za-z0-9+.-]*)://([^/?#]+)(.*)$');
    IF parts IS NULL THEN
        RAISE EXCEPTION 'URL must be absolute and include a hostname: %', input_url;
    END IF;

    scheme := lower(parts[1]);
    authority := parts[2];
    suffix := parts[3];
    IF scheme NOT IN ('http', 'https') THEN
        RAISE EXCEPTION 'Only HTTP and HTTPS URLs are supported: %', input_url;
    END IF;
    IF authority LIKE '%@%' THEN
        RAISE EXCEPTION 'URL user-info credentials are not allowed: %', input_url;
    END IF;

    IF left(authority, 1) = '[' THEN
        IF position(']' IN authority) = 0 THEN
            RAISE EXCEPTION 'Invalid bracketed URL hostname: %', input_url;
        END IF;
        host := substring(authority FROM 1 FOR position(']' IN authority));
        remainder := substring(authority FROM position(']' IN authority) + 1);
        IF remainder <> '' THEN
            IF remainder !~ '^:[0-9]+$' THEN
                RAISE EXCEPTION 'Invalid URL port: %', input_url;
            END IF;
            port_text := substring(remainder FROM 2);
        END IF;
        -- Preserve a potentially case-sensitive IPv6 zone identifier.
        IF position('%25' IN host) > 0 THEN
            host := lower(substring(host FROM 1 FOR position('%25' IN host) - 1))
                    || substring(host FROM position('%25' IN host));
        ELSE
            host := lower(host);
        END IF;
    ELSE
        IF authority ~ ':[^:]*$' THEN
            IF authority !~ '^.+:[0-9]+$' THEN
                RAISE EXCEPTION 'Invalid URL hostname or port: %', input_url;
            END IF;
            host := substring(authority FROM 1 FOR length(authority) - length(substring(authority FROM ':[0-9]+$')));
            port_text := substring(authority FROM '([0-9]+)$');
        ELSE
            host := authority;
        END IF;
        IF host = '' OR host ~ '[:/@]' THEN
            RAISE EXCEPTION 'Invalid URL hostname: %', input_url;
        END IF;
        host := lower(host);
    END IF;

    IF host IN ('[]', '.') THEN
        RAISE EXCEPTION 'URL hostname is required: %', input_url;
    END IF;
    IF port_text IS NOT NULL AND
       (length(port_text) > 5 OR port_text::INTEGER < 1 OR port_text::INTEGER > 65535) THEN
        RAISE EXCEPTION 'URL port is outside the supported range: %', input_url;
    END IF;
    IF port_text IS NOT NULL AND
       ((scheme = 'http' AND port_text::INTEGER = 80) OR
        (scheme = 'https' AND port_text::INTEGER = 443)) THEN
        port_text := NULL;
    END IF;

    RETURN scheme || '://' || host ||
           CASE WHEN port_text IS NULL THEN '' ELSE ':' || port_text END ||
           suffix;
END;
$$;

ALTER TABLE meetings
    ADD COLUMN meeting_source_url TEXT,
    ADD COLUMN normalized_meeting_source_url TEXT;

ALTER TABLE documents
    ADD COLUMN normalized_official_url VARCHAR(2048);

ALTER TABLE meetings
    ADD CONSTRAINT ck_meetings_identity_present
        CHECK (
            (stable_source_id IS NOT NULL AND btrim(stable_source_id) <> '')
            OR normalized_meeting_source_url IS NOT NULL
        ) NOT VALID;

UPDATE documents
SET normalized_official_url = cdt_normalize_http_url(official_url);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM meetings
        WHERE stable_source_id IS NOT NULL
          AND btrim(stable_source_id) <> ''
        GROUP BY city, stable_source_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'V2 preflight: duplicate (city, stable_source_id) meeting identities exist; resolve without changing meeting IDs before retrying';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM documents
        GROUP BY meeting_id, normalized_official_url, document_type
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'V2 preflight: duplicate document association keys exist; resolve without deleting associations before retrying';
    END IF;
END;
$$;

CREATE UNIQUE INDEX uq_meetings_city_stable_source_id
    ON meetings(city, stable_source_id)
    WHERE stable_source_id IS NOT NULL AND btrim(stable_source_id) <> '';

-- URL-only rows are the fallback identities. Rows with stable IDs may retain
-- a shared calendar URL without making that URL their primary key.
CREATE UNIQUE INDEX uq_meetings_city_normalized_source_url_fallback
    ON meetings(city, normalized_meeting_source_url)
    WHERE (stable_source_id IS NULL OR btrim(stable_source_id) = '')
      AND normalized_meeting_source_url IS NOT NULL;

CREATE UNIQUE INDEX uq_documents_association_identity
    ON documents(meeting_id, normalized_official_url, document_type);

CREATE TABLE pdf_contents (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    sha256 CHAR(64) NOT NULL,
    byte_size BIGINT,
    storage_key VARCHAR(512) NOT NULL,
    storage_state VARCHAR(20) NOT NULL DEFAULT 'unverified',
    extraction_state VARCHAR(20) NOT NULL DEFAULT 'pending',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_pdf_contents_sha256 UNIQUE (sha256),
    CONSTRAINT ck_pdf_contents_sha256 CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_pdf_contents_byte_size CHECK (byte_size IS NULL OR byte_size > 0),
    CONSTRAINT ck_pdf_contents_storage_state CHECK (storage_state IN (
        'unverified', 'available', 'missing', 'corrupt'
    )),
    CONSTRAINT ck_pdf_contents_extraction_state CHECK (extraction_state IN (
        'pending', 'extracted', 'manual_required'
    ))
);

CREATE TABLE pdf_content_pages (
    pdf_content_id BIGINT NOT NULL,
    page_number INTEGER NOT NULL,
    text TEXT NOT NULL,

    CONSTRAINT pk_pdf_content_pages PRIMARY KEY (pdf_content_id, page_number),
    CONSTRAINT fk_pdf_content_pages_content
        FOREIGN KEY (pdf_content_id) REFERENCES pdf_contents(id) ON DELETE CASCADE,
    CONSTRAINT ck_pdf_content_pages_positive_page CHECK (page_number > 0)
);

-- Existing extraction status is association-owned in V1. Reject incompatible
-- states for the same bytes rather than choosing one arbitrarily.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM documents
        GROUP BY lower(file_hash)
        HAVING bool_or(extraction_state = 'extracted')
           AND bool_or(extraction_state = 'manual_required')
    ) THEN
        RAISE EXCEPTION 'V2 preflight: identical hashes have conflicting extracted/manual_required states; reconcile before retrying';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM documents d
        WHERE d.extraction_state = 'extracted'
          AND NOT EXISTS (SELECT 1 FROM document_pages p WHERE p.document_id = d.id)
    ) THEN
        RAISE EXCEPTION 'V2 preflight: an extracted document has no page rows; reconcile before retrying';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM documents d
        JOIN document_pages p ON p.document_id = d.id
        WHERE d.extraction_state = 'extracted'
        GROUP BY d.id
        HAVING min(p.page_number) <> 1 OR max(p.page_number) <> count(*)
    ) THEN
        RAISE EXCEPTION 'V2 preflight: extracted document pages are not sequential from page 1; reconcile before retrying';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT lower(d.file_hash) AS content_hash,
                   d.id AS document_id,
                   count(p.page_number) AS page_count
            FROM documents d
            LEFT JOIN document_pages p ON p.document_id = d.id
            WHERE d.extraction_state = 'extracted'
            GROUP BY lower(d.file_hash), d.id
        ) extracted_page_counts
        GROUP BY content_hash
        HAVING count(DISTINCT page_count) > 1
    ) THEN
        RAISE EXCEPTION 'V2 preflight: identical hashes have different extracted page counts; reconcile before retrying';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM documents d
        JOIN document_pages p ON p.document_id = d.id
        GROUP BY lower(d.file_hash), p.page_number
        HAVING count(DISTINCT p.text) > 1
    ) THEN
        RAISE EXCEPTION 'V2 preflight: identical hashes have conflicting page text; re-extract from verified bytes or reconcile before retrying';
    END IF;
END;
$$;

INSERT INTO pdf_contents (sha256, storage_key, storage_state, extraction_state)
SELECT lower(file_hash),
       'pdfs/' || substr(lower(file_hash), 1, 2) || '/' || lower(file_hash) || '.pdf',
       'unverified',
       CASE
           WHEN bool_or(extraction_state = 'extracted') THEN 'extracted'
           WHEN bool_or(extraction_state = 'manual_required') THEN 'manual_required'
           ELSE 'pending'
       END
FROM documents
GROUP BY lower(file_hash);

INSERT INTO pdf_content_pages (pdf_content_id, page_number, text)
SELECT pc.id, p.page_number, min(p.text)
FROM documents d
JOIN document_pages p ON p.document_id = d.id
JOIN pdf_contents pc ON pc.sha256 = lower(d.file_hash)
GROUP BY pc.id, p.page_number;

ALTER TABLE documents ADD COLUMN pdf_content_id BIGINT;

UPDATE documents d
SET pdf_content_id = pc.id
FROM pdf_contents pc
WHERE pc.sha256 = lower(d.file_hash);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM documents WHERE pdf_content_id IS NULL) THEN
        RAISE EXCEPTION 'V2 backfill failed: one or more document associations have no shared content mapping';
    END IF;
END;
$$;

ALTER TABLE documents
    ALTER COLUMN pdf_content_id SET NOT NULL,
    ADD CONSTRAINT fk_documents_pdf_content
        FOREIGN KEY (pdf_content_id) REFERENCES pdf_contents(id);

-- The V1 values remain available for audit/transition, but V2 writes content
-- ownership only to pdf_contents and no longer require duplicate association
-- copies of hash or extraction state.
ALTER TABLE documents
    ALTER COLUMN file_hash DROP NOT NULL,
    ALTER COLUMN extraction_state DROP NOT NULL,
    ALTER COLUMN extraction_state DROP DEFAULT;

CREATE INDEX ix_documents_pdf_content ON documents(pdf_content_id);
CREATE INDEX ix_pdf_content_pages_content ON pdf_content_pages(pdf_content_id);
