package devtrack.soap;

import devtrack.soap.service.ServiceAuditImpl;
import jakarta.xml.ws.Endpoint;

/**
 * Étape « publication » du cycle de vie : Endpoint.publish démarre un petit serveur HTTP,
 * génère le WSDL à partir des annotations et se met à l'écoute des requêtes SOAP.
 */
public final class PublicateurAudit {

    public static final String ADRESSE_PAR_DEFAUT = "http://localhost:8081/audit";

    private PublicateurAudit() {
    }

    public static void main(String[] args) {
        String adresse = args.length > 0 ? args[0] : ADRESSE_PAR_DEFAUT;
        Endpoint point = Endpoint.publish(adresse, new ServiceAuditImpl());
        Runtime.getRuntime().addShutdownHook(new Thread(point::stop));

        System.out.println("Service d'audit SOAP publié.");
        System.out.println("  WSDL : " + adresse + "?wsdl");
        System.out.println("  XSD  : " + adresse + "?xsd=1");
        System.out.println("Ctrl+C pour arrêter.");
    }
}
