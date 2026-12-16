package info.tomacla.biketeam.service;

import info.tomacla.biketeam.common.datatype.Dates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Fermeture annoncee du site, pilotee par {@code site.closure.date} (variable SITE_CLOSURE_DATE,
 * au format AAAA-MM-JJ) : la date a partir de laquelle le site ne sera plus accessible.
 * <p>
 * Vide (defaut) : rien n'est annonce, pas de bandeau et page /fermeture en 404. Renseignee : les
 * administrateurs de groupe voient un bandeau sur toutes les pages, et la page /fermeture explique
 * la fermeture a tout le monde. Une date illisible empeche le demarrage, plutot que d'annoncer
 * une mauvaise echeance ou de ne rien annoncer en silence.
 */
@Component
public class SiteClosure {

    private static final Logger log = LoggerFactory.getLogger(SiteClosure.class);

    private final LocalDate date;

    public SiteClosure(@Value("${site.closure.date:}") String date) {
        final String trimmed = date == null ? "" : date.trim();
        if (trimmed.isEmpty()) {
            this.date = null;
            return;
        }
        try {
            this.date = LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new IllegalStateException("SITE_CLOSURE_DATE illisible (format attendu AAAA-MM-JJ) : " + trimmed, e);
        }
        log.info("Fermeture du site annoncée pour le {}", this.date);
    }

    public boolean isAnnounced() {
        return date != null;
    }

    public LocalDate getDate() {
        return date;
    }

    /**
     * Date en toutes lettres (« 9 juin 2027 »), chaine vide si rien n'est annonce.
     */
    public String getFormattedDate() {
        return date == null ? "" : date.format(Dates.frenchFormatter);
    }

}
