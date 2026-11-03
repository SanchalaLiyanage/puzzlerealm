ALTER TABLE fish_rescue_attempts ADD COLUMN resulting_status VARCHAR(20) NOT NULL DEFAULT 'FAILED';
ALTER TABLE fish_rescue_attempts ADD COLUMN recovery_granted BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE fish_rescue_attempts ADD COLUMN new_deadline_at TIMESTAMP WITH TIME ZONE;
