package com.example.auth;

import com.example.auth.local.LocalUser;
import com.example.auth.local.LocalUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class MultiAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(MultiAuthApplication.class, args);
    }

    /**
     * Seeds two local (non-LDAP) users so you can test the local path immediately.
     *   bob   / localpass   → ROLE_USER
     *   admin / adminpass   → ROLE_USER, ROLE_ADMIN
     */
    @Bean
    CommandLineRunner seedLocalUsers(LocalUserRepository repo, PasswordEncoder encoder) {
        return args -> {
            repo.save(new LocalUser("bob", encoder.encode("localpass"), "USER"));
            repo.save(new LocalUser("admin", encoder.encode("adminpass"), "USER,ADMIN"));
        };
    }
}
