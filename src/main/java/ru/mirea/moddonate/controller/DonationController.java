package ru.mirea.moddonate.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.mirea.moddonate.dto.DonationDto;
import ru.mirea.moddonate.service.DonationService;
import java.security.Principal;

@Controller
public class DonationController {
    private final DonationService donationService;

    public DonationController(DonationService donationService) {
        this.donationService = donationService;
    }

    @PostMapping("/donations/{id}")
    public String donate(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("donationForm") DonationDto form,
                         BindingResult result, Principal principal,
                         RedirectAttributes redirect) {
        if (principal == null) return "redirect:/login";
        if (result.hasErrors()) {
            redirect.addFlashAttribute("donationError", "Проверьте сумму и комментарий.");
            return "redirect:/mods/" + id;
        }
        try {
            donationService.donate(id, principal.getName(), form);
            redirect.addFlashAttribute("donationSuccess", "Демонстрационное пожертвование учтено!");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("donationError", e.getMessage());
        }
        return "redirect:/mods/" + id;
    }
}
