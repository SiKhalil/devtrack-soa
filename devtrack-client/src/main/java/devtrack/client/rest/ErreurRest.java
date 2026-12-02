package devtrack.client.rest;

import java.util.List;

/**
 * Erreur renvoyée par l'API REST (code HTTP 4xx/5xx avec son JSON d'erreur) ou impossibilité de la joindre
 * (statut 0). Elle transporte ce qu'il faut pour afficher un message clair à l'utilisateur.
 */
public class ErreurRest extends RuntimeException {

    private final int statut;
    private final List<String> details;

    public ErreurRest(int statut, String message, List<String> details) {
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
