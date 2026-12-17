-- Demo data. Only loaded with the "dev" profile (spring.flyway.locations in
-- application-dev.yml), never in production.
-- Password for every demo user: Sportivo2026

INSERT INTO app_user (email, password_hash, full_name, locale) VALUES
  ('manager@sportivo.com', '$2a$10$n.bVymtAi6fWPAB2bwPhsOHAEvUeEP80g5ojdnwlsulZOyCUlBdZm', 'Marta Gestora', 'es'),
  ('coach@sportivo.com',   '$2a$10$n.bVymtAi6fWPAB2bwPhsOHAEvUeEP80g5ojdnwlsulZOyCUlBdZm', 'Carlos Entrenador', 'es'),
  ('player@sportivo.com',  '$2a$10$n.bVymtAi6fWPAB2bwPhsOHAEvUeEP80g5ojdnwlsulZOyCUlBdZm', 'Pablo Jugador', 'es'),
  ('parent@sportivo.com',  '$2a$10$n.bVymtAi6fWPAB2bwPhsOHAEvUeEP80g5ojdnwlsulZOyCUlBdZm', 'Paula Madre', 'en');

INSERT INTO season (label, start_date, end_date) VALUES
  ('2026/27', DATE '2026-08-01', DATE '2027-06-30');

INSERT INTO club (name, city, manager_id)
SELECT 'CD Sportivo', 'Madrid', id FROM app_user WHERE email = 'manager@sportivo.com';

INSERT INTO team (club_id, season_id, name, category)
SELECT c.id, s.id, 'Infantil A', 'U14' FROM club c, season s WHERE c.name = 'CD Sportivo' AND s.label = '2026/27';

INSERT INTO team_staff (team_id, user_id, role)
SELECT t.id, u.id, 'COACH' FROM team t, app_user u WHERE t.name = 'Infantil A' AND u.email = 'coach@sportivo.com';

-- one adult-account player and one child (no login, managed by the parent)
INSERT INTO player (user_id, first_name, last_name, birth_date)
SELECT id, 'Pablo', 'Jugador', DATE '2008-04-12' FROM app_user WHERE email = 'player@sportivo.com';
INSERT INTO player (user_id, first_name, last_name, birth_date) VALUES
  (NULL, 'Lucas', 'Martín',   DATE '2013-05-20'),
  (NULL, 'Hugo',  'García',   DATE '2013-02-11'),
  (NULL, 'Mateo', 'López',    DATE '2013-09-03'),
  (NULL, 'Leo',   'Sánchez',  DATE '2013-01-30'),
  (NULL, 'Daniel','Pérez',    DATE '2013-07-14'),
  (NULL, 'Álvaro','Gómez',    DATE '2013-03-22'),
  (NULL, 'Martín','Díaz',     DATE '2013-11-05'),
  (NULL, 'Pablo', 'Ruiz',     DATE '2013-06-18'),
  (NULL, 'Adrián','Hernández',DATE '2013-08-09'),
  (NULL, 'Diego', 'Jiménez',  DATE '2013-04-27'),
  (NULL, 'Mario', 'Moreno',   DATE '2013-10-16'),
  (NULL, 'Bruno', 'Álvarez',  DATE '2013-12-01'),
  (NULL, 'Iker',  'Romero',   DATE '2013-02-25');

INSERT INTO team_player (team_id, player_id, shirt_number, preferred_position)
SELECT t.id, p.id, (row_number() OVER (ORDER BY p.id))::smallint,
       CASE WHEN p.last_name = 'Martín' THEN 'GK' WHEN p.id % 3 = 0 THEN 'DF' WHEN p.id % 3 = 1 THEN 'MF' ELSE 'FW' END
FROM team t, player p WHERE t.name = 'Infantil A';

INSERT INTO parent_link (parent_user_id, player_id, status, approved_by, approved_at)
SELECT u.id, p.id, 'APPROVED', c.id, now()
FROM app_user u, player p, app_user c
WHERE u.email = 'parent@sportivo.com' AND p.first_name = 'Lucas' AND p.last_name = 'Martín'
  AND c.email = 'coach@sportivo.com';

-- upcoming events, relative to the moment the database is created
INSERT INTO event (team_id, type, starts_at, ends_at, venue, availability_deadline)
SELECT t.id, 'MATCH', date_trunc('day', now()) + INTERVAL '3 days 10 hours',
       date_trunc('day', now()) + INTERVAL '3 days 12 hours', 'Campo Municipal de Vallecas',
       date_trunc('day', now()) + INTERVAL '1 days 10 hours'
FROM team t WHERE t.name = 'Infantil A';
INSERT INTO match_detail (event_id, opponent, home_away)
SELECT max(id), 'AD Moratalaz', 'HOME' FROM event;

INSERT INTO event (team_id, type, starts_at, ends_at, venue, availability_deadline)
SELECT t.id, 'TRAINING', date_trunc('day', now()) + INTERVAL '1 days 18 hours',
       date_trunc('day', now()) + INTERVAL '1 days 19 hours 30 minutes', 'Polideportivo Sportivo',
       date_trunc('day', now()) + INTERVAL '1 days 12 hours'
FROM team t WHERE t.name = 'Infantil A';

INSERT INTO event (team_id, type, starts_at, ends_at, venue, availability_deadline)
SELECT t.id, 'MATCH', date_trunc('day', now()) + INTERVAL '10 days 11 hours',
       date_trunc('day', now()) + INTERVAL '10 days 13 hours', 'Campo de Fútbol Las Rozas',
       date_trunc('day', now()) + INTERVAL '8 days 11 hours'
FROM team t WHERE t.name = 'Infantil A';
INSERT INTO match_detail (event_id, opponent, home_away)
SELECT max(id), 'CF Las Rozas', 'AWAY' FROM event;

INSERT INTO announcement (team_id, author_id, title, body, pinned)
SELECT t.id, u.id, 'Bienvenidos a Sportivo',
       'A partir de ahora el calendario, las convocatorias y la disponibilidad se gestionan aquí.', TRUE
FROM team t, app_user u WHERE t.name = 'Infantil A' AND u.email = 'coach@sportivo.com';

-- ST-01 (Section 5.2.3): availability reminder of the next match for the parent of Lucas Martín,
-- as ReminderService records it (UC-14), so the system test does not wait for the 15-minute job.
-- The reminder_log row keeps the rule "only one reminder per player and event".
INSERT INTO reminder_log (event_id, player_id)
SELECT e.id, p.id
FROM event e JOIN match_detail m ON m.event_id = e.id, player p
WHERE m.opponent = 'AD Moratalaz' AND p.first_name = 'Lucas' AND p.last_name = 'Martín';

INSERT INTO notification (user_id, type, title, body, link)
SELECT u.id, 'AVAILABILITY_REMINDER',
       'Reminder: answer your availability for Infantil A - AD Moratalaz',
       'Lucas Martín has not answered yet for Infantil A - AD Moratalaz on '
         || to_char(e.starts_at AT TIME ZONE 'Europe/Madrid', 'FMDay, FMDD FMMonth YYYY, HH24:MI')
         || '. The deadline is '
         || to_char(e.availability_deadline AT TIME ZONE 'Europe/Madrid', 'FMDay, FMDD FMMonth YYYY, HH24:MI') || '.',
       'http://localhost:5173/events/' || e.id
FROM app_user u, event e JOIN match_detail m ON m.event_id = e.id
WHERE u.email = 'parent@sportivo.com' AND m.opponent = 'AD Moratalaz';
