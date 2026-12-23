package info.tomacla.biketeam.service.export;

import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.service.TeamService;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Archive ZIP de tous les groupes (espaces personnels et groupes bascules compris, groupes en cours
 * de suppression exclus), telechargee par les administrateurs de la plateforme : une entree
 * {teamId}.zip par groupe, identique a l'archive que ses administrateurs peuvent telecharger
 * (voir {@link TeamArchiveExporter}).
 * <p>
 * Les groupes sont lus et ecrits l'un apres l'autre, au fil de l'eau : ni fichier temporaire, ni
 * plus d'un groupe en memoire.
 */
@Service
public class AllTeamsArchiveExporter {

    private static final Logger log = LoggerFactory.getLogger(AllTeamsArchiveExporter.class);

    public static final String ERRORS_ENTRY = "ERREURS.txt";

    private final TeamService teamService;
    private final TeamArchiveExporter teamArchiveExporter;
    private final EntityManager entityManager;

    @Autowired
    public AllTeamsArchiveExporter(TeamService teamService, TeamArchiveExporter teamArchiveExporter,
                                   EntityManager entityManager) {
        this.teamService = teamService;
        this.teamArchiveExporter = teamArchiveExporter;
        this.entityManager = entityManager;
    }

    /**
     * @param exported nombre de groupes dans l'archive
     * @param failed   groupes qui n'ont pas pu etre lus, listes dans {@link #ERRORS_ENTRY}
     */
    public record Result(int exported, List<String> failed) {
    }

    public List<String> teamIds() {
        return teamService.list().stream().map(Team::getId).sorted().toList();
    }

    /**
     * Un groupe illisible n'empeche pas l'export des autres. Une erreur d'ecriture, elle, interrompt
     * l'archive : l'exception remonte.
     */
    public Result write(List<String> teamIds, OutputStream out) throws IOException {
        final ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8);
        // les archives des groupes sont deja compressees
        zip.setLevel(Deflater.NO_COMPRESSION);

        int exported = 0;
        final List<String> failed = new ArrayList<>();
        for (String teamId : teamIds) {
            final TeamArchiveExporter.TeamArchive archive;
            try {
                // la session JPA dure toute la requete (open-in-view) : sans clear(), elle garderait
                // les entites de tous les groupes. Le groupe est donc relu ici, et non pris dans une
                // liste chargee au depart, dont les elements seraient detaches.
                entityManager.clear();
                final Optional<Team> team = teamService.get(teamId);
                if (team.isEmpty()) {
                    // supprime depuis le debut de l'export
                    continue;
                }
                archive = teamArchiveExporter.prepare(team.get());
            } catch (RuntimeException e) {
                log.error("Team export: unable to read team {}, left out of the global archive", teamId, e);
                failed.add(teamId);
                continue;
            }
            zip.putNextEntry(new ZipEntry(teamId + ".zip"));
            // termine l'archive du groupe sans fermer le flux
            teamArchiveExporter.write(archive, zip);
            zip.closeEntry();
            exported++;
        }

        if (!failed.isEmpty()) {
            zip.putNextEntry(new ZipEntry(ERRORS_ENTRY));
            zip.write(("Groupes absents de cette archive, leur lecture a échoué (voir les logs) :\n"
                    + String.join("\n", failed) + "\n").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }

        // finish() et non close() : le flux de la reponse appartient au conteneur
        zip.finish();
        zip.flush();
        return new Result(exported, List.copyOf(failed));
    }

}
