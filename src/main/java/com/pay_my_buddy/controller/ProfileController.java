package com.pay_my_buddy.controller;

import com.pay_my_buddy.service.ProfileService;
import com.pay_my_buddy.service.dto.ProfileUpdateDto;
import com.pay_my_buddy.service.exception.EmailAlreadyUsedException;
import com.pay_my_buddy.service.exception.InvalidPasswordException;
import com.pay_my_buddy.service.exception.InvalidUsernameException;
import com.pay_my_buddy.service.exception.UsernameAlreadyUsedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

 /**
  * Manages display and submission of the user profile form.
  * <p>
  * Provides endpoints to show current profile data and process profile updates,
  * handling validation and uniqueness errors.
  */
@RequestMapping("/profile")
@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    /**
     * Shows the profile edit form populated with the current user's data.
     * <p>
     * The method adds username, email and an empty ProfileUpdateDto to the model.
     *
     * @param authentication the current authentication principal
     * @param model the model to populate for the view
     * @return the logical view name for the profile page
     */
    @GetMapping
    public String showProfileForm(Authentication authentication, Model model) {
        String username = authentication.getName();
        String email = profileService.getEmailByUsername(username);
        model.addAttribute("username", username);
        model.addAttribute("email", email);
        model.addAttribute("profile", new ProfileUpdateDto(null, null, null));
        return "profile";
    }

    /**
     * Processes profile update submissions and refreshes the security context on success.
     * <p>
     * Validation and uniqueness errors are captured and translated into model errors
     * or flash messages as appropriate.
     *
     * @param newProfile the submitted profile update data
     * @param authentication current authentication principal
     * @param ra redirect attributes for flash messages
     * @param model model for rendering errors when validation fails
     * @param request servlet request used to update the session security context
     * @return redirect to profile on success or the profile view when errors occur
     */
    @PostMapping
    public String profileUpdate(@ModelAttribute("profile") ProfileUpdateDto newProfile, Authentication authentication,
                                RedirectAttributes ra, Model model, HttpServletRequest request) {
        String username = authentication.getName();
        String email = profileService.getEmailByUsername(username);

        try {
            profileService.updateProfile(username, newProfile);
            SecurityContext context = SecurityContextHolder.getContext();
            HttpSession session = request.getSession(true);
            session.setAttribute("SPRING_SECURITY_CONTEXT", context);
            ra.addFlashAttribute("success", "Informations mises à jour !");
            return "redirect:/profile";
        } catch (InvalidUsernameException e) {
            model.addAttribute("error", "Le nom d'utilisateur doit contenir entre 3 et 15 caractères.");
        } catch (InvalidPasswordException e) {
            model.addAttribute("error", "Le mot de passe doit contenir entre 3 et 30 caractères.");
        } catch (UsernameAlreadyUsedException e) {
            model.addAttribute("error", "Nom d'utilisateur déjà pris.");
        } catch (EmailAlreadyUsedException e) {
            model.addAttribute("error", "E-mail déjà utilisé.");
        }

        model.addAttribute("username", username);
        model.addAttribute("email", email);
        return "profile";
    }
}
