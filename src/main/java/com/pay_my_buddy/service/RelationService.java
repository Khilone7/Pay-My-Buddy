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

    public void addRelation(Long followerID , String email){
        User follower = userRepository.findById(followerID)
                .orElseThrow(() -> new EntityNotFoundException("Follower not found with ID: " + followerID));
        User followee = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Followee not found with email: " + email));
        if (!follower.getId().equals(followee.getId())){
            follower.getContact().add(followee);
            userRepository.save(follower);
        }
    }
}
