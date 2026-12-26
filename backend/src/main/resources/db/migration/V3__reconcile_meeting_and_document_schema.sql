
-- Reconcile meeting URL column types.
ALTER TABLE meetings
    ALTER COLUMN meeting_source_url TYPE TEXT,
    ALTER COLUMN normalized_meeting_source_url TYPE TEXT;

-- Align document metadata nullability with the shared PDF model.
ALTER TABLE documents
    ALTER COLUMN file_hash DROP NOT NULL,
    ALTER COLUMN extraction_state DROP NOT NULL,
    ALTER COLUMN extraction_state DROP DEFAULT;

-- Require each meeting to have a usable identity.
ALTER TABLE meetings
    ADD CONSTRAINT ck_meetings_identity_present
    CHECK (
        (
            stable_source_id IS NOT NULL
            AND btrim(stable_source_id) <> ''
        )
        OR normalized_meeting_source_url IS NOT NULL
    ) NOT VALID;

ALTER TABLE meetings
    VALIDATE CONSTRAINT ck_meetings_identity_present;

-- Correct the fallback identity index predicate.
DROP INDEX IF EXISTS uq_meetings_city_normalized_source_url_fallback;

CREATE UNIQUE INDEX uq_meetings_city_normalized_source_url_fallback
    ON meetings (city, normalized_meeting_source_url)
    WHERE (
        stable_source_id IS NULL
        OR btrim(stable_source_id) = ''
    )
    AND normalized_meeting_source_url IS NOT NULL;
