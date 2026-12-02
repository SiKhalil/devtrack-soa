package devtrack.client.modele;

import java.time.LocalDateTime;

/** Un audit conservé dans l'historique (résultat du service SOAP, enregistré via l'API REST). */
public record AuditHistorique(Long id, Long livrableId, Integer score, String verdict, String violations,
                              LocalDateTime dateAudit) {
}
