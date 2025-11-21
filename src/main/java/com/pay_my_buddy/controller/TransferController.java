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

@Controller
@RequestMapping("/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @GetMapping
    public String showTransferForm(Authentication authentication, Model model) {
        String username = authentication.getName();

        Set<User> relations = transferService.getRelationByUser(username);
        model.addAttribute("relations", relations);

        List<TransactionHistoryDto> transactions = transferService.getLastTransactionsByUser(username);
        model.addAttribute("transactions", transactions);

        return "transfer";
    }

    @PostMapping String userTransfer(@RequestParam String receiverUsername, String description , BigDecimal amount,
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
