package com.pay_my_buddy.controller;

import com.pay_my_buddy.repository.entity.User;
import com.pay_my_buddy.service.TransferService;
import com.pay_my_buddy.service.dto.TransactionHistoryDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Manages money transfer UI and actions between users.
 * <p>
 * Displays relations and recent transactions, and processes transfer submissions
 * while mapping service exceptions to flash messages.
 */
@Controller
@RequestMapping("/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    /**
     * Shows the transfer form populated with relations and recent transactions.
     * <p>
     * The model contains relation list and transaction history for the view.
     *
     * @param authentication current authentication principal
     * @param model the model to populate for the view
     * @return the logical view name for the transfer page
     */
    @GetMapping
    public String showTransferForm(Authentication authentication, Model model) {
        String username = authentication.getName();

        Set<User> relations = transferService.getRelationByUser(username);
        model.addAttribute("relations", relations);

        List<TransactionHistoryDto> transactions = transferService.getLastTransactionsByUser(username);
        model.addAttribute("transactions", transactions);

        return "transfer";
    }

    /**
     * Processes a transfer request from the authenticated user to a receiver.
     * <p>
     * Amount, description and receiver username are passed to the service. Errors
     * are reported via redirect flash attributes.
     *
     * @param receiverUsername the username of the transfer recipient
     * @param description optional transfer description
     * @param amount the amount to transfer
     * @param authentication current authentication principal
     * @param ra redirect attributes for success/error messages
     * @return redirect to the transfer page after processing
     */
    @PostMapping
    String userTransfer(@RequestParam String receiverUsername, String description , BigDecimal amount,
                                     Authentication authentication, RedirectAttributes ra){
        try {
            String senderUsername = authentication.getName();
            transferService.moneyTransfer(senderUsername, receiverUsername, amount, description);
            ra.addFlashAttribute("success", "Transfert de " + amount + "€ effectué avec succès !");
        }catch (IllegalArgumentException | EntityNotFoundException e){
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/transfer";
    }
}
