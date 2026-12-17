-- Sportivo database schema (Section 4.3 of the report).
-- 20 tables in third normal form. Schema changes only through new versioned
-- migrations (NFR-M4): never edit this file once it has been applied.

------------------------------------------------------------------------------
-- security
------------------------------------------------------------------------------
CREATE TABLE app_user (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email           VARCHAR(254) NOT NULL,
    password_hash   CHAR(60)     NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    locale          CHAR(2)      NOT NULL DEFAULT 'es' CHECK (locale IN ('es', 'en')),
    email_reminders BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts SMALLINT     NOT NULL DEFAULT 0 CHECK (failed_attempts BETWEEN 0 AND 5),
    locked_until    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- e-mail unique without taking into account upper/lower case (UC-01)
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));

CREATE TABLE refresh_token (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    token_hash CHAR(64)    NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX ix_refresh_token_user ON refresh_token (user_id);

------------------------------------------------------------------------------
-- club
------------------------------------------------------------------------------
CREATE TABLE club (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    sport      VARCHAR(20)  NOT NULL DEFAULT 'FOOTBALL' CHECK (sport IN ('FOOTBALL')),
    manager_id BIGINT       NOT NULL REFERENCES app_user (id)
);
-- club names are unique per city (UC-02)
CREATE UNIQUE INDEX ux_club_name_city ON club (lower(name), lower(city));

CREATE TABLE season (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    label      VARCHAR(20) NOT NULL UNIQUE,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    CHECK (end_date > start_date)
);

CREATE TABLE team (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    club_id   BIGINT       NOT NULL REFERENCES club (id) ON DELETE CASCADE,
    season_id BIGINT       NOT NULL REFERENCES season (id),
    name      VARCHAR(100) NOT NULL,
    category  VARCHAR(30)  NOT NULL,
    UNIQUE (club_id, season_id, name)
);

CREATE TABLE team_staff (
    team_id BIGINT      NOT NULL REFERENCES team (id) ON DELETE CASCADE,
    user_id BIGINT      NOT NULL REFERENCES app_user (id),
    role    VARCHAR(20) NOT NULL CHECK (role IN ('COACH', 'ASSISTANT')),
    PRIMARY KEY (team_id, user_id)
);

CREATE TABLE player (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT UNIQUE REFERENCES app_user (id), -- NULL if under 14 (UC-04)
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    birth_date DATE         NOT NULL
);

CREATE TABLE team_player (
    team_id            BIGINT   NOT NULL REFERENCES team (id) ON DELETE CASCADE,
    player_id          BIGINT   NOT NULL REFERENCES player (id),
    shirt_number       SMALLINT CHECK (shirt_number BETWEEN 1 AND 99),
    preferred_position VARCHAR(2) CHECK (preferred_position IN ('GK', 'DF', 'MF', 'FW')),
    PRIMARY KEY (team_id, player_id)
);

CREATE TABLE parent_link (
    parent_user_id BIGINT      NOT NULL REFERENCES app_user (id),
    player_id      BIGINT      NOT NULL REFERENCES player (id) ON DELETE CASCADE,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    consent_at     TIMESTAMPTZ NOT NULL DEFAULT now(), -- guardian consent (NFR-L1)
    approved_by    BIGINT REFERENCES app_user (id),
    approved_at    TIMESTAMPTZ,
    PRIMARY KEY (parent_user_id, player_id)
);

CREATE TABLE invitation (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    team_id    BIGINT       NOT NULL REFERENCES team (id) ON DELETE CASCADE,
    email      VARCHAR(254) NOT NULL,
    role       VARCHAR(20)  NOT NULL CHECK (role IN ('PLAYER', 'PARENT', 'COACH')),
    token_hash CHAR(64)     NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ  NOT NULL,
    used_at    TIMESTAMPTZ
);

------------------------------------------------------------------------------
-- calendar
------------------------------------------------------------------------------
CREATE TABLE event (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    team_id               BIGINT       NOT NULL REFERENCES team (id),
    type                  VARCHAR(20)  NOT NULL CHECK (type IN ('MATCH', 'TRAINING')),
    starts_at             TIMESTAMPTZ  NOT NULL,
    ends_at               TIMESTAMPTZ  NOT NULL,
    venue                 VARCHAR(150) NOT NULL,
    availability_deadline TIMESTAMPTZ  NOT NULL,
    status                VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'CANCELLED')),
    CHECK (ends_at > starts_at),
    CHECK (availability_deadline < starts_at) -- UC-05
);
-- calendar of a team by month (UC-07, NFR-P2)
CREATE INDEX ix_event_team_start ON event (team_id, starts_at);

