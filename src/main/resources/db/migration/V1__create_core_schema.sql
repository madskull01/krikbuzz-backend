CREATE TABLE app_users (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_app_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE matches (
    id CHAR(36) NOT NULL PRIMARY KEY,
    competition VARCHAR(160) NOT NULL,
    venue VARCHAR(200) NOT NULL,
    status VARCHAR(24) NOT NULL,
    home_team_name VARCHAR(100) NOT NULL,
    home_team_code VARCHAR(12) NOT NULL,
    away_team_name VARCHAR(100) NOT NULL,
    away_team_code VARCHAR(12) NOT NULL,
    starts_at TIMESTAMP(6) NULL,
    current_innings_number INT NOT NULL DEFAULT 1,
    winner_team_code VARCHAR(12) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_matches_status_start (status, starts_at)
) ENGINE=InnoDB;

CREATE TABLE match_innings (
    id CHAR(36) NOT NULL PRIMARY KEY,
    match_id CHAR(36) NOT NULL,
    innings_number INT NOT NULL,
    team_name VARCHAR(100) NOT NULL,
    team_code VARCHAR(12) NOT NULL,
    runs INT NOT NULL DEFAULT 0,
    wickets INT NOT NULL DEFAULT 0,
    overs VARCHAR(8) NOT NULL DEFAULT '0.0',
    run_rate DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    target INT NULL,
    CONSTRAINT fk_innings_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT uk_match_innings_number UNIQUE (match_id, innings_number)
) ENGINE=InnoDB;

CREATE TABLE ball_events (
    id CHAR(36) NOT NULL PRIMARY KEY,
    match_id CHAR(36) NOT NULL,
    sequence_number BIGINT NOT NULL,
    innings_number INT NOT NULL,
    over_label VARCHAR(12) NOT NULL,
    runs_scored INT NOT NULL DEFAULT 0,
    is_wicket BOOLEAN NOT NULL DEFAULT FALSE,
    ball_type VARCHAR(24) NOT NULL DEFAULT 'LEGAL',
    legal_ball BOOLEAN NOT NULL DEFAULT TRUE,
    commentary VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_ball_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT uk_ball_match_sequence UNIQUE (match_id, sequence_number),
    INDEX idx_ball_match_innings (match_id, innings_number, sequence_number)
) ENGINE=InnoDB;

CREATE TABLE predictions (
    id CHAR(36) NOT NULL PRIMARY KEY,
    match_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    selected_team_code VARCHAR(12) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_prediction_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT fk_prediction_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE CASCADE,
    CONSTRAINT uk_prediction_match_user UNIQUE (match_id, user_id),
    INDEX idx_prediction_match_team (match_id, selected_team_code)
) ENGINE=InnoDB;

CREATE TABLE chat_messages (
    id CHAR(36) NOT NULL PRIMARY KEY,
    match_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_chat_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE CASCADE,
    INDEX idx_chat_match_created (match_id, created_at)
) ENGINE=InnoDB;
