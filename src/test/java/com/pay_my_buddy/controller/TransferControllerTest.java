package com.pay_my_buddy.controller;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.TransferService;
import com.pay_my_buddy.service.dto.TransactionHistoryDTO;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransferController.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    // ========== Tests pour GET /transfer ==========

    @Test
    @WithMockUser(username = "john")
    void showTransferForm_shouldDisplayTransferPage() throws Exception {
        // Given
        User relation1 = new User();
        relation1.setId(1L);
        relation1.setUsername("jane");

        User relation2 = new User();
        relation2.setId(2L);
        relation2.setUsername("bob");

        Set<User> relations = new HashSet<>(Set.of(relation1, relation2));

        TransactionHistoryDTO transaction1 = new TransactionHistoryDTO("jane", "Remboursement", new BigDecimal("50.00"), "Sent");
        TransactionHistoryDTO transaction2 = new TransactionHistoryDTO("bob", "Cadeau", new BigDecimal("20.00"), "Received");
        List<TransactionHistoryDTO> transactions = List.of(transaction1, transaction2);

        when(transferService.getRelationByUser("john")).thenReturn(relations);
        when(transferService.getLastTransactionsByUser("john")).thenReturn(transactions);

        // When & Then
        mockMvc.perform(get("/transfer"))
                .andExpect(status().isOk())
                .andExpect(view().name("transfer"))
                .andExpect(model().attribute("relations", instanceOf(Set.class)))
                .andExpect(model().attribute("relations", hasSize(2)))
                .andExpect(model().attribute("transactions", instanceOf(List.class)))
                .andExpect(model().attribute("transactions", hasSize(2)));

        verify(transferService).getRelationByUser("john");
        verify(transferService).getLastTransactionsByUser("john");
    }

    // ========== Tests pour POST /transfer ==========

    @Test
    @WithMockUser(username = "john")
    void userTransfer_shouldTransferMoneySuccessfully() throws Exception {
        // Given
        BigDecimal amount = new BigDecimal("100.00");

        // When & Then
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Remboursement")
                        .param("amount", "100.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("success", "Transfert de 100.00€ effectué avec succès !"));

        verify(transferService).moneyTransfer(("john"), ("jane"), (amount), ("Remboursement"));
    }

    @Test
    @WithMockUser(username = "john")
    void userTransfer_shouldHandleIllegalArgumentException_whenAmountInvalid() throws Exception {
        // Given
        BigDecimal amount = new BigDecimal("-50.00");
        doThrow(new IllegalArgumentException("Le montant doit être positif"))
                .when(transferService).moneyTransfer(("john"), ("jane"), amount, ("Test"));

        // When & Then
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Test")
                        .param("amount", "-50.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("error", "Le montant doit être positif"));

        verify(transferService).moneyTransfer(("john"), ("jane"), amount, ("Test"));
    }

    @Test
    @WithMockUser(username = "john")
    void userTransfer_shouldHandleEntityNotFoundException_whenReceiverNotFound() throws Exception {
        // Given
        BigDecimal amount = new BigDecimal("50.00");
        doThrow(new EntityNotFoundException("Veuillez sélectionner un destinataire."))
                .when(transferService).moneyTransfer(("john"), ("unknown"), amount, ("Test"));

        // When & Then
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "unknown")
                        .param("description", "Test")
                        .param("amount", "50.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("error", "Veuillez sélectionner un destinataire."));

        verify(transferService).moneyTransfer(("john"), ("unknown"), amount, ("Test"));
    }

    @Test
    @WithMockUser(username = "john")
    void userTransfer_shouldHandleIllegalArgumentException_whenInsufficientBalance() throws Exception {
        // Given
        BigDecimal amount = new BigDecimal("1000.00");
        doThrow(new IllegalArgumentException("Solde insuffisant. Solde actuel : 50.00€"))
                .when(transferService).moneyTransfer(("john"), ("jane"), amount, ("Test"));

        // When & Then
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Test")
                        .param("amount", "1000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("error", "Solde insuffisant. Solde actuel : 50.00€"));

        verify(transferService).moneyTransfer(("john"), ("jane"), amount, ("Test"));
    }
}