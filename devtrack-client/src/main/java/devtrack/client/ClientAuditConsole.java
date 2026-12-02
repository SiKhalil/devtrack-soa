package devtrack.client;

import devtrack.client.soap.AuditException;
import devtrack.client.soap.LivrableAAuditer;
import devtrack.client.soap.RapportAudit;
import devtrack.client.soap.RegleInfo;
import devtrack.client.soap.ServiceAudit;
import devtrack.client.soap.ServiceAuditService;
import devtrack.client.soap.Violation;
import java.net.URL;
import javax.xml.namespace.QName;

/**
 * Client de démonstration du service SOAP (étape « consommation » du cycle de vie).
 * Il n'utilise QUE le proxy généré par wsimport : aucune classe du serveur n'est partagée.
 * (Cette console sert à la démonstration de la phase 2 ; l'interface JavaFX la remplacera.)
 */
public final class ClientAuditConsole {

    private ClientAuditConsole() {
    }

    public static void main(String[] args) throws Exception {
        String adresse = args.length > 0 ? args[0] : "http://localhost:8081/audit?wsdl";

        // 1. Le proxy est construit à partir du WSDL publié.
        ServiceAuditService fabrique = new ServiceAuditService(new URL(adresse),
                new QName("http://devtrack/audit", "ServiceAuditService"));
        ServiceAudit service = fabrique.getServiceAuditPort();

        // 2. Appels de méthodes ordinaires : le proxy fabrique et décode les messages SOAP.
        System.out.println("Types de livrable : " + service.listerTypesLivrable());

        System.out.println("\nRègles applicables à une RELEASE :");
        for (RegleInfo r : service.listerRegles("RELEASE")) {
            System.out.printf("  %s  %s %s %.0f  (poids %d, %s%s)%n", r.getId(), r.getMetrique(), r.getOperateur(),
                    r.getSeuil(), r.getPoids(), r.getSeverite(), r.isBloquante() ? ", bloquante" : "");
        }

        System.out.println("\nAudit de « Release Portail 1.1 » :");
        afficher(service.auditerLivrable(livrable("Release Portail", "RELEASE", "1.1", 65, 1, true, 12)));

        System.out.println("\nAudit de « Release Portail 1.0 » :");
        afficher(service.auditerLivrable(livrable("Release Portail", "RELEASE", "1.0", 82.5, 0, true, 3)));

        // 3. Gestion d'erreur : le SOAP Fault revient sous forme d'exception Java typée.
        System.out.println("\nAudit d'un type inexistant :");
        try {
            service.auditerLivrable(livrable("Mon livrable", "PROTOTYPE", "1.0", 50, 0, true, 0));
        } catch (AuditException e) {
            System.out.println("  SOAP Fault reçu -> code=" + e.getFaultInfo().getCode()
                    + " | message=" + e.getMessage());
        }
    }

    private static LivrableAAuditer livrable(String nom, String type, String version, double couverture, int bugs,
                                             boolean documentation, int todo) {
        LivrableAAuditer l = new LivrableAAuditer();
        l.setNom(nom);
        l.setType(type);
        l.setVersion(version);
        l.setCouvertureTests(couverture);
        l.setBugsCritiques(bugs);
        l.setDocumentationPresente(documentation);
        l.setNbTodo(todo);
        return l;
    }

    private static void afficher(RapportAudit rapport) {
        System.out.println("  verdict = " + rapport.getVerdict() + " | score = " + rapport.getScore()
                + "/100 (seuil " + rapport.getSeuilConformite() + ")");
        for (Violation v : rapport.getViolations().getViolation()) {
            System.out.println("  - " + v.getRegleId() + " [" + v.getSeverite() + (v.isBloquante() ? ", bloquante" : "")
                    + "] " + v.getMessage() + " (mesuré : " + v.getValeurMesuree() + ")");
        }
    }
}
