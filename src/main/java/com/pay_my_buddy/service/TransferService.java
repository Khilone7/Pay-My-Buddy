package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.TransactionRepository;
import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.Transaction;
import com.pay_my_buddy.repository.entity.User;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;


    @Transactional
    public void moneyTransfer(Long senderId, Long receiverId, BigDecimal amount, String description) {

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new EntityNotFoundException("Sender not found with ID: " + senderId));
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() -> new EntityNotFoundException("Receiver not found with ID: " + receiverId));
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

            transactionRepository.save(t);
        }else {
            throw new IllegalArgumentException("Solde insuffisant");
        }
    }
}
