ALTER TABLE matches
    ADD COLUMN match_name VARCHAR(160) NOT NULL DEFAULT '' AFTER competition,
    ADD COLUMN team1 VARCHAR(100) NOT NULL DEFAULT '' AFTER home_team_name,
    ADD COLUMN team2 VARCHAR(100) NOT NULL DEFAULT '' AFTER away_team_name,
    ADD COLUMN total_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN wickets INT NOT NULL DEFAULT 0,
    ADD COLUMN legal_balls INT NOT NULL DEFAULT 0,
    ADD COLUMN current_over VARCHAR(12) NOT NULL DEFAULT '0.0',
    ADD COLUMN current_run_rate DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN last_sequence_number BIGINT NOT NULL DEFAULT 0;

UPDATE matches m
LEFT JOIN match_innings i
    ON i.match_id = m.id AND i.innings_number = m.current_innings_number
LEFT JOIN (
    SELECT match_id, innings_number, MAX(sequence_number) AS last_sequence_number
    FROM ball_events
    GROUP BY match_id, innings_number
) b
    ON b.match_id = m.id AND b.innings_number = m.current_innings_number
SET m.match_name = m.competition,
    m.team1 = m.home_team_name,
    m.team2 = m.away_team_name,
    m.total_runs = COALESCE(i.runs, 0),
    m.wickets = COALESCE(i.wickets, 0),
    m.legal_balls = CASE
        WHEN i.overs IS NULL THEN 0
        ELSE CAST(SUBSTRING_INDEX(i.overs, '.', 1) AS UNSIGNED) * 6
             + CAST(SUBSTRING_INDEX(i.overs, '.', -1) AS UNSIGNED)
    END,
    m.current_over = COALESCE(i.overs, '0.0'),
    m.current_run_rate = COALESCE(i.run_rate, 0.00),
    m.last_sequence_number = COALESCE(b.last_sequence_number, 0);

ALTER TABLE ball_events
    ADD COLUMN over_number INT NOT NULL DEFAULT 0,
    ADD COLUMN ball_number INT NOT NULL DEFAULT 0,
    ADD COLUMN batter VARCHAR(100) NULL,
    ADD COLUMN bowler VARCHAR(100) NULL,
    ADD COLUMN batter_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN extra_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN total_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN extra_type VARCHAR(24) NOT NULL DEFAULT 'NONE';

UPDATE ball_events
SET over_number = CAST(SUBSTRING_INDEX(over_label, '.', 1) AS UNSIGNED),
    ball_number = CAST(SUBSTRING_INDEX(over_label, '.', -1) AS UNSIGNED),
    batter_runs = runs_scored,
    total_runs = runs_scored,
    extra_type = CASE
        WHEN ball_type IN ('WIDE', 'NO_BALL', 'BYE', 'LEG_BYE', 'PENALTY') THEN ball_type
        ELSE 'NONE'
    END;

ALTER TABLE predictions
    ADD COLUMN innings_number INT NOT NULL DEFAULT 1,
    ADD COLUMN over_number INT NOT NULL DEFAULT 0,
    ADD COLUMN bucket VARCHAR(32) NOT NULL DEFAULT 'UNSPECIFIED',
    ADD COLUMN points INT NOT NULL DEFAULT 0,
    ADD COLUMN scored BOOLEAN NOT NULL DEFAULT FALSE,
    ADD INDEX idx_prediction_match_context (match_id, innings_number, over_number);

ALTER TABLE chat_messages
    ADD COLUMN moderation_status VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
    ADD INDEX idx_chat_moderation_status (moderation_status);

CREATE TABLE commentary (
    id CHAR(36) NOT NULL PRIMARY KEY,
    match_id CHAR(36) NOT NULL,
    ball_sequence BIGINT NOT NULL,
    text VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_commentary_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT uk_commentary_match_sequence UNIQUE (match_id, ball_sequence),
    INDEX idx_commentary_match_created (match_id, created_at)
) ENGINE=InnoDB;

CREATE INDEX idx_app_users_role_created_at ON app_users (role, created_at);
