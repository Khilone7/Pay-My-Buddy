package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.exception.SelfAddException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RelationServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RelationService relationService;

    private User follower;
    private User followee;

    @BeforeEach
    void setUp() {
        follower = new User();
        follower.setId(1L);
        follower.setUsername("john");
        follower.setEmail("john@test.com");
        follower.setMoney(new BigDecimal("100.00"));
        follower.setRelation(new HashSet<>());

        followee = new User();
        followee.setId(2L);
        followee.setUsername("jane");
        followee.setEmail("jane@test.com");
        followee.setMoney(new BigDecimal("100.00"));
        followee.setRelation(new HashSet<>());
    }

    // ========== Tests pour addRelation() ==========

    @Test
    void addRelation_shouldAddRelationSuccessfully() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(follower));
        when(userRepository.findByEmail("jane@test.com")).thenReturn(Optional.of(followee));

        // When
        relationService.addRelation("jane@test.com", "john");

        // Then
        assertEquals(1, follower.getRelation().size());
        assertTrue(follower.getRelation().contains(followee));
        verify(userRepository, times(1)).save(follower);
    }

    @Test
    void addRelation_shouldThrowEntityNotFoundException_whenFollowerNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () ->
                relationService.addRelation("jane@test.com", "unknown"));

        assertTrue(exception.getMessage().contains("Follower not found with username: unknown"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void addRelation_shouldThrowEntityNotFoundException_whenFolloweeNotFound() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(follower));
        when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        // When & Then
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () ->
                relationService.addRelation("unknown@test.com", "john"));

        assertTrue(exception.getMessage().contains("Aucun utilisateur avec l'adresse: unknown@test.com"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void addRelation_shouldThrowSelfAddException_whenTryingToAddSelf() {
        // Given
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(follower));
        when(userRepository.findByEmail("john@test.com")).thenReturn(Optional.of(follower));

        // When & Then
        SelfAddException exception = assertThrows(SelfAddException.class, () ->
                relationService.addRelation("john@test.com", "john"));

        assertTrue(exception.getMessage().contains("Vous ne pouvez pas vous ajouter vous-même comme relation."));
        assertEquals(0, follower.getRelation().size());
        verify(userRepository, never()).save(any());
    }

    @Test
    void addRelation_shouldNotDuplicateRelation_whenRelationAlreadyExists() {
        // Given
        follower.getRelation().add(followee); // Relation déjà existante

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(follower));
        when(userRepository.findByEmail("jane@test.com")).thenReturn(Optional.of(followee));

        // When
        relationService.addRelation("jane@test.com", "john");

        // Then
        assertEquals(1, follower.getRelation().size()); // Toujours 1 car Set n'accepte pas les doublons
        assertTrue(follower.getRelation().contains(followee));
        verify(userRepository, times(1)).save(follower);
    }
}