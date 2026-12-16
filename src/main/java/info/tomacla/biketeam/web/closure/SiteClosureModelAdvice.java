package info.tomacla.biketeam.web.closure;

import info.tomacla.biketeam.service.SiteClosure;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Expose aux templates l'annonce de fermeture du site : {@code _closureAnnounced} et la date en
 * toutes lettres {@code _closureDate}. Le bandeau (voir _includes_head.ftlh) ne s'affiche qu'aux
 * administrateurs de groupe, d'apres {@code _closure_admin_teams} pose par AbstractController.
 */
@ControllerAdvice
public class SiteClosureModelAdvice {

    @Autowired
    private SiteClosure siteClosure;

    @ModelAttribute("_closureAnnounced")
    public boolean closureAnnounced() {
        return siteClosure.isAnnounced();
    }

    @ModelAttribute("_closureDate")
    public String closureDate() {
        return siteClosure.getFormattedDate();
    }

}
