package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.exception.SelfAddException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Manages user relations such as adding a follow relation between users.
 * <p>
 * Operations throw EntityNotFoundException when a referenced user is missing
 * and SelfAddException when a user attempts to add themselves.
 */
@Service
@RequiredArgsConstructor
public class RelationService {

    private final UserRepository userRepository;

    /**
     * Adds a relation where the user identified by followerName follows
     * the user identified by followeeEmail.
     * <p>
     * The method persists the new relation on the follower entity.
     *
     * @param followeeEmail the email of the user to be followed
     * @param followerName  the username of the follower
     * @throws EntityNotFoundException if either the follower or the followee cannot be found
     * @throws SelfAddException       if the follower and followee refer to the same user
     */
    public void addRelation(String followeeEmail, String followerName){
        User follower = userRepository.findByUsername(followerName)
                .orElseThrow(() -> new EntityNotFoundException("Follower not found with username: " + followerName));
        User followee = userRepository.findByEmail(followeeEmail)
                .orElseThrow(() -> new EntityNotFoundException("Aucun utilisateur avec l'adresse: " + followeeEmail));

        if (follower.getId().equals(followee.getId())){
            throw new SelfAddException("Vous ne pouvez pas vous ajouter vous-même comme relation.");
        } else {
            follower.getRelation().add(followee);
            userRepository.save(follower);
        }
    }
}
