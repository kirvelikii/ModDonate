package ru.mirea.moddonate.controller;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
import ru.mirea.moddonate.model.PostAccess;
import ru.mirea.moddonate.service.CommunityService;
import java.security.Principal;
import java.math.BigDecimal;
@Controller
public class CommunityController {
    private final CommunityService service;
    public CommunityController(CommunityService service){this.service=service;}
    @GetMapping("/community/mods/{id}") public String page(@PathVariable("id") Long id,Principal p,Model model){model.addAttribute("community",service.page(id,p==null?null:p.getName()));return "mod-community";}
    @GetMapping("/favorites") public String favorites(Principal p,Model model){model.addAttribute("favorites",service.favorites(p.getName()));return "favorites";}
    private String action(Long id,RedirectAttributes flash,String target,Runnable work){try{work.run();}catch(IllegalArgumentException ex){flash.addFlashAttribute("communityError",ex.getMessage());}catch(DataIntegrityViolationException ex){flash.addFlashAttribute("communityError","Запись уже существует или была изменена. Повторите попытку.");}return "redirect:"+target;}
    @PostMapping("/community/mods/{id}/favorite") public String favorite(@PathVariable("id") Long id,@RequestParam("add") boolean add,@RequestParam(name="from",defaultValue="mod") String from,Principal p,RedirectAttributes flash){return action(id,flash,"devlog".equals(from)?"/community/mods/"+id+"#devlog":"/mods/"+id+"#overview",()->service.favorite(id,p.getName(),add));}
    @PostMapping("/community/mods/{id}/posts") public String publish(@PathVariable("id") Long id,@RequestParam("title") String title,@RequestParam("body") String body,@RequestParam("access") PostAccess access,@RequestParam(value="minimum",required=false) BigDecimal minimum,Principal p,RedirectAttributes flash){return action(id,flash,"/community/mods/"+id+"#devlog",()->service.publish(id,p.getName(),title,body,access,minimum));}
    @PostMapping("/community/mods/{id}/comments") public String comment(@PathVariable("id") Long id,@RequestParam("body") String body,Principal p,RedirectAttributes flash){return action(id,flash,"/mods/"+id+"#comments",()->service.comment(id,p.getName(),body));}
    @PostMapping("/community/mods/{id}/reviews") public String review(@PathVariable("id") Long id,@RequestParam("rating") int rating,@RequestParam("body") String body,Principal p,RedirectAttributes flash){return action(id,flash,"/mods/"+id+"#reviews",()->service.review(id,p.getName(),rating,body));}
    @PostMapping("/community/mods/{id}/posts/{entry}/delete") public String deletePost(@PathVariable("id") Long id,@PathVariable("entry") Long entry,Principal p,RedirectAttributes flash){return action(id,flash,"/community/mods/"+id+"#devlog",()->service.deletePost(id,entry,p.getName()));}
    @PostMapping("/community/mods/{id}/comments/{entry}/delete") public String deleteComment(@PathVariable("id") Long id,@PathVariable("entry") Long entry,Principal p,RedirectAttributes flash){return action(id,flash,"/mods/"+id+"#comments",()->service.deleteComment(id,entry,p.getName()));}
    @PostMapping("/community/mods/{id}/reviews/{entry}/delete") public String deleteReview(@PathVariable("id") Long id,@PathVariable("entry") Long entry,Principal p,RedirectAttributes flash){return action(id,flash,"/mods/"+id+"#reviews",()->service.deleteReview(id,entry,p.getName()));}
}
