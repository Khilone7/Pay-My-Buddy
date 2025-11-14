package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyTakenException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CustomUserDetailsService customUserDetailsService;
    private final DefaultAuthenticationEventPublisher authenticationEventPublisher;

    @Transactional
    public void register(RegistrationDto req) {

        boolean emailExists = userRepository.existsByEmail(req.email());
        boolean usernameExists = userRepository.existsByUsername(req.username());

        if (usernameExists){
            throw new UsernameAlreadyTakenException("Username '" + req.username() + "' already exists");
        }
        if (emailExists) {
            throw new EmailAlreadyUsedException("Email '" + req.email() + "'already used");
        }

        User u = new User();
        u.setUsername(req.username());
        u.setEmail(req.email());
        u.setPassword(passwordEncoder.encode(req.password()));
        u.setMoney(BigDecimal.valueOf(0));
        userRepository.save(u);
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(req.username());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
