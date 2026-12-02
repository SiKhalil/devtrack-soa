package devtrack.client.service;

import devtrack.client.modele.AuditHistorique;
import devtrack.client.modele.Livrable;
import devtrack.client.rest.ClientRest;
import devtrack.client.soap.RapportAudit;
import devtrack.client.soap.Violation;
import java.util.stream.Collectors;

/**
 * Orchestration de l'audit : c'est le CLIENT qui enchaîne les deux services, qui ne se connaissent pas.
 *   1. SOAP : le service d'audit calcule le rapport à partir des métriques du livrable ;
 *   2. REST : le résultat est enregistré dans l'historique en base.
 * Les deux services restent indépendants (aucun appel de l'un à l'autre, aucune classe partagée).
 */
public class OrchestrateurAudit {

    /** Résultat de l'orchestration : le rapport, et un avertissement si l'enregistrement a échoué. */
    public record ResultatAudit(RapportAudit rapport, String avertissement) {
    }

    private final ServiceAuditClient soap;
    private final ClientRest rest;

    public OrchestrateurAudit(ServiceAuditClient soap, ClientRest rest) {
        this.soap = soap;
        this.rest = rest;
    }

    public ResultatAudit auditerEtEnregistrer(Livrable livrable) throws Exception {
        RapportAudit rapport = soap.auditer(livrable); // si le SOAP échoue, l'exception remonte : rien n'est enregistré

        String violations = rapport.getViolations().getViolation().stream()
                .map(Violation::getRegleId).collect(Collectors.joining(", "));
        try {
            rest.enregistrerAudit(livrable.id(), new AuditHistorique(null, livrable.id(), rapport.getScore(),
                    rapport.getVerdict().name(), violations, null));
            return new ResultatAudit(rapport, null);
        } catch (RuntimeException e) {
            // Le calcul a réussi mais l'historique n'a pas pu être écrit : on montre quand même le rapport.
            return new ResultatAudit(rapport, "Audit calculé mais non enregistré dans l'historique : " + e.getMessage());
        }
    }
}
