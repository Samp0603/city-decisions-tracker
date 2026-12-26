-- Align the URL normalizer for databases that applied the earlier V3.
-- Flyway runs this migration in a PostgreSQL transaction. Stored identity
-- keys are never rewritten automatically.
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

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM documents
        WHERE normalized_official_url IS DISTINCT FROM cdt_normalize_http_url(official_url)
    ) THEN
        RAISE EXCEPTION 'V4 preflight: document URL keys differ; review before migrating';
    END IF;

    IF EXISTS (
        SELECT 1 FROM meetings
        WHERE normalized_meeting_source_url IS DISTINCT FROM cdt_normalize_http_url(meeting_source_url)
    ) THEN
        RAISE EXCEPTION 'V4 preflight: meeting URL keys differ; review before migrating';
    END IF;
END;
$$;
