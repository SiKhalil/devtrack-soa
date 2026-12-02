package devtrack.xml;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValidateurXsdTest {

    private static InputStream xsd() {
        return ValidateurXsdTest.class.getResourceAsStream("/referentiel-qualite.xsd");
    }

    private static List<String> valider(String xml) throws Exception {
        return ValidateurXsd.valider(xml.getBytes(StandardCharsets.UTF_8), xsd());
    }

    @Test
    void leReferentielFourniEstValide() throws Exception {
        List<String> erreurs = ValidateurXsd.valider(
                getClass().getResourceAsStream("/referentiel-qualite.xml"), xsd());
        assertTrue(erreurs.isEmpty(), "erreurs inattendues : " + erreurs);
    }

    @Test
    void leDocumentInvalideEstRejeteAvecPlusieursErreurs() throws Exception {
        List<String> erreurs = ValidateurXsd.valider(
                getClass().getResourceAsStream("/exemples/referentiel-invalide.xml"), xsd());
        assertFalse(erreurs.isEmpty());
        assertTrue(erreurs.size() >= 3, "attendu au moins 3 erreurs, obtenu : " + erreurs);
    }

    @Test
    void unDocumentMalFormeEstRejete() throws Exception {
        List<String> erreurs = valider("<referentiel version=\"1.0\"><typeLivrable></referentiel>");
        assertFalse(erreurs.isEmpty());
    }

    @Test
    void deuxReglesAvecLeMemeIdentifiantSontRejetees() throws Exception {
        String regle = "<regle id=\"R01\" metrique=\"nbTodo\" operateur=\"MAX\" seuil=\"5\" poids=\"10\" "
                + "severite=\"MINEURE\" bloquante=\"false\"><message>Message valide</message></regle>";
        String xml = "<referentiel version=\"1.0\" dateMiseAJour=\"2026-12-02\">"
                + "<typeLivrable code=\"RELEASE\" seuilConformite=\"80\">" + regle + regle + "</typeLivrable>"
                + "</referentiel>";
        List<String> erreurs = valider(xml);
        assertFalse(erreurs.isEmpty(), "le doublon d'identifiant aurait dû être refusé");
    }

    @Test
    void unTypeSansRegleEstRejete() throws Exception {
        String xml = "<referentiel version=\"1.0\" dateMiseAJour=\"2026-12-02\">"
                + "<typeLivrable code=\"RELEASE\" seuilConformite=\"80\"/></referentiel>";
        assertFalse(valider(xml).isEmpty());
    }
}
