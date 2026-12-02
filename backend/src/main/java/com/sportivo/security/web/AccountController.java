package com.sportivo.security.web;

import com.sportivo.security.application.AccountService;
import com.sportivo.security.web.dto.AuthDtos.ChangePasswordRequest;
import com.sportivo.security.web.dto.AuthDtos.UpdatePreferencesRequest;
import com.sportivo.security.web.dto.AuthDtos.UserResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Profile and preferences of the authenticated user, and right to erasure (NFR-L1). */
@Tag(name = "Account")
@RestController
@RequestMapping("/api/me")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public UserResponse me() {
        return UserResponse.of(accountService.me(), roles());
    }

    @PatchMapping
    public UserResponse update(@Valid @RequestBody UpdatePreferencesRequest req) {
        return UserResponse.of(accountService.updatePreferences(req.locale(), req.emailReminders(), req.fullName()),
                roles());
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        accountService.changePassword(req.currentPassword(), req.newPassword());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void erase() {
        accountService.eraseMyAccount();
    }

    private List<String> roles() {
        return accountService.principal().roles().stream().map(Enum::name).sorted().toList();
    }
}
