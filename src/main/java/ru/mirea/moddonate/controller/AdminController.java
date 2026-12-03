package ru.mirea.moddonate.controller;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.mirea.moddonate.service.AdminService;
import java.security.Principal;
@Controller
@RequestMapping("/admin")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { this.service = service; }
    @GetMapping
    public String index(Principal principal, Model model) {
        var data = service.load(principal == null ? null : principal.getName());
        model.addAttribute("users", data.users());
        model.addAttribute("games", data.games());
        model.addAttribute("mods", data.modifications());
        model.addAttribute("payments", data.payments());
        model.addAttribute("total", data.total());
        return "admin";
    }
    @PostMapping("/games")
    public String addGame(@RequestParam(name="name") String name, Principal principal, RedirectAttributes redirect) {
        try {
            service.addGame(principal == null ? null : principal.getName(), name);
            redirect.addFlashAttribute("success", "Игра добавлена");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error", "Игра уже существует или данные некорректны");
        }
        return "redirect:/admin";
    }
    @PostMapping("/users/{id}/promote")
    public String promote(@PathVariable("id") Long id, Principal principal, RedirectAttributes redirect) {
        try {
            service.promote(principal == null ? null : principal.getName(), id);
            redirect.addFlashAttribute("success", "Роль автора назначена. Пользователю необходимо войти заново.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() { return "access-denied"; }
}
