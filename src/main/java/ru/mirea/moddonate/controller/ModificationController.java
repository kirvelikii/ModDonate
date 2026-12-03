package ru.mirea.moddonate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.moddonate.dto.DonationDto;
import ru.mirea.moddonate.dto.ModificationDto;
import ru.mirea.moddonate.model.Modification;
import ru.mirea.moddonate.service.DonationService;
import ru.mirea.moddonate.service.CatalogService;
import ru.mirea.moddonate.service.ModificationService;
import ru.mirea.moddonate.service.MediaService;
import ru.mirea.moddonate.service.CommunityService;
import java.util.List;

import java.math.BigDecimal;
import java.security.Principal;

@Controller
public class ModificationController {
    private final ModificationService modificationService;
    private final DonationService donationService;
    private final CatalogService catalogService;
    private final MediaService mediaService;
    private final CommunityService communityService;

    public ModificationController(ModificationService modificationService,
                                  DonationService donationService, CatalogService catalogService, MediaService mediaService, CommunityService communityService) {
        this.modificationService = modificationService;
        this.donationService = donationService;
        this.catalogService = catalogService;
        this.mediaService = mediaService;
        this.communityService = communityService;
    }

    @GetMapping("/mods")
    public String catalog(Model model, HttpServletRequest request,
                          @RequestParam(name = "q", defaultValue = "") String q,
                          @RequestParam(name = "gameId", defaultValue = "0") Long gameId) {
        List<Modification> modifications = catalogService.search(q, gameId);
        model.addAttribute("mods", modifications);
        model.addAttribute("ratingsById", communityService.catalogRatings(
                modifications.stream().map(Modification::getId).toList()));
        java.util.Map<Long, BigDecimal> collectedById = new java.util.HashMap<>();
        java.util.Map<Long, Integer> progressById = new java.util.HashMap<>();
        for (Modification item : modifications) {
            BigDecimal amount = donationService.getCollectedAmount(item.getId());
            collectedById.put(item.getId(), amount);
            progressById.put(item.getId(), donationService.getProgressPercent(amount, item.getGoalAmount()));
        }
        model.addAttribute("collectedById", collectedById);
        model.addAttribute("progressById", progressById);
        model.addAttribute("withCover", mediaService.modificationsWithImages());
        model.addAttribute("games", modificationService.findAllGames());
        model.addAttribute("q", q);
        model.addAttribute("selectedGameId", gameId);
        model.addAttribute("canCreate", request.isUserInRole("AUTHOR")
                || request.isUserInRole("ADMIN"));
        return "mods";
    }

    @GetMapping("/mods/{id}")
    public String details(@PathVariable("id") Long id, Model model, Principal principal) {
        Modification modification = modificationService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Модификация не найдена"));

        BigDecimal collected = donationService.getCollectedAmount(id);
        boolean authenticated = principal != null;
        boolean canDonate = authenticated
                && !principal.getName().equals(modification.getAuthor().getUsername());

        model.addAttribute("modification", modification);
        model.addAttribute("collected", collected);
        model.addAttribute("progress", donationService.getProgressPercent(
                collected, modification.getGoalAmount()));
        model.addAttribute("authenticated", authenticated);
        model.addAttribute("canDonate", canDonate);
        model.addAttribute("donationForm", new DonationDto());
        String username = principal == null ? null : principal.getName();
        model.addAttribute("community", communityService.page(id, username));
        model.addAttribute("mediaFiles", mediaService.files(id, username));
        model.addAttribute("mediaImages", mediaService.images(id));
        model.addAttribute("canManageMedia", mediaService.canManage(id, username));
        return "mod-details";
    }

    @GetMapping("/author/mods/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ModificationDto());
        model.addAttribute("games", modificationService.findAllGames());
        return "mod-create";
    }

    @PostMapping("/author/mods/new")
    public String create(@Valid @ModelAttribute("form") ModificationDto form,
                         BindingResult result, Principal principal, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("games", modificationService.findAllGames());
            return "mod-create";
        }
        try {
            Modification modification = modificationService.create(form, principal.getName());
            return "redirect:/mods/" + modification.getId();
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("games", modificationService.findAllGames());
            return "mod-create";
        }
    }
}
