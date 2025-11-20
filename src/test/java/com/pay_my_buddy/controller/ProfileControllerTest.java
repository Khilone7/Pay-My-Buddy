package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.ProfileService;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.InvalidPasswordException;
import com.pay_my_buddy.service.exception.InvalidUsernameException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileService profileService;

    // ========== Tests pour GET /profile ==========

    @Test
    @WithMockUser(username = "john")
    void showProfileForm_shouldDisplayProfilePage() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");

        // When & Then
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"))
                .andExpect(model().attribute("profile", instanceOf(ProfileUpdateDto.class)));

        verify(profileService).getEmailByUsername("john");
    }

    // ========== Tests pour POST /profile ==========

    @Test
    @WithMockUser(username = "john")
    void profileUpdate_shouldUpdateProfileSuccessfully() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");

        // When & Then
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "newjohn")
                        .param("email", "newemail@test.com")
                        .param("password", "newpassword"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("success", "Informations mises à jour !"));

        verify(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));
    }

    @Test
    @WithMockUser(username = "john")
    void profileUpdate_shouldHandleInvalidUsernameException() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");
        doThrow(new InvalidUsernameException("Username must be between 3 and 15 characters"))
                .when(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));

        // When & Then
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "ab")
                        .param("email", "")
                        .param("password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("error", "Le nom d'utilisateur doit contenir entre 3 et 15 caractères."))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"));

        verify(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));
    }

    @Test
    @WithMockUser(username = "john")
    void profileUpdate_shouldHandleInvalidPasswordException() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");
        doThrow(new InvalidPasswordException("Password must be between 3 and 30 characters"))
                .when(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));

        // When & Then
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "")
                        .param("email", "")
                        .param("password", "ab"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("error", "Le mot de passe doit contenir entre 3 et 30 caractères."))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"));

        verify(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));
    }

    @Test
    @WithMockUser(username = "john")
    void profileUpdate_shouldHandleUsernameAlreadyUsedException() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");
        doThrow(new UsernameAlreadyUsedException("Username 'existinguser' already exists"))
                .when(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));

        // When & Then
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "existinguser")
                        .param("email", "")
                        .param("password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("error", "Nom d'utilisateur déjà pris."))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"));

        verify(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));
    }

    @Test
    @WithMockUser(username = "john")
    void profileUpdate_shouldHandleEmailAlreadyUsedException() throws Exception {
        // Given
        when(profileService.getEmailByUsername("john")).thenReturn("john@test.com");
        doThrow(new EmailAlreadyUsedException("Email 'existing@test.com' already exists"))
                .when(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));

        // When & Then
        mockMvc.perform(post("/profile")
                        .with(csrf())
                        .param("username", "")
                        .param("email", "existing@test.com")
                        .param("password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("error", "E-mail déjà utilisé."))
                .andExpect(model().attribute("username", "john"))
                .andExpect(model().attribute("email", "john@test.com"));

        verify(profileService).updateProfile(eq("john"), any(ProfileUpdateDto.class));
    }
}