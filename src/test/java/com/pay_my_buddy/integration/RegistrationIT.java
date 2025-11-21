package com.pay_my_buddy.integration;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // ========== Tests d'intégration pour l'inscription ==========

    @Test
    void shouldDisplayRegistrationPage() throws Exception {
        // When & Then
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeExists("registration"));
    }

    @Test
    void shouldRegisterUserSuccessfully_andSaveToDatabase() throws Exception {
        long countBefore = userRepository.count();

        // When - Inscription d'un nouvel utilisateur
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "john@test.com")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("success", "Compte créé."));

        // Then - Vérifications en base de données
        assertEquals(countBefore + 1, userRepository.count());

        Optional<User> userOptional = userRepository.findByUsername("john");
        assertTrue(userOptional.isPresent());

        User user = userOptional.get();
        assertEquals("john", user.getUsername());
        assertEquals("john@test.com", user.getEmail());
        assertEquals(BigDecimal.ZERO, user.getMoney());
        assertNotNull(user.getRelation());
        assertTrue(user.getRelation().isEmpty());

        // Vérifier que le mot de passe est bien encodé (pas en clair)
        assertNotEquals("password123", user.getPassword());
        assertTrue(passwordEncoder.matches("password123", user.getPassword()));
    }

    @Test
    void shouldNotRegisterUser_whenUsernameAlreadyExists() throws Exception {
        // Given - Créer un utilisateur existant en base
        User existingUser = new User();
        existingUser.setUsername("john");
        existingUser.setEmail("existing@test.com");
        existingUser.setPassword(passwordEncoder.encode("password"));
        existingUser.setMoney(BigDecimal.ZERO);
        existingUser.setRelation(new HashSet<>());
        userRepository.save(existingUser);

        long countBefore = userRepository.count();

        // When - Tentative d'inscription avec le même username
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "newemail@test.com")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "username"))
                .andExpect(model().attributeHasFieldErrorCode("registration", "username", "taken"));

        // Then - Vérifier qu'aucun nouvel utilisateur n'a été créé
        assertEquals(countBefore, userRepository.count());

        // Vérifier qu'il n'existe pas d'utilisateur avec le nouvel email
        assertFalse(userRepository.findByEmail("newemail@test.com").isPresent());
    }

    @Test
    void shouldNotRegisterUser_whenEmailAlreadyExists() throws Exception {
        // Given - Créer un utilisateur existant en base
        User existingUser = new User();
        existingUser.setUsername("existinguser");
        existingUser.setEmail("john@test.com");
        existingUser.setPassword(passwordEncoder.encode("password"));
        existingUser.setMoney(BigDecimal.ZERO);
        existingUser.setRelation(new HashSet<>());
        userRepository.save(existingUser);

        long countBefore = userRepository.count();

        // When - Tentative d'inscription avec le même email
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "john@test.com")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "email"))
                .andExpect(model().attributeHasFieldErrorCode("registration", "email", "used"));

        // Then - Vérifier qu'aucun nouvel utilisateur n'a été créé
        assertEquals(countBefore, userRepository.count());

        // Vérifier qu'il n'existe pas d'utilisateur avec le nouveau username
        assertFalse(userRepository.findByUsername("john").isPresent());
    }

    @Test
    void shouldNotRegisterUser_whenValidationFails() throws Exception {
        // Given
        long countBefore = userRepository.count();

        // When - Envoyer des données invalides
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "ab") // Trop court (min 3)
                        .param("email", "invalidemail") // Email invalide
                        .param("password", "pw")) // Trop court (min 3)
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "username"))
                .andExpect(model().attributeHasFieldErrors("registration", "email"))
                .andExpect(model().attributeHasFieldErrors("registration", "password"));

        // Then - Vérifier qu'aucun utilisateur n'a été créé
        assertEquals(countBefore, userRepository.count());
    }
}