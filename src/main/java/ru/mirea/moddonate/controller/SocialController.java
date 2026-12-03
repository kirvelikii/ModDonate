package ru.mirea.moddonate.controller;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.mirea.moddonate.service.SocialService;
import java.security.Principal;

@Controller
public class SocialController {
    private final SocialService social;
    public SocialController(SocialService social){this.social=social;}
    @GetMapping("/profiles")
    public String directory(@RequestParam(name="q",defaultValue="") String q,Model model){
        model.addAttribute("people",social.directory(q));model.addAttribute("q",q);return "profiles";
    }
    @GetMapping("/profiles/{id}")
    public String profile(@PathVariable("id") Long id,Principal principal,Model model){
        model.addAttribute("profile",social.profile(id,principal==null?null:principal.getName()));return "profile";
    }
    @GetMapping("/messages")
    public String inbox(Principal principal,Model model){model.addAttribute("threads",social.inbox(principal.getName()));return "messages";}
    @GetMapping("/messages/{id}")
    public String conversation(@PathVariable("id") Long id,Principal principal,Model model){
        model.addAttribute("conversation",social.conversation(principal.getName(),id));return "conversation";
    }
    @PostMapping("/messages/{id}")
    public String send(@PathVariable("id") Long id,@RequestParam(name="body",defaultValue="") String body,Principal principal,RedirectAttributes flash){
        try{social.send(principal.getName(),id,body);}catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());flash.addFlashAttribute("draft",body.length()<=2000?body:"");}
        return "redirect:/messages/"+id;
    }
    @PostMapping("/messages/{id}/read")
    public String read(@PathVariable("id") Long id,Principal principal){social.markConversationRead(principal.getName(),id);return "redirect:/messages/"+id;}
    @GetMapping("/notifications")
    public String notifications(Principal principal,Model model){model.addAttribute("notices",social.notifications(principal.getName()));return "notifications";}
    @PostMapping("/notifications/read")
    public String readNotifications(Principal principal){social.markNotificationsRead(principal.getName());return "redirect:/notifications";}
}
