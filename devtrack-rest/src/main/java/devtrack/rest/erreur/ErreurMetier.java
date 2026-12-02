package devtrack.rest.erreur;

import java.util.List;

/**
 * Erreur prévue par les règles métier. Chaque sous-classe correspond à un code HTTP :
 * la couche métier lève l'exception, le gestionnaire d'erreurs la transforme en réponse JSON.
 */
public abstract class ErreurMetier extends RuntimeException {

    private final int statut;
    private final List<String> details;

    protected ErreurMetier(int statut, String message, List<String> details) {
        super(message);
        this.statut = statut;
        this.details = List.copyOf(details);
    }

    public int getStatut() {
        return statut;
    }

    public List<String> getDetails() {
        return details;
    }
}
