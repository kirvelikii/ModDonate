package ru.mirea.moddonate.controller;

import org.springframework.http.*;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.mirea.moddonate.model.MediaAccess;
import ru.mirea.moddonate.service.MediaService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Controller
public class MediaController {
    private final MediaService media;
    public MediaController(MediaService media) { this.media = media; }
    private String username(Principal principal) { return principal == null ? null : principal.getName(); }
    private ResponseEntity<Resource> response(MediaService.Download d) {
        ContentDisposition disposition = (d.image() ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(d.image() ? "image.png" : d.name(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(d.image() ? MediaType.IMAGE_PNG : MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(d.sizeBytes()).header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff").header("Referrer-Policy", "no-referrer")
                .cacheControl(CacheControl.noStore()).body(d.resource());
    }
    @GetMapping("/media/files/{id}")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, Principal principal) {
        return response(media.download(id, username(principal)));
    }
    @GetMapping("/media/shared/{token}")
    public ResponseEntity<Resource> shared(@PathVariable("token") String token) { return response(media.shared(token)); }
    @GetMapping("/media/cover/{id}")
    public ResponseEntity<Resource> coverImage(@PathVariable("id") Long id) { return response(media.coverImage(id)); }
    @GetMapping("/author/mods/{id}/media")
    public String manage(@PathVariable("id") Long id, Principal principal, Model model) {
        model.addAttribute("modificationId", id);
        model.addAttribute("materials", media.management(id, username(principal)));
        return "mod-media";
    }
    private String perform(Long id, RedirectAttributes redirect, Runnable operation) {
        try { operation.run(); redirect.addFlashAttribute("mediaSuccess", "Изменения сохранены"); }
        catch (IllegalArgumentException ex) { redirect.addFlashAttribute("mediaError", ex.getMessage()); }
        return "redirect:/author/mods/" + id + "/media";
    }
    @PostMapping("/author/mods/{id}/media/upload")
    public String upload(@PathVariable("id") Long id, @RequestParam("file") MultipartFile file,
                         @RequestParam(name="image", defaultValue="false") boolean image,
                         @RequestParam(name="version", defaultValue="") String version,
                         @RequestParam(name="description", defaultValue="") String description,
                         @RequestParam(name="mode", defaultValue="PUBLIC") MediaAccess mode,
                         @RequestParam(name="minimum", required=false) BigDecimal minimum,
                         Principal principal, RedirectAttributes redirect) {
        return perform(id, redirect, () -> media.upload(id, username(principal), file, image, version, description, mode, minimum));
    }
    @PostMapping("/author/mods/{id}/media/{fileId}/access")
    public String access(@PathVariable("id") Long id, @PathVariable("fileId") Long fileId,
                         @RequestParam("mode") MediaAccess mode,
                         @RequestParam(name="minimum", required=false) BigDecimal minimum,
                         Principal principal, RedirectAttributes redirect) {
        return perform(id, redirect, () -> media.changeAccess(id, fileId, username(principal), mode, minimum));
    }
    @PostMapping("/author/mods/{id}/media/{fileId}/rotate")
    public String rotate(@PathVariable("id") Long id, @PathVariable("fileId") Long fileId,
                         Principal principal, RedirectAttributes redirect) {
        return perform(id, redirect, () -> media.rotate(id, fileId, username(principal)));
    }
    @PostMapping("/author/mods/{id}/media/{fileId}/cover")
    public String cover(@PathVariable("id") Long id, @PathVariable("fileId") Long fileId,
                        Principal principal, RedirectAttributes redirect) {
        return perform(id, redirect, () -> media.cover(id, fileId, username(principal)));
    }
    @PostMapping("/author/mods/{id}/media/{fileId}/delete")
    public String delete(@PathVariable("id") Long id, @PathVariable("fileId") Long fileId,
                         Principal principal, RedirectAttributes redirect) {
        return perform(id, redirect, () -> media.delete(id, fileId, username(principal)));
    }
}
