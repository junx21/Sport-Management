-- Result of a played match, from the point of view of the team (goals for / goals against).
-- NULL until the coach records it; used by the season summary of the team.
ALTER TABLE match_detail
    ADD COLUMN goals_for     SMALLINT CHECK (goals_for BETWEEN 0 AND 99),
    ADD COLUMN goals_against SMALLINT CHECK (goals_against BETWEEN 0 AND 99),
    ADD CONSTRAINT ck_match_result_complete CHECK ((goals_for IS NULL) = (goals_against IS NULL));
