package devtrack.client.service;

import devtrack.client.modele.Livrable;
import devtrack.client.soap.AuditException;
import devtrack.client.soap.LivrableAAuditer;
import devtrack.client.soap.RapportAudit;
import devtrack.client.soap.RegleInfo;
import devtrack.client.soap.ServiceAudit;
import devtrack.client.soap.ServiceAuditService;
import jakarta.xml.ws.BindingProvider;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import javax.xml.namespace.QName;

/**
 * Façade du service SOAP : cache le proxy généré par wsimport au reste de l'application.
 * Le proxy est créé au premier appel (il télécharge le WSDL) et réessayé si le service était arrêté.
 */
public class ServiceAuditClient {

    private final String adresseWsdl;
    private ServiceAudit proxy;

    /** @param adresseWsdl par exemple http://localhost:8081/audit?wsdl */
    public ServiceAuditClient(String adresseWsdl) {
        this.adresseWsdl = adresseWsdl;
    }

    public String getAdresseWsdl() {
        return adresseWsdl;
    }

    private synchronized ServiceAudit proxy() throws MalformedURLException {
        if (proxy == null) {
            ServiceAuditService fabrique = new ServiceAuditService(new URL(adresseWsdl),
                    new QName("http://devtrack/audit", "ServiceAuditService"));
            ServiceAudit nouveau = fabrique.getServiceAuditPort();
            // Sans délai, une panne du service figerait l'appel indéfiniment.
            ((BindingProvider) nouveau).getRequestContext().put("com.sun.xml.ws.connect.timeout", 3000);
            ((BindingProvider) nouveau).getRequestContext().put("com.sun.xml.ws.request.timeout", 10000);
            proxy = nouveau;
        }
        return proxy;
    }

    /**
     * Appel SOAP : calcule le rapport d'audit d'un livrable.
     * Les appels sont sérialisés (synchronized) : l'interface peut en lancer deux en même temps (rapport + règles)
     * et un proxy JAX-WS n'est pas garanti thread-safe, surtout lors de son premier usage.
     */
    public synchronized RapportAudit auditer(Livrable l) throws AuditException, MalformedURLException {
        LivrableAAuditer demande = new LivrableAAuditer();
        demande.setNom(l.nom());
        demande.setType(l.type());
        demande.setVersion(l.version());
        demande.setCouvertureTests(l.couvertureTests().doubleValue());
        demande.setBugsCritiques(l.bugsCritiques());
        demande.setDocumentationPresente(Boolean.TRUE.equals(l.documentationPresente()));
        demande.setNbTodo(l.nbTodo());
        return proxy().auditerLivrable(demande);
    }

    /** Appel SOAP : règles applicables à un type de livrable. */
    public synchronized List<RegleInfo> regles(String typeLivrable) throws AuditException, MalformedURLException {
        return proxy().listerRegles(typeLivrable);
    }
}
