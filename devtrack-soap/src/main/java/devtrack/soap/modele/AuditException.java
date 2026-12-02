package devtrack.soap.modele;

import jakarta.xml.ws.WebFault;

/**
 * Erreur métier du service d'audit. Grâce à @WebFault, JAX-WS la transforme en SOAP Fault
 * et la déclare dans le WSDL. Le client reçoit la même exception Java reconstruite.
 */
@WebFault(name = "AuditFault", targetNamespace = Contrat.NAMESPACE)
public class AuditException extends Exception {

    public static final String TYPE_INCONNU = "TYPE_INCONNU";
    public static final String DONNEES_INVALIDES = "DONNEES_INVALIDES";

    private final DetailErreur faultInfo;

    public AuditException(String message, DetailErreur faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    /** Méthode imposée par JAX-WS : renvoie le contenu du détail de la faute. */
    public DetailErreur getFaultInfo() {
        return faultInfo;
    }

    public static AuditException typeInconnu(String type) {
        return new AuditException("Type de livrable inconnu : " + type,
                new DetailErreur(TYPE_INCONNU, "Le type '" + type + "' n'existe pas dans le référentiel."));
    }

    public static AuditException donneesInvalides(String detail) {
        return new AuditException("Données invalides : " + detail, new DetailErreur(DONNEES_INVALIDES, detail));
    }
}
