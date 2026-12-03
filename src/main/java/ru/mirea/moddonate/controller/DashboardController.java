package ru.mirea.moddonate.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.mirea.moddonate.service.DashboardService;
import java.security.Principal;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model, HttpServletRequest request) {
        if (principal == null) return "redirect:/login";
        var data = dashboardService.load(principal.getName());
        model.addAttribute("username", data.username());
        model.addAttribute("admin", request.isUserInRole("ADMIN"));
        model.addAttribute("author", data.author());
        model.addAttribute("sent", data.sent());
        model.addAttribute("received", data.received());
        model.addAttribute("stats", data.stats());
        model.addAttribute("sentTotal", data.sentTotal());
        model.addAttribute("receivedTotal", data.receivedTotal());
        return "dashboard";
    }
}
