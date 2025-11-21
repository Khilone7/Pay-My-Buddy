package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads application users and exposes them as Spring Security UserDetails.
 * <p>
 * Retrieves User entities from the repository and adapts them to the framework's
 * UserDetails model for authentication purposes.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Loads a user by its username and returns corresponding UserDetails.
     * <p>
     * Throws UsernameNotFoundException when no matching user is found.
     *
     * @param username the username to locate
     * @return UserDetails representing the located user
     * @throws UsernameNotFoundException if the user cannot be found
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User u = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return org.springframework.security.core.userdetails.User
                .withUsername(u.getUsername())
                .password(u.getPassword())
                .build();
    }
}
