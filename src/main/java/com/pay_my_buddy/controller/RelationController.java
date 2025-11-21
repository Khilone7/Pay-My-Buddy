package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.RelationService;
import com.pay_my_buddy.service.exception.SelfAddExeption;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
    public String addRelation(@RequestParam String email, Authentication authentication , RedirectAttributes ra) {
        String currentUsername = authentication.getName();

        try {
            relationService.addRelation(email, currentUsername);
            ra.addFlashAttribute("success", "Relation " + email + " ajouté avec succès !");
        }catch (EntityNotFoundException e){
            ra.addFlashAttribute("error", e.getMessage());
        }catch (SelfAddExeption e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/relation";
    }
}
