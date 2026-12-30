-- Reconcile databases created by the earlier V2 schema while remaining safe
-- after the current V2 migration has already created some of these objects.
-- This migration is forward-only; it preserves meetings, documents and evidence.

CREATE OR REPLACE FUNCTION cdt_normalize_http_url(input_url TEXT)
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

-- These are widening/relaxing changes. On a clean current V2 database they are
-- no-ops; on the earlier schema they align the columns with shared ownership.
ALTER TABLE meetings
    ALTER COLUMN meeting_source_url TYPE TEXT,
    ALTER COLUMN normalized_meeting_source_url TYPE TEXT;

ALTER TABLE documents
    ALTER COLUMN file_hash DROP NOT NULL,
    ALTER COLUMN extraction_state DROP NOT NULL,
    ALTER COLUMN extraction_state DROP DEFAULT;

-- Current V2 creates this check as NOT VALID. The earlier applied V2 did not
-- create it. Add only when absent, then validate it against existing records.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'public.meetings'::regclass
          AND conname = 'ck_meetings_identity_present'
    ) THEN
        ALTER TABLE public.meetings
            ADD CONSTRAINT ck_meetings_identity_present
            CHECK (
                (stable_source_id IS NOT NULL AND btrim(stable_source_id) <> '')
                OR normalized_meeting_source_url IS NOT NULL
            ) NOT VALID;
    END IF;
END;
$$;

ALTER TABLE meetings
    VALIDATE CONSTRAINT ck_meetings_identity_present;

-- The earlier V2 index predicate covered NULL IDs only. Rebuild it with the
-- approved NULL-or-blank fallback predicate. The uniqueness check will fail
-- safely if existing rows conflict; preflight those rows before deployment.
DROP INDEX IF EXISTS uq_meetings_city_normalized_source_url_fallback;

CREATE UNIQUE INDEX uq_meetings_city_normalized_source_url_fallback
    ON meetings (city, normalized_meeting_source_url)
    WHERE (stable_source_id IS NULL OR btrim(stable_source_id) = '')
      AND normalized_meeting_source_url IS NOT NULL;
