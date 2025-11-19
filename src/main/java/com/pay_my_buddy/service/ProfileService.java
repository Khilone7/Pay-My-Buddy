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

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CustomUserDetailsService customUserDetailsService;

    public boolean updateProfile(String currentUsername, ProfileUpdateDto newProfile) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + currentUsername));

        boolean usernameChanged = false;

        if (!newProfile.username().isBlank()) {
            validateUsername(newProfile.username());
            String newUsername = newProfile.username();
            usernameChanged = !newUsername.equals(user.getUsername());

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

        UserDetails userDetails = customUserDetailsService.loadUserByUsername(user.getUsername());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return usernameChanged;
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

    public String getEmailByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        return user.getEmail();
    }
}
