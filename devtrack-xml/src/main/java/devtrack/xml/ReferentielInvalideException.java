package devtrack.xml;

import java.util.List;

/** Levée quand le référentiel XML ne respecte pas son schéma XSD. */
public class ReferentielInvalideException extends RuntimeException {

    private final List<String> erreurs;

    public ReferentielInvalideException(List<String> erreurs) {
        super("Référentiel invalide : " + String.join(" | ", erreurs));
        this.erreurs = List.copyOf(erreurs);
    }

    public List<String> getErreurs() {
        return erreurs;
    }
}
