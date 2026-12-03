ALTER TABLE stage_progress
    ADD COLUMN access_state VARCHAR(30)
        NOT NULL DEFAULT 'LOCKED';

UPDATE stage_progress
SET access_state = 'COMPLETED'
WHERE status = 'COMPLETED';

UPDATE stage_progress
SET access_state = 'AVAILABLE'
WHERE status = 'IN_PROGRESS';

ALTER TABLE stage_progress
    ADD CONSTRAINT chk_stage_access_state
        CHECK (access_state IN (
                                'LOCKED',
                                'AVAILABLE',
                                'COMPLETED'
            ));
