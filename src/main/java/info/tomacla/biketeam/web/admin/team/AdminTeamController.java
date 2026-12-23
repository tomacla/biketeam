package info.tomacla.biketeam.web.admin.team;

import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.service.export.AllTeamsArchiveExporter;
import info.tomacla.biketeam.service.pedalons.PedalonsMigrationService;
import info.tomacla.biketeam.web.AbstractController;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Controller
@RequestMapping(value = "/admin/teams")
public class AdminTeamController extends AbstractController {

    private static final Logger log = LoggerFactory.getLogger(AdminTeamController.class);

    @Autowired
    private PedalonsMigrationService pedalonsMigrationService;

    @Autowired
    private AllTeamsArchiveExporter allTeamsArchiveExporter;

    @GetMapping
    public String getTeams(@RequestParam(value = "name", defaultValue = "", required = false) String name,
                           @RequestParam(value = "page", defaultValue = "0", required = false) int page,
                           @RequestParam(value = "pageSize", defaultValue = "12", required = false) int pageSize,
                           Principal principal,
                           Model model) {

        Page<Team> teams = teamService.searchTeams(
                page,
                pageSize,
                name,
                null
        );

        addGlobalValues(principal, model, "Administration - Groupes", null);
        model.addAttribute("teams", teams.getContent());
        model.addAttribute("matches", teams.getTotalElements());
        model.addAttribute("pages", teams.getTotalPages());
        model.addAttribute("name", name);
        model.addAttribute("page", page);
        model.addAttribute("pageSize", pageSize);

        return "admin_teams";
    }

    /**
     * Archive ZIP de tous les groupes, ecrite directement dans la reponse (comme celle d'un groupe).
     * Une erreur en cours d'ecriture remonte jusqu'a WebExceptionHandler, qui la trace ; l'archive
     * recue est alors tronquee, sans repertoire central, et ne s'ouvre pas.
     */
    @GetMapping(value = "/export")
    public void exportTeams(Principal principal, HttpServletResponse response) throws IOException {

        final long start = System.currentTimeMillis();
        final List<String> teamIds = allTeamsArchiveExporter.teamIds();

        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename("biketeam-groupes-" + LocalDate.now(ZoneOffset.UTC) + ".zip").build().toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

        final AllTeamsArchiveExporter.Result result = allTeamsArchiveExporter.write(teamIds, response.getOutputStream());

        log.info("Team export: {} teams exported by {} ({} failed, {} ms)", result.exported(),
                principal == null ? "?" : principal.getName(), result.failed().size(),
                System.currentTimeMillis() - start);
    }

    @GetMapping(value = "/delete/{teamId}")
    public String deleteTeam(@PathVariable("teamId") String teamId,
                             Model model) {

        try {
            teamService.delete(teamId);
        } catch (Exception e) {
            model.addAttribute("errors", List.of(e.getMessage()));
        }

        return "redirect:/admin/teams";
    }

    /**
     * Annulation de la bascule vers Pedalons (et de toute migration en cours) : le groupe
     * redevient un groupe biketeam ordinaire. Les navigateurs ayant mis un 301 en cache
     * continueront d'aller sur Pedalons.
     */
    @PostMapping(value = "/pedalons-unswitch/{teamId}")
    public String unswitchPedalons(@PathVariable("teamId") String teamId,
                                   RedirectAttributes attributes) {

        final Team team = checkTeam(teamId);
        pedalonsMigrationService.unswitch(team.getId());
        attributes.addFlashAttribute("infos", List.of("Le groupe " + team.getId() + " n'est plus redirigé vers Pédalons."));

        return "redirect:/admin/teams";
    }

}
