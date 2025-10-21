package com.pay_my_buddy.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class LoginController {

    @GetMapping
    public String showLoginForm(@ModelAttribute("login") Login form){
        return "login";
    }
}
