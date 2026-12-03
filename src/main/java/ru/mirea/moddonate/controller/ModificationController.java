package ru.mirea.moddonate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.moddonate.dto.ModificationDto;
import ru.mirea.moddonate.model.Modification;
import ru.mirea.moddonate.service.ModificationService;

import java.security.Principal;

@Controller
public class ModificationController {

    private final ModificationService modificationService;

    public ModificationController(
            ModificationService modificationService) {
        this.modificationService = modificationService;
    }

    @GetMapping("/mods")
    public String catalog(Model model,
                          HttpServletRequest request) {

        model.addAttribute("mods",
                modificationService.findAll());

        model.addAttribute("canCreate",
                request.isUserInRole("AUTHOR")
                        || request.isUserInRole("ADMIN"));

        return "mods";
    }

    @GetMapping("/mods/{id}")
    public String details(@PathVariable Long id,
                          Model model) {

        Modification modification = modificationService
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Модификация не найдена"));

        model.addAttribute("mod", modification);

        return "mod-details";
    }

    @GetMapping("/author/mods/new")
    public String createForm(Model model) {

        model.addAttribute("form", new ModificationDto());
        model.addAttribute("games",
                modificationService.findAllGames());

        return "mod-create";
    }

    @PostMapping("/author/mods/new")
    public String create(
            @Valid @ModelAttribute("form") ModificationDto form,
            BindingResult result,
            Principal principal,
            Model model) {

        if (result.hasErrors()) {
            model.addAttribute("games",
                    modificationService.findAllGames());

            return "mod-create";
        }

        try {
            Modification modification =
                    modificationService.create(
                            form, principal.getName());

            return "redirect:/mods/" + modification.getId();

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("games",
                    modificationService.findAllGames());

            return "mod-create";
        }
    }
}