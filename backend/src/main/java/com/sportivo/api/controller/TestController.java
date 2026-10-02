package com.sportivo.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test")
public class TestController {

    @GetMapping("/all")
    public ResponseEntity<String> allAccess() {
        return ResponseEntity.ok("Public Content.");
    }

    @GetMapping("/user")
    @PreAuthorize("hasAnyRole('MANAGER', 'PLAYER', 'PARENT')")
    public ResponseEntity<String> userAccess() {
        return ResponseEntity.ok("User Content (Any authenticated role).");
    }

    @GetMapping("/manager")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<String> managerAccess() {
        return ResponseEntity.ok("Manager Board.");
    }

    @GetMapping("/player")
    @PreAuthorize("hasRole('PLAYER')")
    public ResponseEntity<String> playerAccess() {
        return ResponseEntity.ok("Player Board.");
    }
    
    @GetMapping("/parent")
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<String> parentAccess() {
        return ResponseEntity.ok("Parent Board.");
    }
}
