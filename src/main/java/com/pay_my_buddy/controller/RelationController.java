package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.RelationService;
import com.pay_my_buddy.service.exception.SelfAddException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

 /**
  * Provides endpoints to manage user relations (adding friends).
  * <p>
  * Offers a form view and handles requests to add a relation, converting service
  * exceptions into user-facing flash messages.
  */
@Controller
@RequestMapping("/relation")
@RequiredArgsConstructor
public class RelationController {

    private final RelationService relationService;

    /**
     * Renders the add-relation form.
     * <p>
     * The view allows the user to submit an email to add as a relation.
     *
     * @return the logical view name for the relation page
     */
    @GetMapping
    public String showAddFriendForm(){
        return "relation";
    }

    /**
     * Adds a relation from the current user to the target identified by email.
     * <p>
     * Service-level errors such as not-found or self-add are reported via flash attributes.
     *
     * @param email the email address of the user to add as a relation
     * @param authentication current authentication principal
     * @param ra redirect attributes used to report success or error messages
     * @return redirect to the relation page after processing
     */
    @PostMapping
    public String addRelation(@RequestParam String email, Authentication authentication , RedirectAttributes ra) {
        String currentUsername = authentication.getName();

        try {
            relationService.addRelation(email, currentUsername);
            ra.addFlashAttribute("success", "Relation " + email + " ajouté avec succès !");
        }catch (EntityNotFoundException e){
            ra.addFlashAttribute("error", e.getMessage());
        }catch (SelfAddException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/relation";
    }
}
