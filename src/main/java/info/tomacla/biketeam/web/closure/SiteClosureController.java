package info.tomacla.biketeam.web.closure;

import info.tomacla.biketeam.service.SiteClosure;
import info.tomacla.biketeam.service.pedalons.PedalonsProperties;
import info.tomacla.biketeam.web.AbstractController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

/**
 * Page d'information sur la fermeture du site (/fermeture), publique. Elle n'existe que si une
 * date de fermeture est configuree (voir SiteClosure).
 */
@Controller
public class SiteClosureController extends AbstractController {

    public static final String PATH = "/fermeture";

    @Autowired
    private SiteClosure siteClosure;

    @Autowired
    private PedalonsProperties pedalonsProperties;

    @Value("${contact.email:}")
    private String contactEmail;

    @GetMapping(value = PATH)
    public String closure(Principal principal, Model model) {

        if (!siteClosure.isAnnounced()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        addGlobalValues(principal, model, "Fermeture du site", null);
        model.addAttribute("pedalonsUrl", pedalonsProperties.isEnabled() ? pedalonsProperties.getUrl() : "");
        model.addAttribute("contactEmail", contactEmail == null ? "" : contactEmail.trim());
        return "closure";

    }

}
