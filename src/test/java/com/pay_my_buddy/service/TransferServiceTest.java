package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.TransactionRepository;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.Transaction;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.TransactionHistoryDTO;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransferService transferService;

    private User sender;
    private User receiver;

    @BeforeEach
    void setUp() {
        sender = new User();
        sender.setId(1L);
        sender.setUsername("john");
        sender.setEmail("john@test.com");
        sender.setMoney(new BigDecimal("200.00"));
        sender.setRelation(new HashSet<>());

        receiver = new User();
        receiver.setId(2L);
        receiver.setUsername("jane");
        receiver.setEmail("jane@test.com");
        receiver.setMoney(new BigDecimal("100.00"));
        receiver.setRelation(new HashSet<>());
    }

    // ========== Tests pour moneyTransfer() ==========

    @Test
    void moneyTransfer_shouldTransferMoneySuccessfully() {
        // Given
        BigDecimal amount = new BigDecimal("100.00");
        String description = "Remboursement repas";
        BigDecimal expectedFee = new BigDecimal("0.500");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("jane")).thenReturn(Optional.of(receiver));

        // When
        transferService.moneyTransfer("john", "jane", amount, description);

        // Then
        assertEquals(0, new BigDecimal("100.00").compareTo(sender.getMoney())); // 200 - 100
        assertEquals(0, new BigDecimal("199.500").compareTo(receiver.getMoney())); // 100 + 99.50

        verify(userRepository, times(2)).save(any(User.class));

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(transactionCaptor.capture());

        Transaction savedTransaction = transactionCaptor.getValue();
        assertEquals(0, amount.compareTo(savedTransaction.getAmount()));
        assertEquals(0, expectedFee.compareTo(savedTransaction.getFee()));
        assertEquals(description, savedTransaction.getDescription());
        assertEquals(sender, savedTransaction.getSender());
        assertEquals(receiver, savedTransaction.getReceiver());
    }

    @Test
    void moneyTransfer_shouldCalculateFeeCorrectlyWithDecimal() {
        // Given
        BigDecimal amount = new BigDecimal("100.50");
        String description = "Test";
        BigDecimal expectedFee = new BigDecimal("0.5025");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("jane")).thenReturn(Optional.of(receiver));

        // When
        transferService.moneyTransfer("john", "jane", amount, description);

        // Then
        assertEquals(0, new BigDecimal("99.50").compareTo(sender.getMoney())); // 200 - 100.50
        assertEquals(0, new BigDecimal("199.9975").compareTo(receiver.getMoney())); // 100 + 100.50 - 0.5025

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(transactionCaptor.capture());

        Transaction savedTransaction = transactionCaptor.getValue();
        assertEquals(0, expectedFee.compareTo(savedTransaction.getFee()));
    }

    @Test
    void moneyTransfer_shouldThrowEntityNotFoundException_whenSenderNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            transferService.moneyTransfer("unknown", "jane", new BigDecimal("100"), "Test");
        });

        assertTrue(exception.getMessage().contains("Sender not found with username: unknown"));
        verify(transactionRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void moneyTransfer_shouldThrowEntityNotFoundException_whenReceiverNotFound() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            transferService.moneyTransfer("john", "unknown", new BigDecimal("100"), "Test");
        });

        assertTrue(exception.getMessage().contains("Veuillez sélectionner un destinataire"));
        verify(transactionRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void moneyTransfer_shouldThrowIllegalArgumentException_whenAmountIsNull() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("jane")).thenReturn(Optional.of(receiver));

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            transferService.moneyTransfer("john", "jane", null, "Test");
        });

        assertEquals("Le montant doit être positif", exception.getMessage());
        verify(transactionRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void moneyTransfer_shouldThrowIllegalArgumentException_whenAmountIsNegative() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("jane")).thenReturn(Optional.of(receiver));

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            transferService.moneyTransfer("john", "jane", new BigDecimal("-50"), "Test");
        });

        assertEquals("Le montant doit être positif", exception.getMessage());
        verify(transactionRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void moneyTransfer_shouldThrowIllegalArgumentException_whenInsufficientBalance() {
        // Given
        BigDecimal amount = new BigDecimal("300.00"); // Plus que le solde de 200
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(userRepository.findByUsername("jane")).thenReturn(Optional.of(receiver));

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            transferService.moneyTransfer("john", "jane", amount, "Test");
        });

        assertTrue(exception.getMessage().contains("Solde insuffisant"));
        assertTrue(exception.getMessage().contains("200.00"));
        verify(transactionRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    // ========== Tests pour getRelationByUser() ==========

    @Test
    void getRelationByUser_shouldReturnRelationsSuccessfully() {
        // Given
        User friend1 = new User();
        friend1.setId(3L);
        friend1.setUsername("friend1");

        User friend2 = new User();
        friend2.setId(4L);
        friend2.setUsername("friend2");

        sender.getRelation().add(friend1);
        sender.getRelation().add(friend2);

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));

        // When
        Set<User> relations = transferService.getRelationByUser("john");

        // Then
        assertNotNull(relations);
        assertEquals(2, relations.size());
        assertTrue(relations.contains(friend1));
        assertTrue(relations.contains(friend2));
    }

    @Test
    void getRelationByUser_shouldThrowEntityNotFoundException_whenUserNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            transferService.getRelationByUser("unknown");
        });

        assertTrue(exception.getMessage().contains("User not found with username: unknown"));
    }

    // ========== Tests pour getLastTransactionsByUser() ==========

    @Test
    void getLastTransactionsByUser_shouldReturnMixedTransactionsWithCorrectTypes() {
        // Given
        Transaction sentTransaction = new Transaction();
        sentTransaction.setId(1L);
        sentTransaction.setSender(sender);
        sentTransaction.setReceiver(receiver);
        sentTransaction.setAmount(new BigDecimal("50.00"));
        sentTransaction.setDescription("Payment sent");

        Transaction receivedTransaction = new Transaction();
        receivedTransaction.setId(2L);
        receivedTransaction.setSender(receiver);
        receivedTransaction.setReceiver(sender);
        receivedTransaction.setAmount(new BigDecimal("30.00"));
        receivedTransaction.setDescription("Payment received");

        List<Transaction> transactions = Arrays.asList(sentTransaction, receivedTransaction);

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(transactionRepository.findTransactionByUser(sender)).thenReturn(transactions);

        // When
        List<TransactionHistoryDTO> result = transferService.getLastTransactionsByUser("john");

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());

        TransactionHistoryDTO sentDTO = result.get(0);
        assertEquals("jane", sentDTO.relation());
        assertEquals("Payment sent", sentDTO.description());
        assertEquals(new BigDecimal("50.00"), sentDTO.amount());
        assertEquals("Sent", sentDTO.type());

        TransactionHistoryDTO receivedDTO = result.get(1);
        assertEquals("jane", receivedDTO.relation());
        assertEquals("Payment received", receivedDTO.description());
        assertEquals(new BigDecimal("30.00"), receivedDTO.amount());
        assertEquals("Received", receivedDTO.type());
    }

    @Test
    void getLastTransactionsByUser_shouldReturnEmptyList_whenNoTransactions() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(sender));
        when(transactionRepository.findTransactionByUser(sender)).thenReturn(Collections.emptyList());

        // When
        List<TransactionHistoryDTO> result = transferService.getLastTransactionsByUser("john");

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getLastTransactionsByUser_shouldThrowEntityNotFoundException_whenUserNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> {
            transferService.getLastTransactionsByUser("unknown");
        });

        assertTrue(exception.getMessage().contains("User not found with username: unknown"));
    }
}
