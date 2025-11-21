package com.pay_my_buddy.integration;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private User user;

    @BeforeEach
    void setUp() {
        // Créer l'utilisateur john
        user = new User();
        user.setUsername("john");
        user.setEmail("john@test.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setMoney(new BigDecimal("100.00"));
        user.setRelation(new HashSet<>());
        userRepository.save(user);
    }

    // ========== Tests d'intégration pour le profil ==========

    @Test
    @WithMockUser(username = "john")
    void shouldDisplayProfilePage_withCurrentUserInfo() throws Exception {
        // When & Then - Vérifier que la page s'affiche avec les bonnes infos
        var result = mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeExists("username"))
                .andExpect(model().attributeExists("email"))
                .andExpect(model().attributeExists("profile"))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"))
                .andReturn();

        // Vérifier que le modèle contient bien les informations affichées
        String modelAsString = Objects.requireNonNull(result.getModelAndView()).getModel().toString();
        assertTrue(modelAsString.contains("john"));
        assertTrue(modelAsString.contains("john@test.com"));
    }

    @Test
    @WithMockUser(username = "john")
    void shouldUpdateAllFields_successfully() throws Exception {
        // Given
        String newUsername = "johndoe";
        String newEmail = "johndoe@test.com";
        String newPassword = "newpassword123";

        // When - Modifier tous les champs
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", newUsername)
                        .param("email", newEmail)
                        .param("password", newPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("success", "Informations mises à jour !"));

        // Then - Vérifier en base
        User updatedUser = userRepository.findByUsername(newUsername).orElseThrow();
        assertEquals(newUsername, updatedUser.getUsername());
        assertEquals(newEmail, updatedUser.getEmail());

        // Vérifier que le nouveau password est encodé
        assertNotEquals(newPassword, updatedUser.getPassword());
        assertTrue(passwordEncoder.matches(newPassword, updatedUser.getPassword()));

        // Vérifier que l'ancien password ne fonctionne plus
        assertFalse(passwordEncoder.matches("password123", updatedUser.getPassword()));

        // Vérifier que l'ancien username n'existe plus
        assertFalse(userRepository.findByUsername("john").isPresent());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldUpdateOnlyUsername() throws Exception {
        // Given
        String newUsername = "johndoe";
        String originalEmail = user.getEmail();
        String originalPassword = user.getPassword();

        // When - Modifier uniquement le username
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", newUsername)
                        .param("email", "")
                        .param("password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Then - Vérifier en base
        User updatedUser = userRepository.findByUsername(newUsername).orElseThrow();
        assertEquals(newUsername, updatedUser.getUsername());
        assertEquals(originalEmail, updatedUser.getEmail()); // Inchangé
        assertEquals(originalPassword, updatedUser.getPassword()); // Inchangé

        // Vérifier que l'ancien username n'existe plus
        assertFalse(userRepository.findByUsername("john").isPresent());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldUpdateOnlyEmail() throws Exception {
        // Given
        String newEmail = "newemail@test.com";
        String originalUsername = user.getUsername();
        String originalPassword = user.getPassword();

        // When - Modifier uniquement l'email
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "")
                        .param("email", newEmail)
                        .param("password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Then - Vérifier en base
        User updatedUser = userRepository.findByUsername(originalUsername).orElseThrow();
        assertEquals(originalUsername, updatedUser.getUsername()); // Inchangé
        assertEquals(newEmail, updatedUser.getEmail());
        assertEquals(originalPassword, updatedUser.getPassword()); // Inchangé

        // Vérifier que l'ancien email n'existe plus
        assertFalse(userRepository.findByEmail("john@test.com").isPresent());

        // Vérifier que le nouvel email existe
        assertTrue(userRepository.findByEmail(newEmail).isPresent());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldUpdateOnlyPassword() throws Exception {
        // Given
        String newPassword = "newpassword456";
        String originalUsername = user.getUsername();
        String originalEmail = user.getEmail();
        String originalPassword = user.getPassword();

        // When - Modifier uniquement le password
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "")
                        .param("email", "")
                        .param("password", newPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Then - Vérifier en base
        User updatedUser = userRepository.findByUsername(originalUsername).orElseThrow();
        assertEquals(originalUsername, updatedUser.getUsername()); // Inchangé
        assertEquals(originalEmail, updatedUser.getEmail()); // Inchangé

        // Vérifier que le password a changé
        assertNotEquals(originalPassword, updatedUser.getPassword());

        // Vérifier que le nouveau password est encodé et fonctionne
        assertNotEquals(newPassword, updatedUser.getPassword());
        assertTrue(passwordEncoder.matches(newPassword, updatedUser.getPassword()));

        // Vérifier que l'ancien password ne fonctionne plus
        assertFalse(passwordEncoder.matches("password123", updatedUser.getPassword()));
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotUpdateUsername_whenAlreadyTaken() throws Exception {
        // Given - Créer un deuxième utilisateur
        User otherUser = new User();
        otherUser.setUsername("jane");
        otherUser.setEmail("jane@test.com");
        otherUser.setPassword(passwordEncoder.encode("password"));
        otherUser.setMoney(BigDecimal.ZERO);
        otherUser.setRelation(new HashSet<>());
        userRepository.save(otherUser);

        String originalUsername = user.getUsername();
        String originalEmail = user.getEmail();

        // When - Tenter de prendre le username de jane
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "jane")
                        .param("email", "")
                        .param("password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeExists("error"));

        // Then - Vérifier que rien n'a changé en base
        User unchangedUser = userRepository.findByUsername(originalUsername).orElseThrow();
        assertEquals(originalUsername, unchangedUser.getUsername());
        assertEquals(originalEmail, unchangedUser.getEmail());

        // Vérifier que jane existe toujours
        assertTrue(userRepository.findByUsername("jane").isPresent());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotUpdateEmail_whenAlreadyTaken() throws Exception {
        // Given - Créer un deuxième utilisateur
        User otherUser = new User();
        otherUser.setUsername("jane");
        otherUser.setEmail("jane@test.com");
        otherUser.setPassword(passwordEncoder.encode("password"));
        otherUser.setMoney(BigDecimal.ZERO);
        otherUser.setRelation(new HashSet<>());
        userRepository.save(otherUser);

        String originalUsername = user.getUsername();
        String originalEmail = user.getEmail();

        // When - Tenter de prendre l'email de jane
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "")
                        .param("email", "jane@test.com")
                        .param("password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeExists("error"));

        // Then - Vérifier que rien n'a changé en base
        User unchangedUser = userRepository.findByUsername(originalUsername).orElseThrow();
        assertEquals(originalUsername, unchangedUser.getUsername());
        assertEquals(originalEmail, unchangedUser.getEmail());

        // Vérifier que l'email de jane existe toujours
        assertTrue(userRepository.findByEmail("jane@test.com").isPresent());
    }
}