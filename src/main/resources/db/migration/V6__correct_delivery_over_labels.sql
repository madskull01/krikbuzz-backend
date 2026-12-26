UPDATE ball_events b
JOIN (
    SELECT
        id,
        SUM(CASE WHEN legal_ball THEN 1 ELSE 0 END) OVER (
            PARTITION BY match_id, innings_number
            ORDER BY sequence_number
            ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
        ) AS legal_balls_through_delivery
    FROM ball_events
) positions ON positions.id = b.id
SET b.over_number = FLOOR((
        positions.legal_balls_through_delivery - CASE WHEN b.legal_ball THEN 1 ELSE 0 END
    ) / 6),
    b.ball_number = CASE
        WHEN b.legal_ball THEN MOD(positions.legal_balls_through_delivery - 1, 6) + 1
        ELSE MOD(positions.legal_balls_through_delivery, 6)
    END,
    b.over_label = CONCAT(
        FLOOR((
            positions.legal_balls_through_delivery - CASE WHEN b.legal_ball THEN 1 ELSE 0 END
        ) / 6),
        '.',
        CASE
            WHEN b.legal_ball THEN MOD(positions.legal_balls_through_delivery - 1, 6) + 1
            ELSE MOD(positions.legal_balls_through_delivery, 6)
        END
    );
