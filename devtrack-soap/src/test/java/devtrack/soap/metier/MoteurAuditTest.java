package devtrack.soap.metier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import devtrack.soap.modele.AuditException;
import devtrack.soap.modele.LivrableAAuditer;
import devtrack.soap.modele.RapportAudit;
import devtrack.soap.modele.Verdict;
import devtrack.xml.ReferentielQualite;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MoteurAuditTest {

    private static MoteurAudit moteur;

    @BeforeAll
    static void creer() {
        moteur = new MoteurAudit(ReferentielQualite.chargerParDefaut());
    }

    @Test
    void uneReleaseIrreprochableEstConformeAvec100() throws Exception {
        RapportAudit r = moteur.auditer(new LivrableAAuditer("Release Portail", "RELEASE", "1.0", 82.5, 0, true, 3));
        assertEquals(100, r.getScore());
        assertEquals(Verdict.CONFORME, r.getVerdict());
        assertTrue(r.getViolations().isEmpty());
    }

    @Test
    void uneReleaseAvecBugEtFaibleCouvertureEstNonConforme() throws Exception {
        RapportAudit r = moteur.auditer(new LivrableAAuditer("Release Portail", "RELEASE", "1.1", 65, 1, true, 12));
        assertEquals(50, r.getScore()); // R03 (25) + R04 (25) respectées
        assertEquals(Verdict.NON_CONFORME, r.getVerdict());
        List<String> ids = r.getViolations().stream().map(v -> v.getRegleId()).toList();
        assertEquals(List.of("R01", "R02"), ids);
    }

    @Test
    void uneRegleBloquanteViolee_rendNonConformeMemeAvecUnBonScore() throws Exception {
        // Seul R02 (bug critique, bloquante, poids 20) est violée : score 80 >= seuil 70, mais éliminatoire.
        RapportAudit r = moteur.auditer(new LivrableAAuditer("Release", "RELEASE", "2.0", 90, 1, true, 0));
        assertEquals(80, r.getScore());
        assertTrue(r.getScore() >= r.getSeuilConformite());
        assertEquals(Verdict.NON_CONFORME, r.getVerdict());
    }

    @Test
    void uneReglePasBloquanteViolee_resteConformeSiLeScoreSuffit() throws Exception {
        // Seule R04 (TODO, non bloquante, poids 25) est violée : score 75 >= 70.
        RapportAudit r = moteur.auditer(new LivrableAAuditer("Release", "RELEASE", "2.1", 90, 0, true, 50));
        assertEquals(75, r.getScore());
        assertEquals(Verdict.CONFORME, r.getVerdict());
        assertEquals(1, r.getViolations().size());
        assertFalse(r.getViolations().get(0).isBloquante());
    }

    @Test
    void laDocumentationAbsenteEstRefusee() throws Exception {
        RapportAudit r = moteur.auditer(new LivrableAAuditer("Doc API", "DOCUMENTATION", "2.0", 0, 0, false, 1));
        assertEquals(Verdict.NON_CONFORME, r.getVerdict());
        assertEquals("R07", r.getViolations().get(0).getRegleId());
    }

    @Test
    void unTypeInconnuLeveUneFauteTypeInconnu() {
        AuditException e = assertThrows(AuditException.class,
                () -> moteur.auditer(new LivrableAAuditer("x", "INCONNU", "1", 50, 0, true, 0)));
        assertEquals(AuditException.TYPE_INCONNU, e.getFaultInfo().getCode());
    }

    @Test
    void desMetriquesAbsurdesLevent_uneFauteDonneesInvalides() {
        AuditException e1 = assertThrows(AuditException.class,
                () -> moteur.auditer(new LivrableAAuditer("x", "RELEASE", "1", 150, 0, true, 0)));
        assertEquals(AuditException.DONNEES_INVALIDES, e1.getFaultInfo().getCode());
        assertThrows(AuditException.class,
                () -> moteur.auditer(new LivrableAAuditer("x", "RELEASE", "1", 50, -1, true, 0)));
        assertThrows(AuditException.class,
                () -> moteur.auditer(new LivrableAAuditer(" ", "RELEASE", "1", 50, 0, true, 0)));
        assertThrows(AuditException.class, () -> moteur.auditer(null));
    }

    @Test
    void listerLesReglesDUnTypeConnuEtInconnu() throws Exception {
        assertEquals(4, moteur.regles("RELEASE").size());
        assertThrows(AuditException.class, () -> moteur.regles("INCONNU"));
    }
}
