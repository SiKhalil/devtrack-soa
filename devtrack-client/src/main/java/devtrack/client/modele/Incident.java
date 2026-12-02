package devtrack.client.modele;

import java.time.LocalDateTime;

public record Incident(Long id, Long projetId, Long livrableId, String titre, String description, String severite,
                       String statut, String assigne, LocalDateTime dateCreation, LocalDateTime dateMaj) {
}
