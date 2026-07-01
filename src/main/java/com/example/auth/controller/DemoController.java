package com.example.auth.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Simple endpoint to verify which authentication path was used.
 *
 * Try with:
 *   curl -u bob:localpass             http://localhost:8080/api/me   (local)
 *   curl -u john@company.com:ldappass http://localhost:8080/api/me   (LDAP)
 */
@RestController
public class DemoController {

    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication auth) {
        return Map.of(
                "username", auth.getName(),
                "authorities", auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList(),
                "authenticated", auth.isAuthenticated()
        );
    }
}
