package devtrack.client.ihm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EtatBadgeTest {

    @Test
    void nonConformeEstRougeMemeSansViolationListee() {
        // ex. score sous le seuil uniquement
        assertEquals(new EtatBadge("NON CONFORME", "badge-non-conforme"), EtatBadge.pour(false, 0));
        assertEquals("badge-non-conforme", EtatBadge.pour(false, 2).classeCss());
    }

    @Test
    void conformeAvecViolationNonBloquanteEstOrange() {
        // ex. Release à 78 % de couverture, 0 bug, 25 TODO : R04 violée, score 75 >= 70
        assertEquals(new EtatBadge("CONFORME + ALERTE", "badge-alerte"), EtatBadge.pour(true, 1));
    }

    @Test
    void conformeSansViolationEstVert() {
        assertEquals(new EtatBadge("CONFORME", "badge-conforme"), EtatBadge.pour(true, 0));
    }
}
