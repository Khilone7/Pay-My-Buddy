package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.RelationService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RelationController.class)
class RelationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RelationService relationService;

    // ========== Tests pour GET /relation ==========

    @Test
    @WithMockUser(username = "john")
    void showAddFriendForm_shouldDisplayRelationPage() throws Exception {
        // When & Then
        mockMvc.perform(get("/relation"))
                .andExpect(status().isOk())
                .andExpect(view().name("relation"));
    }

    // ========== Tests pour POST /relation ==========

    @Test
    @WithMockUser(username = "john")
    void addRelation_shouldAddRelationSuccessfully() throws Exception {
        // Given
        String email = "jane@test.com";

        // When & Then
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", email))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attribute("success", "Relation " + email + " ajouté avec succès !"));

        verify(relationService).addRelation(email, "john");
    }

    @Test
    @WithMockUser(username = "john")
    void addRelation_shouldHandleEntityNotFoundException_whenFollowerNotFound() throws Exception {
        // Given
        String email = "jane@test.com";
        doThrow(new EntityNotFoundException("Follower not found with username: john"))
                .when(relationService).addRelation(email, "john");

        // When & Then
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", email))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attribute("error", "Follower not found with username: john"));

        verify(relationService).addRelation(email, "john");
    }

    @Test
    @WithMockUser(username = "john")
    void addRelation_shouldHandleEntityNotFoundException_whenFolloweeNotFound() throws Exception {
        // Given
        String email = "unknown@test.com";
        doThrow(new EntityNotFoundException("Aucun utilisateur avec l'adresse: " + email))
                .when(relationService).addRelation(email, "john");

        // When & Then
        mockMvc.perform(post("/relation")
                        .with(csrf())
                        .param("email", email))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/relation"))
                .andExpect(flash().attribute("error", "Aucun utilisateur avec l'adresse: " + email));

        verify(relationService).addRelation(email, "john");
    }
}