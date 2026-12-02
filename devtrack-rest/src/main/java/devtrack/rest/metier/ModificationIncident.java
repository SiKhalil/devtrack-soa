package devtrack.rest.metier;

import devtrack.rest.modele.StatutIncident;

/** Corps d'une modification PARTIELLE (PATCH) : seuls les champs présents sont appliqués. */
public class ModificationIncident {

    private StatutIncident statut;
    private String assigne;

    public ModificationIncident() {
    }

    public StatutIncident getStatut() {
        return statut;
    }

    public String getAssigne() {
        return assigne;
    }
}
