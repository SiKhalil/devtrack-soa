package devtrack.soap.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.Test;

/** JAXB seul, sans SOAP : conversion objet Java -> XML -> objet Java. */
class JaxbTest {

    @Test
    void unRapportSeConvertitEnXmlPuisRevientIdentique() throws Exception {
        RapportAudit original = new RapportAudit();
        original.setNomLivrable("Release Portail");
        original.setTypeLivrable("RELEASE");
        original.setScore(50);
        original.setSeuilConformite(70);
        original.setVerdict(Verdict.NON_CONFORME);
        original.setViolations(List.of(
                new Violation("R02", "bugsCritiques", "MAX", 0, 1, "CRITIQUE", true, "Aucun bug critique toléré.")));
        original.setDateAudit("2026-12-02T10:00:00+01:00");

        JAXBContext contexte = JAXBContext.newInstance(RapportAudit.class);
        Marshaller marshaller = contexte.createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
        StringWriter xml = new StringWriter();
        marshaller.marshal(original, xml);

        String texte = xml.toString();
        assertTrue(texte.contains("<rapportAudit"));
        assertTrue(texte.contains("<verdict>NON_CONFORME</verdict>"));
        assertTrue(texte.contains("<violation>"));

        RapportAudit relu = (RapportAudit) contexte.createUnmarshaller().unmarshal(new StringReader(texte));
        assertEquals("Release Portail", relu.getNomLivrable());
        assertEquals(Verdict.NON_CONFORME, relu.getVerdict());
        assertEquals(1, relu.getViolations().size());
        assertEquals("R02", relu.getViolations().get(0).getRegleId());
        assertEquals(1.0, relu.getViolations().get(0).getValeurMesuree());
    }
}
