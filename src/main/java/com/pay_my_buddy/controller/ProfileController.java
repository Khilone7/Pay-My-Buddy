package com.pay_my_buddy.controller;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.ProfileService;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/profile")
@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public String showProfileForm(Authentication authentication, Model model) {
        String username = authentication.getName();
        String email = profileService.getEmailByUsername(username);
        model.addAttribute("username", username);
        model.addAttribute("email", email);
        return "profile";
    }

    @PostMapping
    public String profileUpdate(@ModelAttribute ProfileUpdateDto newProfile, Authentication authentication) {
        String username = authentication.getName();
        profileService.updateProfile(username, newProfile);
        return "redirect:/profile";
    }
}
