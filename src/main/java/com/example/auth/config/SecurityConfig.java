package com.example.auth.config;

import com.example.auth.local.LocalUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ldap.core.support.BaseLdapPathContextSource;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.ldap.authentication.BindAuthenticator;
import org.springframework.security.ldap.authentication.LdapAuthenticationProvider;
import org.springframework.security.ldap.search.FilterBasedLdapUserSearch;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.ldap-domain:@company.com}")
    private String ldapDomain;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationProvider authProvider)
            throws Exception {
        return http
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/api/me").authenticated()
                        .anyRequest().permitAll()
                )
                .authenticationProvider(authProvider)
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    /**
     * Single provider that wraps a local DaoAuthenticationProvider and an
     * LdapAuthenticationProvider, routing based on the email domain.
     */
    @Bean
    AuthenticationProvider domainRoutingProvider(
            LocalUserDetailsService localUserDetailsService,
            PasswordEncoder passwordEncoder,
            BaseLdapPathContextSource contextSource) {

        // ---- Local: JPA lookup + BCrypt password check ----
        DaoAuthenticationProvider local = new DaoAuthenticationProvider();
        local.setUserDetailsService(localUserDetailsService);
        local.setPasswordEncoder(passwordEncoder);

        // ---- LDAP: bind authentication (search for user DN by uid, then bind) ----
        BindAuthenticator bindAuth = new BindAuthenticator(contextSource);
        bindAuth.setUserSearch(
                new FilterBasedLdapUserSearch("ou=people", "(uid={0})", contextSource));

        LdapAuthenticationProvider ldap = new LdapAuthenticationProvider(bindAuth);

        // Give every LDAP user at least ROLE_USER (adjust to your directory's
        // group attributes, e.g. via an LdapAuthoritiesPopulator, in production).
        ldap.setAuthoritiesMapper(authorities -> {
            List<GrantedAuthority> result = new ArrayList<>(authorities);
            result.add(new SimpleGrantedAuthority("ROLE_USER"));
            return result;
        });

        return new DomainRoutingAuthenticationProvider(local, ldap, ldapDomain);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
