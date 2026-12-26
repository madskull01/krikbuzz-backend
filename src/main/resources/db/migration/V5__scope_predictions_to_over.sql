ALTER TABLE predictions
    DROP INDEX uk_prediction_match_user,
    MODIFY COLUMN selected_team_code VARCHAR(12) NULL,
    ADD CONSTRAINT uk_prediction_match_user_over
        UNIQUE (match_id, user_id, innings_number, over_number);
