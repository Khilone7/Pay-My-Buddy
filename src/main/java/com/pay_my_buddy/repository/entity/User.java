package com.pay_my_buddy.repository.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Application user entity holding authentication and balance information.
 * <p>
 * The relation set models user connections (follower → followee) as a many-to-many association.
 */
@Data
@Entity
@Table(name = "user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "Username")
    private String username;

    @Column(name = "Email")
    private String email;

    @Column(name = "Password")
    private String password;

    @Column(name = "Money")
    private BigDecimal money;

    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "connection",
            joinColumns = @JoinColumn(name = "Follower_ID"),
            inverseJoinColumns = @JoinColumn(name = "Followee_ID")
    )
    private Set<User> relation = new HashSet<>();
}
