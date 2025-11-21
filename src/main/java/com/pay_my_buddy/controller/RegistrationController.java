package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.dto.RegistrationDto;
import com.pay_my_buddy.service.RegistrationService;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

 /**
  * Handles user registration pages and submissions.
  * <p>
  * Exposes endpoints to render the registration form and to process new user registration,
  * mapping service exceptions to form errors.
  */
@RequiredArgsConstructor
@RequestMapping("/register")
@Controller
public class RegistrationController {

    private final RegistrationService registrationService;

    /**
     * Displays the registration form with an empty DTO for binding.
     * <p>
     * Prepares the model attribute used by the form view.
     *
     * @param model the model to populate for the view
     * @return the logical view name for the registration page
     */
    @GetMapping
    public String showRegistrationForm(Model model){
        model.addAttribute("registration", new RegistrationDto("", "", ""));
        return "registration";
    }

    /**
     * Processes registration submissions, authenticates the new user on success.
     * <p>
     * Validation errors and uniqueness conflicts are added to the binding result.
     *
     * @param req the registration data bound from the form
     * @param br binding result containing validation errors
     * @param ra redirect attributes for flash messages
     * @param request servlet request used to initialize the session security context
     * @return redirect to transfer page on success or the registration view on error
     */
    @PostMapping
    public String userRegistration(@Valid @ModelAttribute("registration") RegistrationDto req, BindingResult br,
                                   RedirectAttributes ra, HttpServletRequest request){
        if (br.hasErrors()) return "registration";

        try {
            registrationService.register(req);
            SecurityContext context = SecurityContextHolder.getContext();
            HttpSession session = request.getSession(true);
            session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        }catch (UsernameAlreadyUsedException e) {
            br.rejectValue("username", "taken", "Nom d’utilisateur déjà pris");
            return "registration";
        } catch (EmailAlreadyUsedException e) {
            br.rejectValue("email", "used", "E-mail déjà utilisé");
            return "registration";
        }
        ra.addFlashAttribute("success", "Compte créé.");
        return "redirect:/transfer";
    }
}
