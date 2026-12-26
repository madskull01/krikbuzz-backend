INSERT INTO matches (
    id,
    competition,
    match_name,
    venue,
    status,
    home_team_name,
    home_team_code,
    away_team_name,
    away_team_code,
    team1,
    team2,
    starts_at,
    current_innings_number,
    total_runs,
    wickets,
    legal_balls,
    current_over,
    current_run_rate,
    last_sequence_number,
    version
) SELECT
    'demo',
    'Krikbuzz Live Demo',
    'India vs Australia',
    'Krikbuzz Arena',
    'LIVE',
    'India',
    'IND',
    'Australia',
    'AUS',
    'India',
    'Australia',
    CURRENT_TIMESTAMP(6),
    1,
    0,
    0,
    0,
    '0.0',
    0.00,
    0,
    0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM matches WHERE id = 'demo');

INSERT INTO match_innings (
    id,
    match_id,
    innings_number,
    team_name,
    team_code,
    runs,
    wickets,
    overs,
    run_rate,
    target
) SELECT
    '00000000-0000-0000-0000-000000000001',
    'demo',
    1,
    'India',
    'IND',
    0,
    0,
    '0.0',
    0.00,
    NULL
FROM DUAL
WHERE EXISTS (SELECT 1 FROM matches WHERE id = 'demo')
  AND NOT EXISTS (
      SELECT 1
      FROM match_innings
      WHERE match_id = 'demo' AND innings_number = 1
  );