CREATE TABLE match_detail (
    event_id  BIGINT       PRIMARY KEY REFERENCES event (id) ON DELETE CASCADE,
    opponent  VARCHAR(100) NOT NULL,
    home_away VARCHAR(4)   NOT NULL CHECK (home_away IN ('HOME', 'AWAY'))
);

------------------------------------------------------------------------------
-- availability
------------------------------------------------------------------------------
CREATE TABLE absence (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id  BIGINT      NOT NULL REFERENCES player (id),
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    category   VARCHAR(20) NOT NULL
        CHECK (category IN ('INJURY', 'ILLNESS', 'HOLIDAY', 'SCHOOL_TRIP', 'OTHER')),
    note       VARCHAR(500),
    created_by BIGINT      NOT NULL REFERENCES app_user (id),
    CHECK (end_date >= start_date AND end_date - start_date <= 180) -- UC-09
);
CREATE INDEX ix_absence_player ON absence (player_id, start_date, end_date);

CREATE TABLE availability (
    event_id        BIGINT      NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    player_id       BIGINT      NOT NULL REFERENCES player (id),
    status          VARCHAR(20) NOT NULL
        CHECK (status IN ('AVAILABLE', 'NOT_AVAILABLE', 'DOUBTFUL')),
    reason_category VARCHAR(20)
        CHECK (reason_category IN ('MEDICAL', 'WORK', 'STUDIES', 'PERSONAL', 'HOLIDAY')),
    reason_note     VARCHAR(500),
    absence_id      BIGINT REFERENCES absence (id) ON DELETE CASCADE,
    answered_by     BIGINT      NOT NULL REFERENCES app_user (id),
    answered_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id, player_id), -- one answer per player and event
    CHECK (status <> 'NOT_AVAILABLE' OR reason_category IS NOT NULL) -- UC-08
);

------------------------------------------------------------------------------
-- callup
------------------------------------------------------------------------------
CREATE TABLE call_up (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id      BIGINT       NOT NULL UNIQUE REFERENCES event (id) ON DELETE CASCADE,
    status        VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'LINED_UP', 'CANCELLED')),
    meeting_point VARCHAR(150),
    meeting_time  TIMESTAMPTZ,
    formation     VARCHAR(10),
    published_at  TIMESTAMPTZ,
    version       INTEGER      NOT NULL DEFAULT 0
);

CREATE TABLE call_up_player (
    call_up_id         BIGINT  NOT NULL REFERENCES call_up (id) ON DELETE CASCADE,
    player_id          BIGINT  NOT NULL REFERENCES player (id),
    override_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (call_up_id, player_id)
);

CREATE TABLE line_up_slot (
    call_up_id BIGINT      NOT NULL,
    player_id  BIGINT      NOT NULL,
    role       VARCHAR(10) NOT NULL CHECK (role IN ('STARTER', 'SUB')),
    position   VARCHAR(2) CHECK (position IN ('GK', 'DF', 'MF', 'FW')),
    PRIMARY KEY (call_up_id, player_id),
    -- only players of the call-up can be in the line-up (UC-11)
    FOREIGN KEY (call_up_id, player_id)
        REFERENCES call_up_player (call_up_id, player_id) ON DELETE CASCADE
);
-- at most one starting goalkeeper
CREATE UNIQUE INDEX ux_one_goalkeeper ON line_up_slot (call_up_id)
    WHERE role = 'STARTER' AND position = 'GK';

------------------------------------------------------------------------------
-- notification
------------------------------------------------------------------------------
CREATE TABLE announcement (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    team_id    BIGINT        NOT NULL REFERENCES team (id) ON DELETE CASCADE,
    author_id  BIGINT        NOT NULL REFERENCES app_user (id),
    title      VARCHAR(150)  NOT NULL,
    body       VARCHAR(2000) NOT NULL, -- UC-13
    pinned     BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_announcement_team ON announcement (team_id, created_at DESC);

CREATE TABLE notification (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    type       VARCHAR(30)   NOT NULL,
    title      VARCHAR(150)  NOT NULL,
    body       VARCHAR(2000) NOT NULL,
    link       VARCHAR(255),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    read_at    TIMESTAMPTZ
);
CREATE INDEX ix_notification_user ON notification (user_id, created_at DESC);

CREATE TABLE reminder_log (
    event_id  BIGINT      NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    player_id BIGINT      NOT NULL REFERENCES player (id),
    sent_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id, player_id) -- only one reminder (UC-14)
);
