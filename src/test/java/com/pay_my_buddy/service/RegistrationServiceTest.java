package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private CustomUserDetailsService customUserDetailsService;

    @Mock
    private DefaultAuthenticationEventPublisher authenticationEventPublisher;

    @Mock
    private UserDetails userDetails;

    @InjectMocks
    private RegistrationService registrationService;

    private RegistrationDto registrationDto;

    @BeforeEach
    void setUp() {
        registrationDto = new RegistrationDto("john", "john@test.com", "password123");
    }

    // ========== Tests pour register() ==========

    @Test
    void register_shouldRegisterUserSuccessfully() {
        // Given
        String encodedPassword = "encodedPassword123";

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn(encodedPassword);
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        registrationService.register(registrationDto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername());
        assertEquals("john@test.com", savedUser.getEmail());
        assertEquals(encodedPassword, savedUser.getPassword());
        assertEquals(BigDecimal.valueOf(0), savedUser.getMoney());

        verify(passwordEncoder).encode("password123");
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    @Test
    void register_shouldThrowUsernameAlreadyTakenException_whenUsernameExists() {
        // Given
        when(userRepository.existsByUsername("john")).thenReturn(true);

        // When & Then
        UsernameAlreadyUsedException exception = assertThrows(UsernameAlreadyUsedException.class, () ->
            registrationService.register(registrationDto));

        assertEquals("Username 'john' already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(any());
    }

    @Test
    void register_shouldThrowEmailAlreadyUsedException_whenEmailExists() {
        // Given
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(true);

        // When & Then
        EmailAlreadyUsedException exception = assertThrows(EmailAlreadyUsedException.class, () ->
            registrationService.register(registrationDto));

        assertEquals("Email 'john@test.com'already used", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(any());
    }
}