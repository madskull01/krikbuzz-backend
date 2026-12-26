ALTER TABLE match_innings
    ADD COLUMN legal_balls INT NOT NULL DEFAULT 0,
    ADD COLUMN batter_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN bowler_runs_conceded INT NOT NULL DEFAULT 0,
    ADD COLUMN extras INT NOT NULL DEFAULT 0,
    ADD COLUMN wide_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN no_ball_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN bye_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN leg_bye_runs INT NOT NULL DEFAULT 0,
    ADD COLUMN penalty_runs INT NOT NULL DEFAULT 0;

UPDATE match_innings i
LEFT JOIN (
    SELECT
        match_id,
        innings_number,
        SUM(CASE WHEN legal_ball THEN 1 ELSE 0 END) AS legal_balls,
        SUM(batter_runs) AS batter_runs,
        SUM(extra_runs) AS extras,
        SUM(CASE WHEN extra_type = 'WIDE' THEN extra_runs ELSE 0 END) AS wide_runs,
        SUM(CASE WHEN extra_type = 'NO_BALL' THEN extra_runs ELSE 0 END) AS no_ball_runs,
        SUM(CASE WHEN extra_type = 'BYE' THEN extra_runs ELSE 0 END) AS bye_runs,
        SUM(CASE WHEN extra_type = 'LEG_BYE' THEN extra_runs ELSE 0 END) AS leg_bye_runs,
        SUM(CASE WHEN extra_type = 'PENALTY' THEN extra_runs ELSE 0 END) AS penalty_runs,
        SUM(CASE
            WHEN extra_type IN ('WIDE', 'NO_BALL') THEN batter_runs + extra_runs
            WHEN extra_type IN ('BYE', 'LEG_BYE', 'PENALTY') THEN batter_runs
            ELSE batter_runs
        END) AS bowler_runs_conceded
    FROM ball_events
    GROUP BY match_id, innings_number
) totals
    ON totals.match_id = i.match_id AND totals.innings_number = i.innings_number
SET i.legal_balls = COALESCE(totals.legal_balls, 0),
    i.batter_runs = COALESCE(totals.batter_runs, 0),
    i.bowler_runs_conceded = COALESCE(totals.bowler_runs_conceded, 0),
    i.extras = COALESCE(totals.extras, 0),
    i.wide_runs = COALESCE(totals.wide_runs, 0),
    i.no_ball_runs = COALESCE(totals.no_ball_runs, 0),
    i.bye_runs = COALESCE(totals.bye_runs, 0),
    i.leg_bye_runs = COALESCE(totals.leg_bye_runs, 0),
    i.penalty_runs = COALESCE(totals.penalty_runs, 0);
