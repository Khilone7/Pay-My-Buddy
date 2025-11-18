package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public void updateProfile(String currentUsername, ProfileUpdateDto newProfile) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + currentUsername));

        boolean modifyUsername = !newProfile.username().isBlank();
        boolean modifyEmail = !newProfile.email().isBlank();
        boolean modifyPassword = !newProfile.password().isBlank();

        String newUsername = modifyUsername ? newProfile.username() : user.getUsername();
        String newEmail = modifyEmail ? newProfile.email() : user.getEmail();

        if (modifyPassword) {
            user.setPassword(passwordEncoder.encode(newProfile.password()));
        }
        user.setUsername(newUsername);
        user.setEmail(newEmail);
        userRepository.save(user);
    }

    public String getEmailByUsername(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        return user.getEmail();
    }
}
