package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.RegistrationService;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyTakenException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@RequiredArgsConstructor
@RequestMapping("/register")
@Controller
public class RegistrationController {

    private final RegistrationService registrationService;

    @GetMapping
    public String showRegistrationForm(Model model){
        model.addAttribute("registration", new RegistrationDto("", "", ""));
        return "registration";
    }

    @PostMapping
    public String userRegistration(@Valid @ModelAttribute("registration") RegistrationDto req,
                                   BindingResult br,
                                   RedirectAttributes ra){
        if (br.hasErrors()) return "registration";

        try {
            registrationService.register(req);
        }catch (UsernameAlreadyTakenException e) {
            br.rejectValue("username", "taken", "Nom d’utilisateur déjà pris");
            return "registration";
        } catch (EmailAlreadyUsedException e) {
            br.rejectValue("email", "used", "Email déjà utilisé");
            return "registration";
        }
        ra.addFlashAttribute("success", "Compte créé.");
        return "redirect:/transfer";
    }
}
