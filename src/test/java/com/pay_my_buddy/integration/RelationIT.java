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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RelationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private User john;

    @BeforeEach
    void setUp() {
        // Créer john
        john = new User();
        john.setUsername("john");
        john.setEmail("john@test.com");
        john.setPassword(passwordEncoder.encode("password123"));
        john.setMoney(new BigDecimal("100.00"));
        john.setRelation(new HashSet<>());
        userRepository.save(john);

        // Créer jane
        User jane = new User();
        jane.setUsername("jane");
        jane.setEmail("jane@test.com");
        jane.setPassword(passwordEncoder.encode("password123"));
        jane.setMoney(new BigDecimal("100.00"));
        jane.setRelation(new HashSet<>());
        userRepository.save(jane);

        // Créer bob
        User bob = new User();
        bob.setUsername("bob");
        bob.setEmail("bob@test.com");
        bob.setPassword(passwordEncoder.encode("password123"));
        bob.setMoney(new BigDecimal("100.00"));
        bob.setRelation(new HashSet<>());
        userRepository.save(bob);
    }

    // ========== Tests d'intégration pour les relations ==========

    @Test
    @WithMockUser(username = "john")
    void shouldDisplayRelationPage() throws Exception {
        // When & Then
        mockMvc.perform(get("/relation"))
                .andExpect(status().isOk())
                .andExpect(view().name("relation"));
    }

    @Test
    @WithMockUser(username = "john")
    void shouldAddRelation_successfully() throws Exception {
        // Given
        assertEquals(0, john.getRelation().size());

        // When - John ajoute jane comme relation
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "jane@test.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attribute("success", "Relation jane@test.com ajouté avec succès !"));

        // Then - Vérifier en base que jane est dans les relations de john
        User updatedJohn = userRepository.findByUsername("john").orElseThrow();
        assertEquals(1, updatedJohn.getRelation().size());

        User addedRelation = updatedJohn.getRelation().iterator().next();
        assertEquals("jane", addedRelation.getUsername());
        assertEquals("jane@test.com", addedRelation.getEmail());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldAddMultipleRelations_successfully() throws Exception {
        // Given
        assertEquals(0, john.getRelation().size());

        // When - John ajoute jane
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "jane@test.com"))
                .andExpect(status().is3xxRedirection());

        // When - John ajoute bob
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "bob@test.com"))
                .andExpect(status().is3xxRedirection());

        // Then - Vérifier que john a 2 relations en base
        User updatedJohn = userRepository.findByUsername("john").orElseThrow();
        assertEquals(2, updatedJohn.getRelation().size());

        // Vérifier que jane et bob sont bien dans les relations
        boolean hasJane = updatedJohn.getRelation().stream()
                .anyMatch(u -> u.getUsername().equals("jane"));
        boolean hasBob = updatedJohn.getRelation().stream()
                .anyMatch(u -> u.getUsername().equals("bob"));

        assertTrue(hasJane);
        assertTrue(hasBob);
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotAddRelation_whenFolloweeDoesNotExist() throws Exception {
        // Given
        long relationCountBefore = john.getRelation().size();

        // When - Tenter d'ajouter un email qui n'existe pas
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "unknown@test.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attributeExists("error"));

        // Then - Vérifier qu'aucune relation n'a été ajoutée
        User updatedJohn = userRepository.findByUsername("john").orElseThrow();
        assertEquals(relationCountBefore, updatedJohn.getRelation().size());

        // Vérifier qu'aucun utilisateur avec cet email n'existe
        assertFalse(userRepository.findByEmail("unknown@test.com").isPresent());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotAddDuplicateRelation_whenRelationAlreadyExists() throws Exception {
        // Given - John ajoute jane une première fois
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "jane@test.com"))
                .andExpect(status().is3xxRedirection());

        User johnAfterFirst = userRepository.findByUsername("john").orElseThrow();
        assertEquals(1, johnAfterFirst.getRelation().size());

        // When - John tente d'ajouter jane une deuxième fois
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "jane@test.com"))
                .andExpect(status().is3xxRedirection());

        // Then - Vérifier que jane n'est présente qu'une seule fois (Set empêche les doublons)
        User johnAfterSecond = userRepository.findByUsername("john").orElseThrow();
        assertEquals(1, johnAfterSecond.getRelation().size());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotAddRelation_whenTryingToAddSelf() throws Exception {
        // Given
        int relationCountBefore = john.getRelation().size();

        // When - John tente de s'ajouter lui-même comme relation
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", "john@test.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Vous ne pouvez pas vous ajouter vous-même comme relation."));

        // Then - Vérifier qu'aucune relation n'a été ajoutée
        User updatedJohn = userRepository.findByUsername("john").orElseThrow();
        assertEquals(relationCountBefore, updatedJohn.getRelation().size());

        // Vérifier que john ne s'est pas ajouté lui-même dans ses relations
        boolean hasSelfInRelations = updatedJohn.getRelation().stream()
                .anyMatch(u -> u.getId().equals(updatedJohn.getId()));
        assertFalse(hasSelfInRelations);
    }
}