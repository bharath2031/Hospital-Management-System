package com.hospital.security;

import com.hospital.entity.User;
import com.hospital.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Loads user details from the database for Spring Security authentication.
 * Uses systemId as the username for authentication.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String systemId) throws UsernameNotFoundException {
        User user = userRepository.findBySystemId(systemId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + systemId));

        return new org.springframework.security.core.userdetails.User(
                user.getSystemId(),
                user.getPasswordHash(),
                user.getIsActive(),
                true, true, true,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
