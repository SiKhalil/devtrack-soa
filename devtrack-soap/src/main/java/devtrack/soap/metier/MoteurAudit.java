package devtrack.soap.metier;

import devtrack.soap.modele.AuditException;
import devtrack.soap.modele.LivrableAAuditer;
import devtrack.soap.modele.RapportAudit;
import devtrack.soap.modele.RegleInfo;
import devtrack.soap.modele.Verdict;
import devtrack.soap.modele.Violation;
import devtrack.xml.ReferentielQualite;
import devtrack.xml.Regle;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Couche MÉTIER : applique les règles du référentiel XML à un livrable.
 * Cette classe ne sait rien de SOAP ni de HTTP : elle se teste et se réutilise seule.
 *
 * Règle de calcul :
 *   score   = somme des poids des règles respectées / somme des poids de toutes les règles (en %)
 *   verdict = CONFORME si aucune règle bloquante n'est violée ET si score >= seuil du type
 */
public class MoteurAudit {

    private final ReferentielQualite referentiel;

    public MoteurAudit(ReferentielQualite referentiel) {
        this.referentiel = referentiel;
    }

    public List<String> typesLivrable() {
        return referentiel.typesDisponibles();
    }

    public List<RegleInfo> regles(String type) throws AuditException {
        verifierType(type);
        List<RegleInfo> resultat = new ArrayList<>();
        for (Regle r : referentiel.regles(type)) {
            resultat.add(new RegleInfo(r.id(), r.metrique(), r.operateur(), r.seuil(), r.poids(), r.severite(),
                    r.bloquante(), r.message()));
        }
        return resultat;
    }

    public RapportAudit auditer(LivrableAAuditer livrable) throws AuditException {
        verifierLivrable(livrable);

        List<Regle> regles = referentiel.regles(livrable.getType());
        int poidsTotal = referentiel.poidsTotal(livrable.getType());
        int poidsRespectes = 0;
        boolean blocage = false;
        List<Violation> violations = new ArrayList<>();

        for (Regle regle : regles) {
            double valeur = valeurDeLaMetrique(regle.metrique(), livrable);
            if (regle.estRespectee(valeur)) {
                poidsRespectes += regle.poids();
            } else {
                violations.add(new Violation(regle.id(), regle.metrique(), regle.operateur(), regle.seuil(), valeur,
                        regle.severite(), regle.bloquante(), regle.message()));
                blocage |= regle.bloquante();
            }
        }

        int score = (int) Math.round(100.0 * poidsRespectes / poidsTotal);
        int seuil = referentiel.seuilConformite(livrable.getType());

        RapportAudit rapport = new RapportAudit();
        rapport.setNomLivrable(livrable.getNom());
        rapport.setTypeLivrable(livrable.getType());
        rapport.setScore(score);
        rapport.setSeuilConformite(seuil);
        rapport.setVerdict(!blocage && score >= seuil ? Verdict.CONFORME : Verdict.NON_CONFORME);
        rapport.setViolations(violations);
        rapport.setDateAudit(OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        return rapport;
    }

    // ----- Validation des entrées : une donnée absurde est refusée par un SOAP Fault -----

    private void verifierType(String type) throws AuditException {
        if (type == null || !referentiel.typeConnu(type)) {
            throw AuditException.typeInconnu(type);
        }
    }

    private void verifierLivrable(LivrableAAuditer l) throws AuditException {
        if (l == null) {
            throw AuditException.donneesInvalides("Le livrable est obligatoire.");
        }
        if (l.getNom() == null || l.getNom().isBlank()) {
            throw AuditException.donneesInvalides("Le nom du livrable est obligatoire.");
        }
        verifierType(l.getType());
        if (l.getCouvertureTests() < 0 || l.getCouvertureTests() > 100) {
            throw AuditException.donneesInvalides("La couverture de tests doit être comprise entre 0 et 100.");
        }
        if (l.getBugsCritiques() < 0) {
            throw AuditException.donneesInvalides("Le nombre de bugs critiques ne peut pas être négatif.");
        }
        if (l.getNbTodo() < 0) {
            throw AuditException.donneesInvalides("Le nombre de TODO ne peut pas être négatif.");
        }
    }

    /** Fait le lien entre le nom de la métrique écrit dans le XML et la donnée du livrable. */
    private static double valeurDeLaMetrique(String metrique, LivrableAAuditer l) {
        return switch (metrique) {
            case "couvertureTests" -> l.getCouvertureTests();
            case "bugsCritiques" -> l.getBugsCritiques();
            case "documentationPresente" -> l.isDocumentationPresente() ? 1 : 0;
            case "nbTodo" -> l.getNbTodo();
            default -> throw new IllegalStateException("Métrique inconnue dans le référentiel : " + metrique);
        };
    }
}
