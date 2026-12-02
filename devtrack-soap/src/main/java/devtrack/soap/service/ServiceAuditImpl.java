package devtrack.soap.service;

import devtrack.soap.metier.MoteurAudit;
import devtrack.soap.modele.AuditException;
import devtrack.soap.modele.Contrat;
import devtrack.soap.modele.LivrableAAuditer;
import devtrack.soap.modele.RapportAudit;
import devtrack.soap.modele.RegleInfo;
import devtrack.xml.ReferentielQualite;
import jakarta.jws.WebService;
import java.util.List;

/**
 * Couche SERVICE : l'implémentation exposée en SOAP. Elle ne contient aucune logique,
 * elle délègue au moteur métier ; son rôle est uniquement de relier le contrat au métier.
 */
@WebService(endpointInterface = "devtrack.soap.service.ServiceAudit",
        serviceName = "ServiceAuditService",
        portName = "ServiceAuditPort",
        targetNamespace = Contrat.NAMESPACE)
public class ServiceAuditImpl implements ServiceAudit {

    private final MoteurAudit moteur;

    /** Constructeur sans argument exigé par JAX-WS : charge le référentiel fourni avec l'application. */
    public ServiceAuditImpl() {
        this(new MoteurAudit(ReferentielQualite.chargerParDefaut()));
    }

    public ServiceAuditImpl(MoteurAudit moteur) {
        this.moteur = moteur;
    }

    @Override
    public RapportAudit auditerLivrable(LivrableAAuditer livrable) throws AuditException {
        return moteur.auditer(livrable);
    }

    @Override
    public List<RegleInfo> listerRegles(String typeLivrable) throws AuditException {
        return moteur.regles(typeLivrable);
    }

    @Override
    public List<String> listerTypesLivrable() {
        return moteur.typesLivrable();
    }
}
