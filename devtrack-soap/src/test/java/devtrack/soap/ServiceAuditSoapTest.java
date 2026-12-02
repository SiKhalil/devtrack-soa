package devtrack.soap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import devtrack.soap.modele.AuditException;
import devtrack.soap.modele.Contrat;
import devtrack.soap.modele.LivrableAAuditer;
import devtrack.soap.modele.RapportAudit;
import devtrack.soap.modele.Verdict;
import devtrack.soap.service.ServiceAudit;
import devtrack.soap.service.ServiceAuditImpl;
import jakarta.xml.ws.Endpoint;
import jakarta.xml.ws.Service;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.xml.namespace.QName;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Test d'intégration du cycle de vie : publication réelle du service sur un port libre,
 * consultation du WSDL, puis appels SOAP réels (sérialisation JAXB, HTTP, SOAP Fault).
 */
class ServiceAuditSoapTest {

    private static Endpoint point;
    private static String adresse;
    private static ServiceAudit client;

    @BeforeAll
    static void publier() throws Exception {
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        adresse = "http://localhost:" + port + "/audit";
        point = Endpoint.publish(adresse, new ServiceAuditImpl());

        // Client dynamique : le proxy est construit à partir du WSDL publié.
        Service service = Service.create(new URL(adresse + "?wsdl"),
                new QName(Contrat.NAMESPACE, "ServiceAuditService"));
        client = service.getPort(ServiceAudit.class);
    }

    @AfterAll
    static void arreter() {
        point.stop();
    }

    private static String lire(String url) throws IOException {
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void leWsdlEstPublieEtDecritLesOperations() throws Exception {
        String wsdl = lire(adresse + "?wsdl");
        assertTrue(wsdl.contains("auditerLivrable"));
        assertTrue(wsdl.contains("listerRegles"));
        assertTrue(wsdl.contains("listerTypesLivrable"));
        assertTrue(wsdl.contains("AuditFault"), "la faute doit figurer dans le contrat");
    }

    @Test
    void leXsdGenereContientLesTypesMetier() throws Exception {
        String xsd = lire(adresse + "?xsd=1");
        assertTrue(xsd.contains("RapportAudit"));
        assertTrue(xsd.contains("LivrableAAuditer"));
        assertTrue(xsd.contains("NON_CONFORME"), "l'énumération Verdict doit être dans le schéma");
    }

    @Test
    void auditerUneReleaseNonConformeParSoap() throws Exception {
        RapportAudit r = client.auditerLivrable(new LivrableAAuditer("Release Portail", "RELEASE", "1.1", 65, 1, true, 12));
        assertEquals(Verdict.NON_CONFORME, r.getVerdict());
        assertEquals(50, r.getScore());
        assertEquals(2, r.getViolations().size());
        assertNotNull(r.getDateAudit());
    }

    @Test
    void listerLesTypesEtLesReglesParSoap() throws Exception {
        assertEquals(3, client.listerTypesLivrable().size());
        assertEquals(4, client.listerRegles("RELEASE").size());
    }

    @Test
    void unTypeInconnuProvoqueUnSoapFaultTypeParLeClient() {
        AuditException e = assertThrows(AuditException.class,
                () -> client.auditerLivrable(new LivrableAAuditer("x", "INCONNU", "1", 50, 0, true, 0)));
        assertEquals(AuditException.TYPE_INCONNU, e.getFaultInfo().getCode());
    }

    @Test
    void desDonneesInvalidesProvoquentUnSoapFault() {
        AuditException e = assertThrows(AuditException.class,
                () -> client.auditerLivrable(new LivrableAAuditer("x", "RELEASE", "1", 150, 0, true, 0)));
        assertEquals(AuditException.DONNEES_INVALIDES, e.getFaultInfo().getCode());
    }
}
