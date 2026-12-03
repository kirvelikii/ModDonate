package ru.mirea.moddonate.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.mirea.moddonate.dto.ModificationDto;
import ru.mirea.moddonate.service.ModificationEditService;
import ru.mirea.moddonate.service.ModificationService;
import java.security.Principal;
import java.util.NoSuchElementException;

@Controller
public class ModificationEditController {
    private final ModificationEditService editService;
    private final ModificationService modificationService;

    public ModificationEditController(ModificationEditService editService,
                                      ModificationService modificationService) {
        this.editService = editService;
        this.modificationService = modificationService;
    }

    @GetMapping("/author/mods/{id}/edit")
    public String form(@PathVariable("id") Long id, Principal principal, Model model) {
        if (principal == null) return "redirect:/login";
        model.addAttribute("form", editService.loadForm(id, principal.getName()));
        populate(id, model);
        return "mod-edit";
    }

    @PostMapping("/author/mods/{id}/edit")
    public String update(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("form") ModificationDto form,
                         BindingResult result, Principal principal, Model model,
                         RedirectAttributes redirect) {
        if (principal == null) return "redirect:/login";
        // Проверяем владельца даже при ошибках заполнения формы.
        editService.loadForm(id, principal.getName());
        if (result.hasErrors()) {
            populate(id, model);
            return "mod-edit";
        }
        try {
            editService.update(id, principal.getName(), form);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            populate(id, model);
            return "mod-edit";
        }
        redirect.addFlashAttribute("editSuccess", "Изменения сохранены");
        return "redirect:/mods/" + id;
    }

    private void populate(Long id, Model model) {
        model.addAttribute("modificationId", id);
        model.addAttribute("games", modificationService.findAllGames());
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public String notFound() {
        return "Модификация не найдена";
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() {
        return "access-denied";
    }
}
