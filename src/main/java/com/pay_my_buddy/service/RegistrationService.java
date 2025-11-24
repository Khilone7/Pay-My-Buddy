package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Registers new users and establishes authentication for them.
 * <p>
 * The service enforces unique username and email constraints, encodes the password,
 * initializes the user's balance and sets the Spring Security authentication on success.
 */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CustomUserDetailsService customUserDetailsService;

    /**
     * Registers a new user using the provided RegistrationDto.
     * <p>
     * Throws UsernameAlreadyUsedException or EmailAlreadyUsedException if a duplicate is detected.
     * On success, the new user is persisted with an encoded password and authenticated in the security context.
     *
     * @param req registration data containing username, email and password
     * @throws UsernameAlreadyUsedException if the username already exists
     * @throws EmailAlreadyUsedException if the email already exists
     */
    @Transactional
    public void register(RegistrationDto req) {

        boolean usernameExists = userRepository.existsByUsername(req.username());
        boolean emailExists = userRepository.existsByEmail(req.email());

        if (usernameExists){
            throw new UsernameAlreadyUsedException("Username '" + req.username() + "' already exists");
        }
        if (emailExists) {
            throw new EmailAlreadyUsedException("Email '" + req.email() + "' already used");
        }

        User u = new User();
        u.setUsername(req.username());
        u.setEmail(req.email());
        u.setPassword(passwordEncoder.encode(req.password()));
        u.setMoney(BigDecimal.valueOf(0));
        userRepository.save(u);

        // authenticate new user in security context
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(req.username());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
