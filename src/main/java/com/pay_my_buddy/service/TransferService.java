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

@Service
@RequiredArgsConstructor
public class TransferService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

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

    public Set<User> getRelationByUser(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        return user.getRelation();
    }

    public List<TransactionHistoryDto> getLastTransactionsByUser(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));
        List<Transaction> transactions = transactionRepository.findTransactionByUser(user);

        return transactions.stream()
                .map(transaction -> mapToDTO(transaction, user))
                .toList();
    }

    private TransactionHistoryDto mapToDTO(Transaction transaction, User currentUser) {
        boolean isSender = transaction.getSender().getId().equals(currentUser.getId());

        String type = isSender ? "Sent" : "Received";

        String relation = isSender ?
                transaction.getReceiver().getUsername():
                transaction.getSender().getUsername();

        return new TransactionHistoryDto(relation, transaction.getDescription(), transaction.getAmount(), type);
    }
}
