-- Demo data: matches already played by the teams of the demo club, with their result, so the
-- season summary of the "Matches" screen has something to show. Like V1000, only loaded with
-- the "dev" and "demo" profiles, never in production.

-- the ten Saturdays before the database is created, one match each, inside the season
WITH rival (n, name) AS (VALUES
    (0, 'CD Canillas'), (1, 'EF Vicálvaro'), (2, 'Rayo Ciudad Lineal'), (3, 'CD San Blas'),
    (4, 'AD Hortaleza'), (5, 'UD Vallecas Sur'), (6, 'CF Pozuelo'), (7, 'Atlético Arganzuela'),
    (8, 'CD Barajas'), (9, 'EMF Coslada'), (10, 'CD Vicus'), (11, 'AD Villaverde')
), planned AS (
    SELECT t.id AS team_id, r.name AS opponent,
           CASE WHEN (t.id + w) % 2 = 0 THEN 'HOME' ELSE 'AWAY' END AS home_away,
           (t.id * 3 + w * 5) % 4 AS goals_for, (t.id + w * 7) % 3 AS goals_against,
           date_trunc('week', now()) - make_interval(weeks => w) + INTERVAL '5 days 10 hours' AS kick_off
    FROM team t
             JOIN club c ON c.id = t.club_id
             JOIN season s ON s.id = t.season_id
             CROSS JOIN generate_series(1, 10) AS w
             JOIN rival r ON r.n = (t.id + w) % 12
    WHERE c.name = 'CD Sportivo'
      AND (date_trunc('week', now()) - make_interval(weeks => w))::date >= s.start_date
), created AS (
    INSERT INTO event (team_id, type, starts_at, ends_at, venue, availability_deadline)
    SELECT p.team_id, 'MATCH', p.kick_off, p.kick_off + INTERVAL '2 hours',
           CASE WHEN p.home_away = 'HOME' THEN 'Campo Municipal de Vallecas' ELSE 'Campo de ' || p.opponent END,
           p.kick_off - INTERVAL '48 hours'
    FROM planned p
    -- a week in which the team already has a match is left as it is
    WHERE NOT EXISTS (SELECT 1 FROM event e
                      WHERE e.team_id = p.team_id AND e.type = 'MATCH'
                        AND date_trunc('week', e.starts_at) = date_trunc('week', p.kick_off))
    RETURNING id, team_id, starts_at
)
INSERT INTO match_detail (event_id, opponent, home_away, goals_for, goals_against)
SELECT c.id, p.opponent, p.home_away, p.goals_for, p.goals_against
FROM created c JOIN planned p ON p.team_id = c.team_id AND p.kick_off = c.starts_at;

-- matches that were played before the result column existed
UPDATE match_detail m
SET goals_for = (e.id * 7 + 3) % 4, goals_against = (e.id * 5 + 1) % 3
FROM event e
WHERE e.id = m.event_id AND e.status = 'SCHEDULED' AND e.ends_at < now() AND m.goals_for IS NULL;
