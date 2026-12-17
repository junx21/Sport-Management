package com.sportivo.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-01, NFR-S2 and NFR-S4. */
class AuthIntegrationTest extends PostgresIntegrationTest {

    private ResultActions postJson(String url, Object body) throws Exception {
        return mvc.perform(withBody(post(url), body));
    }

    private JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    @Test
    void registerLoginAndUseTheToken() throws Exception {
        postJson("/api/auth/register", Map.of("email", "Ana@Test.com", "password", "Secret123",
                "fullName", "Ana", "locale", "en"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("ana@test.com"))
                .andExpect(jsonPath("$.expiresIn").value(3600));

        long t0 = System.nanoTime();
        JsonNode login = body(postJson("/api/auth/login", Map.of("email", "ana@test.com", "password", "Secret123"))
                .andExpect(status().isOk()));
        System.out.printf("[measure] IT-01: login answered in %d ms (BCrypt cost 10 included)%n",
                (System.nanoTime() - t0) / 1_000_000);
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + login.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ana"))
                .andExpect(jsonPath("$.locale").value("en"));
    }

    @Test
    void passwordsAreStoredWithBcryptCost10() throws Exception {
        postJson("/api/auth/register", Map.of("email", "b@test.com", "password", "Secret123", "fullName", "B"))
                .andExpect(status().isCreated());
        String hash = data.jdbc().queryForObject("select password_hash from app_user where email = 'b@test.com'",
                String.class);
        assertThat(hash).hasSize(60).startsWith("$2a$10$");
    }

    @Test
    void weakPasswordsAndDuplicatedEmailsAreRejected() throws Exception {
        postJson("/api/auth/register", Map.of("email", "c@test.com", "password", "onlyletters", "fullName", "C"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));
        data.user("c@test.com");
        postJson("/api/auth/register", Map.of("email", "C@TEST.com", "password", "Secret123", "fullName", "C"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void wrongPasswordGivesAGenericErrorAndFiveFailuresLockTheAccount() throws Exception {
        data.user("d@test.com");
        for (int i = 0; i < 5; i++) {
            postJson("/api/auth/login", Map.of("email", "d@test.com", "password", "Wrong1234"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid e-mail or password."));
        }
        postJson("/api/auth/login", Map.of("email", "d@test.com", "password", TestData.PASSWORD))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
        postJson("/api/auth/login", Map.of("email", "nobody@test.com", "password", "Wrong1234"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokensRotateAndReuseClosesEverySession() throws Exception {
        data.user("e@test.com");
        JsonNode login = body(postJson("/api/auth/login", Map.of("email", "e@test.com", "password", TestData.PASSWORD)));
        String first = login.get("refreshToken").asText();

        JsonNode refreshed = body(postJson("/api/auth/refresh", Map.of("refreshToken", first)).andExpect(status().isOk()));
        String second = refreshed.get("refreshToken").asText();
        assertThat(second).isNotEqualTo(first);

        // the first token was already used: it looks stolen, so all sessions are revoked
        postJson("/api/auth/refresh", Map.of("refreshToken", first)).andExpect(status().isUnauthorized());
        postJson("/api/auth/refresh", Map.of("refreshToken", second)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        data.user("f@test.com");
        String refresh = body(postJson("/api/auth/login", Map.of("email", "f@test.com", "password", TestData.PASSWORD)))
                .get("refreshToken").asText();
        postJson("/api/auth/logout", Map.of("refreshToken", refresh)).andExpect(status().isNoContent());
        postJson("/api/auth/refresh", Map.of("refreshToken", refresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        mvc.perform(get("/api/teams/mine")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/teams/mine").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void rolesAreDerivedFromRelationships() throws Exception {
        var team = data.fullTeam(1);
        mvc.perform(getAs(team.coach(), "/api/me")).andExpect(jsonPath("$.roles[0]").value("COACH"));
        mvc.perform(getAs(team.parent(), "/api/me")).andExpect(jsonPath("$.roles[0]").value("PARENT"));
        mvc.perform(getAs(team.manager(), "/api/me")).andExpect(jsonPath("$.roles[0]").value("MANAGER"));
    }

    @Test
    void corsIsLimitedToTheFrontEndAndSecurityHeadersAreSent() throws Exception {
        mvc.perform(options("/api/auth/login").header("Origin", "https://sportivo.test")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://sportivo.test"));
        mvc.perform(options("/api/auth/login").header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/teams/mine").secure(true))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")));
    }

    @Test
    void preferencesAndPasswordCanBeChanged() throws Exception {
        long id = data.user("g@test.com");
        mvc.perform(patchAs(id, Map.of("locale", "en", "emailReminders", false), "/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailReminders").value(false));
        mvc.perform(postAs(id, Map.of("currentPassword", "bad", "newPassword", "NewSecret1"), "/api/me/password"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(postAs(id, Map.of("currentPassword", TestData.PASSWORD, "newPassword", "NewSecret1"),
                "/api/me/password")).andExpect(status().isNoContent());
        postJson("/api/auth/login", Map.of("email", "g@test.com", "password", "NewSecret1")).andExpect(status().isOk());
    }

    @Test
    void rightToErasureAnonymisesTheAccount() throws Exception {
        long id = data.user("h@test.com", "Hugo");
        data.jdbc().update("insert into player (user_id, first_name, last_name, birth_date) values (?, 'Hugo', 'Pérez', '2000-01-02')", id);
        mvc.perform(deleteAs(id, "/api/me")).andExpect(status().isNoContent());
        assertThat(data.jdbc().queryForObject("select full_name from app_user where id = ?", String.class, id))
                .isEqualTo("Deleted user");
        assertThat(data.jdbc().queryForObject("select first_name from player where user_id is null", String.class))
                .isEqualTo("Deleted");
        postJson("/api/auth/login", Map.of("email", "h@test.com", "password", TestData.PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openApiContractIsPublished() throws Exception {
        mvc.perform(get("/v3/api-docs").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Sportivo API"));
    }
}
