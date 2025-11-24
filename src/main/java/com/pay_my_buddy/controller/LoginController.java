package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.dto.LoginDto;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Presents the login page and prepares the model attribute for the login form.
 * <p>
 * The controller maps requests under /login and ensures a LoginDto is available
 * in the model for the view to bind form fields.
 */
@Controller
@RequestMapping("/login")
public class LoginController {

    /**
     * Displays the login view and provides an empty LoginDto under the name "login".
     * <p>
     * The model attribute is populated so the template can bind to username/password fields.
     *
     * @param form the LoginDto placed in the model under the name "login"
     * @return the logical view name for the login page
     */
    @GetMapping
    public String showLoginForm(@ModelAttribute("login") LoginDto form){
        return "login";
    }
}
