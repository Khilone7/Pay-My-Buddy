package com.pay_my_buddy.controller;

import com.pay_my_buddy.repository.UserRepository;
import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.RelationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/relation")
@RequiredArgsConstructor
public class RelationController {

    private final RelationService relationService;

    @GetMapping
    public String showAddFriendForm(){
        return "relation";
    }

    @PostMapping
    public String addRelation(@RequestParam String email, Authentication authentication) {
        String currentUsername = authentication.getName();
        relationService.addRelation(email,currentUsername);
        return "redirect:/relation";
    }
}
