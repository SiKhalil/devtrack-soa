package devtrack.rest.erreur;

import java.util.List;

/** Corps JSON renvoyé pour toute erreur : même forme partout, donc facile à afficher dans l'interface. */
public class CorpsErreur {

    public final int statut;
    public final String erreur;
    public final String message;
    public final List<String> details;
    public final String chemin;

    public CorpsErreur(int statut, String erreur, String message, List<String> details, String chemin) {
        this.statut = statut;
        this.erreur = erreur;
        this.message = message;
        this.details = details;
        this.chemin = chemin;
    }
}
