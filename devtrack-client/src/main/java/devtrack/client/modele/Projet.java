package devtrack.client.modele;

import java.time.LocalDateTime;

/** Projet tel qu'échangé en JSON avec l'API REST (les noms des champs sont ceux du JSON). */
public record Projet(Long id, String nom, String description, String responsable, LocalDateTime dateCreation) {

    /** Texte affiché dans les listes déroulantes. */
    @Override
    public String toString() {
        return nom;
    }
}
