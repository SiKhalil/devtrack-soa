package devtrack.xml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ReferentielQualiteTest {

    private static ReferentielQualite referentiel;

    @BeforeAll
    static void charger() {
        referentiel = ReferentielQualite.chargerParDefaut();
    }

    @Test
    void listeLesTroisTypesDeLivrable() {
        assertEquals(List.of("RELEASE", "RAPPORT_TESTS", "DOCUMENTATION"), referentiel.typesDisponibles());
    }

    @Test
    void lesReglesDUneReleaseSontLues() {
        List<Regle> regles = referentiel.regles("RELEASE");
        assertEquals(4, regles.size());
        Regle r01 = regles.get(0);
        assertEquals("R01", r01.id());
        assertEquals("couvertureTests", r01.metrique());
        assertEquals("MIN", r01.operateur());
        assertEquals(70.0, r01.seuil());
        assertTrue(r01.bloquante());
        assertFalse(r01.message().isBlank());
    }

    @Test
    void lePredicatSelectionneLesReglesBloquantes() {
        List<String> ids = referentiel.reglesBloquantes("RELEASE").stream().map(Regle::id).toList();
        assertEquals(List.of("R01", "R02"), ids);
    }

    @Test
    void lePoidsTotalVaut100ParType() {
        assertEquals(100, referentiel.poidsTotal("RELEASE"));
        assertEquals(100, referentiel.poidsTotal("RAPPORT_TESTS"));
        assertEquals(100, referentiel.poidsTotal("DOCUMENTATION"));
    }

    @Test
    void leSeuilDeConformiteEstLu() {
        assertEquals(70, referentiel.seuilConformite("RELEASE"));
        assertEquals(75, referentiel.seuilConformite("RAPPORT_TESTS"));
    }

    @Test
    void unTypeInconnuEstDetecte() {
        assertFalse(referentiel.typeConnu("INCONNU"));
        assertTrue(referentiel.regles("INCONNU").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> referentiel.seuilConformite("INCONNU"));
    }

    @Test
    void uneInjectionXPathNeRenvoieRien() {
        // Si la valeur était concaténée dans la requête, ceci sélectionnerait toutes les règles.
        assertTrue(referentiel.regles("RELEASE' or '1'='1").isEmpty());
        assertFalse(referentiel.typeConnu("x' or '1'='1"));
    }

    @Test
    void regleParIdRenvoieLaRegleOuNull() {
        Regle r02 = referentiel.regleParId("R02");
        assertNotNull(r02);
        assertEquals("bugsCritiques", r02.metrique());
        assertNull(referentiel.regleParId("R99"));
    }

    @Test
    void lesOperateursDeComparaisonFonctionnent() {
        Regle min = new Regle("R90", "x", "MIN", 70, 10, "MAJEURE", true, "m");
        Regle max = new Regle("R91", "x", "MAX", 0, 10, "MAJEURE", true, "m");
        Regle egal = new Regle("R92", "x", "EGAL", 1, 10, "MAJEURE", true, "m");
        assertTrue(min.estRespectee(70));
        assertFalse(min.estRespectee(69.9));
        assertTrue(max.estRespectee(0));
        assertFalse(max.estRespectee(1));
        assertTrue(egal.estRespectee(1));
        assertFalse(egal.estRespectee(0));
    }

    @Test
    void chargerUnDocumentInvalideLeveUneException() {
        var xml = getClass().getResourceAsStream("/exemples/referentiel-invalide.xml");
        var xsd = getClass().getResourceAsStream("/referentiel-qualite.xsd");
        ReferentielInvalideException e = assertThrows(ReferentielInvalideException.class,
                () -> ReferentielQualite.charger(xml, xsd));
        assertFalse(e.getErreurs().isEmpty());
    }
}
