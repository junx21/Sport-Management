package com.sportivo.security.web.dto;

import com.sportivo.security.application.AuthTokens;
import com.sportivo.security.application.UserView;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response bodies of the security module. Entities are never returned. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 100) String fullName,
            @Pattern(regexp = "es|en") String locale) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record AuthResponse(String accessToken, String tokenType, long expiresIn, String refreshToken,
                               UserResponse user) {

        public static AuthResponse of(AuthTokens t) {
            return new AuthResponse(t.accessToken(), "Bearer", t.expiresInSeconds(), t.refreshToken(),
                    UserResponse.of(t.user(), t.roles().stream().map(Enum::name).sorted().toList()));
        }
    }

    public record UserResponse(Long id, String email, String fullName, String locale, boolean emailReminders,
                               List<String> roles) {

        public static UserResponse of(UserView u, List<String> roles) {
            return new UserResponse(u.id(), u.email(), u.fullName(), u.locale(), u.emailReminders(), roles);
        }
    }

    public record UpdatePreferencesRequest(@Pattern(regexp = "es|en") String locale, Boolean emailReminders,
                                           @Size(max = 100) String fullName) {
    }

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 8, max = 72) String newPassword) {
    }
}
