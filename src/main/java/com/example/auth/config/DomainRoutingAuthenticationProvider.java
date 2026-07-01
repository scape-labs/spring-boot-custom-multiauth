package com.example.auth.config;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

/**
 * Routes authentication to one of two providers based on the email domain:
 *
 *   - username ends with {@code ldapDomain}  →  LDAP bind authentication
 *   - anything else                           →  local JPA / BCrypt
 *
 * The domain suffix is stripped before the credentials are passed to the
 * LDAP provider, so the LDAP search filter (e.g. {@code (uid={0})}) receives
 * just the bare username.
 */
public class DomainRoutingAuthenticationProvider implements AuthenticationProvider {

    private final AuthenticationProvider localProvider;
    private final AuthenticationProvider ldapProvider;
    private final String ldapDomain;

    public DomainRoutingAuthenticationProvider(
            AuthenticationProvider localProvider,
            AuthenticationProvider ldapProvider,
            String ldapDomain) {
        this.localProvider = localProvider;
        this.ldapProvider = ldapProvider;
        this.ldapDomain = ldapDomain.toLowerCase();
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = authentication.getName();
        if (username == null || username.isBlank()) {
            return null;
        }

        if (username.toLowerCase().endsWith(ldapDomain)) {
            // Strip the domain → LDAP gets just the bare uid
            String ldapUsername = username.substring(0, username.length() - ldapDomain.length());
            var ldapToken = new UsernamePasswordAuthenticationToken(
                    ldapUsername, authentication.getCredentials());
            return ldapProvider.authenticate(ldapToken);
        }

        // Not an LDAP domain → local database
        return localProvider.authenticate(authentication);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
