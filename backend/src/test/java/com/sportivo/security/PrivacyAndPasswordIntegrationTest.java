package com.sportivo.security;

import com.sportivo.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verification methods of NFR-S2 and NFR-L1 (Section 2.3). */
class PrivacyAndPasswordIntegrationTest extends PostgresIntegrationTest {

    /** NFR-S2: passwords are stored with BCrypt and a cost of at least 10. */
    @Test
    void passwordsAreStoredWithBcryptCostTen() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "bcrypt@test.com", "password", "Secret123",
                                "fullName", "Bea", "locale", "es"))))
                .andExpect(status().isCreated());

        String hash = data.jdbc().queryForObject("select password_hash from app_user where email = 'bcrypt@test.com'",
                String.class);
        assertThat(hash).doesNotContain("Secret123").matches("^\\$2[aby]\\$\\d{2}\\$.{53}$");
        assertThat(Integer.parseInt(hash.substring(4, 6))).isGreaterThanOrEqualTo(10);
    }

    @Test
    void aParentCorrectsTheDataOfTheChildAndNobodyElseCan() throws Exception {
        var team = data.fullTeam(1);
        var other = data.fullTeam(0);
        Map<String, Object> body = Map.of("firstName", "Lucas", "lastName", "Martín", "birthDate", "2013-05-20");

        mvc.perform(patchAs(other.parent(), body, "/api/players/{p}", team.child())).andExpect(status().isForbidden());
        mvc.perform(patchAs(team.parent(), Map.of("firstName", " ", "lastName", "Martín", "birthDate", "2013-05-20"),
                "/api/players/{p}", team.child())).andExpect(status().isBadRequest());

        mvc.perform(patchAs(team.parent(), body, "/api/players/{p}", team.child())).andExpect(status().isNoContent());
        Map<String, Object> profile = data.jdbc().queryForMap(
                "select first_name, last_name, birth_date from player where id = ?", team.child());
        assertThat(profile.get("first_name")).isEqualTo("Lucas");
        assertThat(profile.get("last_name")).isEqualTo("Martín");
        assertThat(profile.get("birth_date").toString()).isEqualTo("2013-05-20");
    }

    /**
     * NFR-L1: erasing an account anonymises the user and the player profile, revokes the sessions
     * and keeps the history of the team (availability rows) consistent.
     */
    @Test
    void erasingAnAccountAnonymisesTheUserAndThePlayer() throws Exception {
        var team = data.fullTeam(11);
        long adult = data.user("adult@test.com", "Adult Player");
        long player = data.player(team.team(), "Adulto", adult, LocalDate.of(2001, 5, 17));
        long match = data.match(team.team(), 5);
        data.answer(match, player, "AVAILABLE", null, adult);

        mvc.perform(deleteAs(adult, "/api/me")).andExpect(status().isNoContent());

        Map<String, Object> user = data.jdbc().queryForMap(
                "select email, full_name, email_reminders from app_user where id = ?", adult);
        assertThat((String) user.get("email")).startsWith("deleted-").endsWith("@deleted.invalid");
        assertThat(user.get("full_name")).isNotEqualTo("Adult Player");
        assertThat(user.get("email_reminders")).isEqualTo(false);

        Map<String, Object> profile = data.jdbc().queryForMap(
                "select first_name, user_id, birth_date from player where id = ?", player);
        assertThat(profile.get("first_name")).isNotEqualTo("Adulto");
        assertThat(profile.get("user_id")).isNull();
        assertThat(profile.get("birth_date").toString()).isEqualTo("2001-01-01");

        assertThat(data.jdbc().queryForObject(
                "select count(*) from refresh_token where user_id = ? and revoked_at is null", Integer.class, adult))
                .isZero();
        assertThat(data.jdbc().queryForObject(
                "select count(*) from availability where event_id = ? and player_id = ?", Integer.class, match, player))
                .isEqualTo(1);
        assertThat(data.jdbc().queryForObject("select count(*) from app_user where email = 'adult@test.com'",
                Integer.class)).isZero();
    }
}
