package com.pay_my_buddy.integration;

import com.pay_my_buddy.repository.TransactionRepository;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.Transaction;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.TransactionHistoryDto;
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
import java.util.List;
import java.util.Objects;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TransferIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private User sender;
    private User receiver;

    @BeforeEach
    void setUp() {
        // Créer le sender (john) avec 200€
        sender = new User();
        sender.setUsername("john");
        sender.setEmail("john@test.com");
        sender.setPassword(passwordEncoder.encode("password123"));
        sender.setMoney(new BigDecimal("200.00"));
        sender.setRelation(new HashSet<>());

        // Créer le receiver (jane) avec 100€
        receiver = new User();
        receiver.setUsername("jane");
        receiver.setEmail("jane@test.com");
        receiver.setPassword(passwordEncoder.encode("password123"));
        receiver.setMoney(new BigDecimal("100.00"));
        receiver.setRelation(new HashSet<>());

        // Ajouter jane comme relation de john
        sender.getRelation().add(receiver);

        // Sauvegarder en base
        userRepository.save(sender);
        userRepository.save(receiver);
    }

    // ========== Tests d'intégration pour le transfert ==========

    @Test
    @WithMockUser(username = "john")
    void shouldDisplayTransferPage_withRelationsAndTransactionsInModel() throws Exception {
        // Given - Créer deux transactions : une envoyée et une reçue

        // Transaction envoyée par john
        Transaction sentTransaction = new Transaction();
        sentTransaction.setSender(sender);
        sentTransaction.setReceiver(receiver);
        sentTransaction.setAmount(new BigDecimal("50.00"));
        sentTransaction.setFee(new BigDecimal("0.250"));
        sentTransaction.setDescription("Remboursement restaurant");
        transactionRepository.save(sentTransaction);

        // Transaction reçue par john (sender = jane, receiver = john)
        Transaction receivedTransaction = new Transaction();
        receivedTransaction.setSender(receiver);
        receivedTransaction.setReceiver(sender);
        receivedTransaction.setAmount(new BigDecimal("30.00"));
        receivedTransaction.setFee(new BigDecimal("0.150"));
        receivedTransaction.setDescription("Cadeau anniversaire");
        transactionRepository.save(receivedTransaction);

        // When & Then - Vérifier la page et le modèle
        var result = mockMvc.perform(get("/transfer"))
                .andExpect(status().isOk())
                .andExpect(view().name("transfer"))
                .andExpect(model().attributeExists("transactions"))
                .andExpect(model().attribute("transactions", hasSize(2)))
                .andExpect(model().attributeExists("relations"))
                .andExpect(model().attribute("relations", hasSize(1)))
                .andReturn();

        // Récupérer les transactions du modèle pour vérifier le contenu
        @SuppressWarnings("unchecked")
        List<TransactionHistoryDto> transactions = (List<TransactionHistoryDto>) Objects.requireNonNull(result.getModelAndView()).getModel().get("transactions");

        // Vérifier que les informations clés sont présentes
        String transactionsAsString = transactions.toString();
        assertTrue(transactionsAsString.contains("jane"));
        assertTrue(transactionsAsString.contains("Remboursement restaurant"));
        assertTrue(transactionsAsString.contains("Cadeau anniversaire"));
        assertTrue(transactionsAsString.contains("50.00"));
        assertTrue(transactionsAsString.contains("30.00"));
    }

    @Test
    @WithMockUser(username = "john")
    void shouldTransferMoneySuccessfully_andUpdateBalances_andCreateTransaction() throws Exception {
        // Given
        BigDecimal amount = new BigDecimal("50.00");
        BigDecimal expectedFee = new BigDecimal("0.250"); // 0.5% de 50€

        BigDecimal senderBalanceBefore = sender.getMoney();
        BigDecimal receiverBalanceBefore = receiver.getMoney();

        // When - Effectuer le transfert
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Remboursement repas")
                        .param("amount", "50.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attribute("success", "Transfert de 50.00€ effectué avec succès !"));

        // Then - Vérifications des soldes
        User updatedSender = userRepository.findByUsername("john").orElseThrow();
        User updatedReceiver = userRepository.findByUsername("jane").orElseThrow();

        // Sender : 200 - 50 = 150€
        assertEquals(0, senderBalanceBefore.subtract(amount).compareTo(updatedSender.getMoney()));

        // Receiver : 100 + 50 - 0.25 (frais) = 149.75€
        assertEquals(0, receiverBalanceBefore.add(amount).subtract(expectedFee).compareTo(updatedReceiver.getMoney()));

        // Vérifier que la transaction a été créée en base
        List<Transaction> transactions = transactionRepository.findTransactionByUser(updatedSender);
        assertEquals(1, transactions.size());

        Transaction transaction = transactions.getFirst();
        assertEquals(0, amount.compareTo( transaction.getAmount()));
        assertEquals(0, expectedFee.compareTo(transaction.getFee()));
        assertEquals("Remboursement repas", transaction.getDescription());
        assertEquals(updatedSender.getId(), transaction.getSender().getId());
        assertEquals(updatedReceiver.getId(), transaction.getReceiver().getId());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotTransferMoney_whenAmountIsNegative() throws Exception {
        // Given
        BigDecimal senderBalanceBefore = sender.getMoney();
        BigDecimal receiverBalanceBefore = receiver.getMoney();
        long transactionCountBefore = transactionRepository.count();

        // When - Tenter un transfert avec montant négatif
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Test")
                        .param("amount", "-50.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attributeExists("error"));

        // Then - Vérifier que les soldes n'ont pas changé
        User updatedSender = userRepository.findByUsername("john").orElseThrow();
        User updatedReceiver = userRepository.findByUsername("jane").orElseThrow();

        assertEquals(senderBalanceBefore, updatedSender.getMoney());
        assertEquals(receiverBalanceBefore, updatedReceiver.getMoney());

        // Vérifier qu'aucune transaction n'a été créée
        assertEquals(transactionCountBefore, transactionRepository.count());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotTransferMoney_whenReceiverDoesNotExist() throws Exception {
        // Given
        BigDecimal senderBalanceBefore = sender.getMoney();
        long transactionCountBefore = transactionRepository.count();

        // When - Tenter un transfert vers un utilisateur inexistant
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "unknownuser")
                        .param("description", "Test")
                        .param("amount", "50.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attributeExists("error"));

        // Then - Vérifier que le solde du sender n'a pas changé
        User updatedSender = userRepository.findByUsername("john").orElseThrow();
        assertEquals(senderBalanceBefore, updatedSender.getMoney());

        // Vérifier qu'aucune transaction n'a été créée
        assertEquals(transactionCountBefore, transactionRepository.count());
    }

    @Test
    @WithMockUser(username = "john")
    void shouldNotTransferMoney_whenInsufficientBalance() throws Exception {
        // Given - john a 200€, il tente d'envoyer 300€
        BigDecimal senderBalanceBefore = sender.getMoney();
        BigDecimal receiverBalanceBefore = receiver.getMoney();
        long transactionCountBefore = transactionRepository.count();

        // When - Tenter un transfert avec montant supérieur au solde
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("receiverUsername", "jane")
                        .param("description", "Test")
                        .param("amount", "300.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transfer"))
                .andExpect(flash().attributeExists("error"));

        // Then - Vérifier que les soldes n'ont pas changé
        User updatedSender = userRepository.findByUsername("john").orElseThrow();
        User updatedReceiver = userRepository.findByUsername("jane").orElseThrow();

        assertEquals(senderBalanceBefore, updatedSender.getMoney());
        assertEquals(receiverBalanceBefore, updatedReceiver.getMoney());

        // Vérifier qu'aucune transaction n'a été créée
        assertEquals(transactionCountBefore, transactionRepository.count());
    }
}