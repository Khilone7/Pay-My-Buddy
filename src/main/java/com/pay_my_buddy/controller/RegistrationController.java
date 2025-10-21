package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.Dto.RegistrationDto;
import com.pay_my_buddy.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@RequiredArgsConstructor
@Controller
public class RegistrationController {

    private final RegistrationService registrationService;
    private final BCryptPasswordEncoder passwordEncoder;

    @GetMapping
    public String showRegistrationForm(@ModelAttribute("registration") RegistrationDto form){
        return "register";
    }

    @PostMapping
}
