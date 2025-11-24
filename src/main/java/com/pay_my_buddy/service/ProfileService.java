package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.InvalidPasswordException;
import com.pay_my_buddy.service.exception.InvalidUsernameException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Handles user profile updates and ensures the security context is refreshed after changes.
 * <p>
 * Validates username and password constraints, enforces uniqueness for username and email,
 * and updates the authenticated principal after persisting changes.
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CustomUserDetailsService customUserDetailsService;

    /**
     * Updates the profile of the user identified by currentUsername using the provided data.
     * <p>
     * Performs validation on username and password, checks uniqueness of username and email,
     * persists changes and updates the Spring Security authentication to reflect the new credentials.
     *
     * @param currentUsername the username of the user to update
     * @param newProfile      the DTO containing new username, email and/or password
     * @throws EntityNotFoundException      if the user cannot be found by currentUsername
     * @throws InvalidUsernameException     if the provided username does not meet length constraints
     * @throws UsernameAlreadyUsedException if the new username is already taken by another user
     * @throws EmailAlreadyUsedException    if the new email is already taken by another user
     * @throws InvalidPasswordException     if the provided password does not meet length constraints
     */
    public void updateProfile(String currentUsername, ProfileUpdateDto newProfile) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + currentUsername));

        if (!newProfile.username().isBlank()) {
            validateUsername(newProfile.username());
            String newUsername = newProfile.username();
            boolean usernameChanged = !newUsername.equals(user.getUsername());

            if (usernameChanged && userRepository.existsByUsername(newUsername)) {
                throw new UsernameAlreadyUsedException("Username '" + newUsername + "' already exists");
            }
            user.setUsername(newUsername);
        }

        if (!newProfile.email().isBlank()) {
            String newEmail = newProfile.email();
            boolean emailChanged = !newEmail.equals(user.getEmail());

            if (emailChanged && userRepository.existsByEmail(newEmail)) {
                throw new EmailAlreadyUsedException("Email '" + newEmail + "' already exists");
            }
            user.setEmail(newEmail);
        }

        if (!newProfile.password().isBlank()) {
            validatePassword(newProfile.password());
            user.setPassword(passwordEncoder.encode(newProfile.password()));
        }

        userRepository.save(user);

        //refresh authentication
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(user.getUsername());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void validateUsername(String username) {
        if (username.length() < 3 || username.length() > 15) {
            throw new InvalidUsernameException("Username must be between 3 and 15 characters");
        }
    }

    private void validatePassword(String password) {
        if (password.length() < 3 || password.length() > 30) {
            throw new InvalidPasswordException("Password must be between 3 and 30 characters");
        }
    }

    /**
     * Returns the email address for the user identified by username.
     * <p>
     * Fetches the user entity and returns its email, throwing if the user does not exist.
     *
     * @param username the username whose email is requested
     * @return the email address associated with the given username
     * @throws EntityNotFoundException if no user exists for the provided username
     */
    public String getEmailByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        return user.getEmail();
    }
}
