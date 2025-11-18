package com.pay_my_buddy.service;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RelationService {

    private final UserRepository userRepository;

    public void addRelation(String followeeEmail, String followerName){
        User follower = userRepository.findByUsername(followerName)
                .orElseThrow(() -> new EntityNotFoundException("Follower not found with username: " + followerName));
        User followee = userRepository.findByEmail(followeeEmail)
                .orElseThrow(() -> new EntityNotFoundException("Aucun utilisateur avec l'adresse: " + followeeEmail));
        if (!follower.getId().equals(followee.getId())){
            follower.getRelation().add(followee);
            userRepository.save(follower);
        }
    }
}
