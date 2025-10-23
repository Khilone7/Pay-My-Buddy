package com.pay_my_buddy.service;

import com.pay_my_buddy.model.User;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.service.Dto.RegistrationDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyTakenException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public void register(RegistrationDto req) {
        if (userRepository.existsByUsername(req.username()))
            throw new UsernameAlreadyTakenException("Username '" + req.username() + "' already exists");

        if (userRepository.existsByEmail(req.email()))
            throw new EmailAlreadyUsedException("Email '" + req.email() + "'already used");

        User u = new User();
        u.setUsername(req.username());
        u.setEmail(req.email());
        u.setPassword(passwordEncoder.encode(req.password()));

        userRepository.save(u);
    }
}
