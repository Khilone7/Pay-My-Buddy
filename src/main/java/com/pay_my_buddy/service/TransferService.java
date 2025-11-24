package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.TransactionRepository;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.Transaction;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.dto.TransactionHistoryDto;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Service responsible for handling money transfer operations and retrieving
 * user-related transaction data.
 *
 * <p>This service performs validation, balance adjustments, fee calculation,
 * transaction persistence and exposes methods to fetch user relations and
 * transaction history mapped to DTOs.</p>
 */
@Service
@RequiredArgsConstructor
public class TransferService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    /**
     * Transfers a monetary amount from the sender to the receiver, applying a 0.5% fee.
     *
     * <p>The method verifies sender and receiver existence, ensures the amount is
     * positive and that the sender has sufficient funds. It updates both accounts,
     * records the transaction and persists the changes in a transactional context.</p>
     *
     * @param senderUsername   username of the account initiating the transfer
     * @param receiverUsername username of the recipient account
     * @param amount           transfer amount; must be positive
     * @param description      optional description stored with the transaction
     * @throws EntityNotFoundException if sender or receiver cannot be found
     * @throws IllegalArgumentException if amount is null/non-positive or if sender has insufficient funds
     */
    @Transactional
    public void moneyTransfer(String senderUsername, String receiverUsername, BigDecimal amount, String description) {
        User sender = userRepository.findByUsername(senderUsername)
                .orElseThrow(() -> new EntityNotFoundException("Sender not found with username: " + senderUsername));
        User receiver = userRepository.findByUsername(receiverUsername)
                .orElseThrow(() -> new EntityNotFoundException("Veuillez sélectionner un destinataire."));

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        BigDecimal fee = amount.multiply(new BigDecimal("0.005"));

        if (sender.getMoney().compareTo(amount) >= 0) {
            sender.setMoney(sender.getMoney().subtract(amount));
            receiver.setMoney(receiver.getMoney().add(amount.subtract(fee)));

            Transaction t = new Transaction();
            t.setSender(sender);
            t.setReceiver(receiver);
            t.setDescription(description);
            t.setAmount(amount);
            t.setFee(fee);

            userRepository.save(sender);
            userRepository.save(receiver);
            transactionRepository.save(t);
        }else {
            throw new IllegalArgumentException("Solde insuffisant. Solde actuel : " + sender.getMoney() + "€");
        }
    }

    /**
     * Retrieves the set of related users (contacts) for the given username.
     *
     * @param username the username whose relations are requested
     * @return a set of User entities representing the user's relations/contacts
     * @throws EntityNotFoundException if the user cannot be found
     */
    public Set<User> getRelationByUser(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        return user.getRelation();
    }

    /**
     * Returns the user's transactions mapped to TransactionHistoryDto objects.
     *
     * <p>Each DTO contains the counterparty username, description, amount and
     * a type flag ("Sent" or "Received") relative to the current user.</p>
     *
     * @param username the username whose transaction history is requested
     * @return a list of TransactionHistoryDto for the user
     * @throws EntityNotFoundException if the user cannot be found
     */
    public List<TransactionHistoryDto> getLastTransactionsByUser(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        List<Transaction> transactions = transactionRepository.findTransactionByUser(user);

        return transactions.stream()
                .map(transaction -> mapToDTO(transaction, user))
                .toList();
    }

    /**
     * Maps a Transaction entity to a TransactionHistoryDto relative to the provided user.
     *
     * @param transaction the transaction to map
     * @param currentUser the user used to determine whether the transaction was sent or received
     * @return a TransactionHistoryDto containing counterparty, description, amount and type
     */
    private TransactionHistoryDto mapToDTO(Transaction transaction, User currentUser) {
        boolean isSender = transaction.getSender().getId().equals(currentUser.getId());

        String type = isSender ? "Sent" : "Received";

        String relation = isSender ?
                transaction.getReceiver().getUsername():
                transaction.getSender().getUsername();

        return new TransactionHistoryDto(relation, transaction.getDescription(), transaction.getAmount(), type);
    }
}
