package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.Dto.RegistrationDto;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class ProfileController {

    @GetMapping
    public String showProfileForm(@ModelAttribute("profile") ProfileDto form){
        return "profile";
    }
}
