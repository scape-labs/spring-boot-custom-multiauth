package com.example.auth.local;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads users from the local JPA database.
 * Used by the local (DaoAuthenticationProvider) side of the router.
 */
@Service
public class LocalUserDetailsService implements UserDetailsService {

    private final LocalUserRepository userRepository;

    public LocalUserDetailsService(LocalUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(SecurityUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Local user not found: " + username));
    }
}
