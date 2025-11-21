package com.pay_my_buddy.repository.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Represents a monetary transaction between two users.
 * <p>
 * Stores amount, optional fee and description, and links to the sender and receiver users.
 */
@Data
@Entity
@Table(name = "transaction")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "Description")
    private String description;

    @Column(name = "Amount")
    private BigDecimal amount;

    @Column(name = "Fee")
    private BigDecimal fee;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "Sender_ID")
    private User sender;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "Receiver_ID")
    private User receiver;
}
