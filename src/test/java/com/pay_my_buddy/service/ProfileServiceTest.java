package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.InvalidPasswordException;
import com.pay_my_buddy.service.exception.InvalidUsernameException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private CustomUserDetailsService customUserDetailsService;

    @Mock
    private UserDetails userDetails;

    @InjectMocks
    private ProfileService profileService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("john");
        user.setEmail("john@test.com");
        user.setPassword("encodedPassword");
        user.setMoney(new BigDecimal("100.00"));
        user.setRelation(new HashSet<>());

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ========== Tests pour updateProfile() - Cas nominaux ==========

    @Test
    void updateProfile_shouldUpdateAllFieldsSuccessfully() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("newjohn", "newemail@test.com", "newpassword");
        String encodedPassword = "newEncodedPassword";

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("newjohn")).thenReturn(false);
        when(userRepository.existsByEmail("newemail@test.com")).thenReturn(false);
        when(passwordEncoder.encode("newpassword")).thenReturn(encodedPassword);
        when(customUserDetailsService.loadUserByUsername("newjohn")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("newjohn", savedUser.getUsername());
        assertEquals("newemail@test.com", savedUser.getEmail());
        assertEquals(encodedPassword, savedUser.getPassword());

        verify(passwordEncoder).encode("newpassword");
        verify(customUserDetailsService).loadUserByUsername("newjohn");
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void updateProfile_shouldUpdateOnlyUsername() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("newjohn", "", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("newjohn")).thenReturn(false);
        when(customUserDetailsService.loadUserByUsername("newjohn")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("newjohn", savedUser.getUsername());
        assertEquals("john@test.com", savedUser.getEmail()); // Inchangé
        assertEquals("encodedPassword", savedUser.getPassword()); // Inchangé

        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService).loadUserByUsername("newjohn");
    }

    @Test
    void updateProfile_shouldUpdateOnlyEmail() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "newemail@test.com", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("newemail@test.com")).thenReturn(false);
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername()); // Inchangé
        assertEquals("newemail@test.com", savedUser.getEmail());
        assertEquals("encodedPassword", savedUser.getPassword()); // Inchangé

        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    @Test
    void updateProfile_shouldUpdateOnlyPassword() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "", "newpassword");
        String encodedPassword = "newEncodedPassword";

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpassword")).thenReturn(encodedPassword);
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername()); // Inchangé
        assertEquals("john@test.com", savedUser.getEmail()); // Inchangé
        assertEquals(encodedPassword, savedUser.getPassword());

        verify(passwordEncoder).encode("newpassword");
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    @Test
    void updateProfile_shouldNotUpdateAnything_whenAllFieldsAreBlank() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername());
        assertEquals("john@test.com", savedUser.getEmail());
        assertEquals("encodedPassword", savedUser.getPassword());

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).existsByUsername(any());
        verify(userRepository, never()).existsByEmail(any());
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    @Test
    void updateProfile_shouldNotThrowException_whenUsernameIsSameAsCurrent() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("john", "", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        verify(userRepository, never()).existsByUsername("john"); // Pas de vérification car même username
        verify(userRepository).save(user);
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    @Test
    void updateProfile_shouldNotThrowException_whenEmailIsSameAsCurrent() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "john@test.com", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);

        // When
        profileService.updateProfile("john", dto);

        // Then
        verify(userRepository, never()).existsByEmail("john@test.com"); // Pas de vérification car même email
        verify(userRepository).save(user);
        verify(customUserDetailsService).loadUserByUsername("john");
    }

    // ========== Tests pour updateProfile() - Cas d'erreur ==========

    @Test
    void updateProfile_shouldThrowEntityNotFoundException_whenUserNotFound() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("newjohn", "", "");
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            profileService.updateProfile("unknown", dto);
        });

        assertTrue(exception.getMessage().contains("User not found with username: unknown"));
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowUsernameAlreadyUsedException_whenUsernameExists() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("existinguser", "", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("existinguser")).thenReturn(true);

        // When & Then
        UsernameAlreadyUsedException exception = assertThrows(UsernameAlreadyUsedException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Username 'existinguser' already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowEmailAlreadyUsedException_whenEmailExists() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "existing@test.com", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("existing@test.com")).thenReturn(true);

        // When & Then
        EmailAlreadyUsedException exception = assertThrows(EmailAlreadyUsedException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Email 'existing@test.com' already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowInvalidUsernameException_whenUsernameTooShort() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("ab", "", "");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        // When & Then
        InvalidUsernameException exception = assertThrows(InvalidUsernameException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Username must be between 3 and 15 characters", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowInvalidUsernameException_whenUsernameTooLong() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("abcdefghijklmnop", "", ""); // 16 caractères

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        // When & Then
        InvalidUsernameException exception = assertThrows(InvalidUsernameException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Username must be between 3 and 15 characters", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowInvalidPasswordException_whenPasswordTooShort() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "", "ab");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        // When & Then
        InvalidPasswordException exception = assertThrows(InvalidPasswordException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Password must be between 3 and 30 characters", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    void updateProfile_shouldThrowInvalidPasswordException_whenPasswordTooLong() {
        // Given
        ProfileUpdateDto dto = new ProfileUpdateDto("", "", "a".repeat(31)); // 31 caractères

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        // When & Then
        InvalidPasswordException exception = assertThrows(InvalidPasswordException.class, () -> {
            profileService.updateProfile("john", dto);
        });

        assertEquals("Password must be between 3 and 30 characters", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(customUserDetailsService, never()).loadUserByUsername(anyString());
    }

    // ========== Tests pour getEmailByUsername() ==========

    @Test
    void getEmailByUsername_shouldReturnEmailSuccessfully() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        // When
        String email = profileService.getEmailByUsername("john");

        // Then
        assertEquals("john@test.com", email);
    }

    @Test
    void getEmailByUsername_shouldThrowEntityNotFoundException_whenUserNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            profileService.getEmailByUsername("unknown");
        });

        assertTrue(exception.getMessage().contains("User not found with username: unknown"));
    }
}