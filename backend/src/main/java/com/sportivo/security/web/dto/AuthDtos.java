package com.sportivo.security.web.dto;

import com.sportivo.security.domain.PasswordPolicy;
import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.security.application.AuthTokens;
import com.sportivo.security.application.UserView;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response bodies of the security module. Entities are never returned. */
public interface AuthDtos {


    record RegisterRequest(
            @NotBlank @Email @Size(max = FieldLimits.EMAIL) String email,
            @NotBlank @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH) String password,
            @NotBlank @Size(max = FieldLimits.NAME) String fullName,
            @Pattern(regexp = "es|en") String locale) {
    }

    record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    record RefreshRequest(@NotBlank String refreshToken) {
    }

    record AuthResponse(String accessToken, String tokenType, long expiresIn, String refreshToken,
                               UserResponse user) {

        public static AuthResponse of(AuthTokens t) {
            return new AuthResponse(t.accessToken(), "Bearer", t.expiresInSeconds(), t.refreshToken(),
                    UserResponse.of(t.user(), t.roles().stream().map(Enum::name).sorted().toList()));
        }
    }

    record UserResponse(Long id, String email, String fullName, String locale, boolean emailReminders,
                               List<String> roles) {

        public static UserResponse of(UserView u, List<String> roles) {
            return new UserResponse(u.id(), u.email(), u.fullName(), u.locale(), u.emailReminders(), roles);
        }
    }

    record UpdatePreferencesRequest(@Pattern(regexp = "es|en") String locale, Boolean emailReminders,
                                           @Size(max = FieldLimits.NAME) String fullName) {
    }

    record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = PasswordPolicy.MIN_LENGTH,
                                                max = PasswordPolicy.MAX_LENGTH) String newPassword) {
    }
}
