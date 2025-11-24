package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.RegistrationService;
import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RegistrationController.class)
@AutoConfigureMockMvc(addFilters = false)
class RegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationService registrationService;

    // ========== Tests pour GET /register ==========

    @Test
    void showRegistrationForm_shouldDisplayRegistrationPage() throws Exception {
        // When & Then
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attribute("registration", instanceOf(RegistrationDto.class)));
    }

    // ========== Tests pour POST /register ==========

    @Test
    void userRegistration_shouldRegisterUserSuccessfully() throws Exception {
        // When & Then
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "john@test.com")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("success", "Compte créé."));

        verify(registrationService).register(any(RegistrationDto.class));
    }

    @Test
    void userRegistration_shouldReturnRegistrationView_whenValidationErrors() throws Exception {
        // When & Then - Envoi de données invalides (username trop court, email invalide)
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "ab") // Trop court
                        .param("email", "invalidemail") // Email invalide
                        .param("password", "pass"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "username"))
                .andExpect(model().attributeHasFieldErrors("registration", "email"));

        // Le service ne devrait pas être appelé en cas d'erreurs de validation
        verify(registrationService, never()).register(any());
    }

    @Test
    void userRegistration_shouldHandleUsernameAlreadyUsedException() throws Exception {
        // Given
        doThrow(new UsernameAlreadyUsedException("Username 'john' already exists"))
                .when(registrationService).register(any(RegistrationDto.class));

        // When & Then
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "john@test.com")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "username"))
                .andExpect(model().attributeHasFieldErrorCode("registration", "username", "taken"));

        verify(registrationService).register(any(RegistrationDto.class));
    }

    @Test
    void userRegistration_shouldHandleEmailAlreadyUsedException() throws Exception {
        // Given
        doThrow(new EmailAlreadyUsedException("Email 'john@test.com' already used"))
                .when(registrationService).register(any(RegistrationDto.class));

        // When & Then
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "john")
                        .param("email", "john@test.com")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("registration", "email"))
                .andExpect(model().attributeHasFieldErrorCode("registration", "email", "used"));

        verify(registrationService).register(any(RegistrationDto.class));
    }
}