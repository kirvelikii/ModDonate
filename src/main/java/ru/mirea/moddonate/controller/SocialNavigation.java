package ru.mirea.moddonate.controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.mirea.moddonate.service.SocialService;
import java.security.Principal;

@ControllerAdvice(assignableTypes={AuthController.class,DashboardController.class,SocialController.class,ModificationController.class,CommunityController.class})
public class SocialNavigation {
    private final SocialService social;
    public SocialNavigation(SocialService social){this.social=social;}
    @ModelAttribute("socialCounts")
    public SocialService.Counts counts(Principal principal){return principal==null?null:social.counts(principal.getName());}
}
