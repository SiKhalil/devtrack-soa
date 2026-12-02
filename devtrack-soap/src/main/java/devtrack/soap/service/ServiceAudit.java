package devtrack.soap.service;

import devtrack.soap.modele.AuditException;
import devtrack.soap.modele.Contrat;
import devtrack.soap.modele.LivrableAAuditer;
import devtrack.soap.modele.RapportAudit;
import devtrack.soap.modele.RegleInfo;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;
import java.util.List;

/**
 * Le CONTRAT du service (interface d'extrémité de service, SEI) : c'est d'elle que JAX-WS
 * déduit le WSDL. Les annotations décident des noms qui apparaîtront dans le contrat.
 */
@WebService(name = "ServiceAudit", targetNamespace = Contrat.NAMESPACE)
@SOAPBinding(style = SOAPBinding.Style.DOCUMENT, use = SOAPBinding.Use.LITERAL,
        parameterStyle = SOAPBinding.ParameterStyle.WRAPPED)
public interface ServiceAudit {

    /** Audite un livrable à partir de ses métriques et renvoie le rapport (score, verdict, violations). */
    @WebMethod(operationName = "auditerLivrable")
    @WebResult(name = "rapport")
    RapportAudit auditerLivrable(@WebParam(name = "livrable") LivrableAAuditer livrable) throws AuditException;

    /** Liste les règles qualité applicables à un type de livrable. */
    @WebMethod(operationName = "listerRegles")
    @WebResult(name = "regle")
    List<RegleInfo> listerRegles(@WebParam(name = "typeLivrable") String typeLivrable) throws AuditException;

    /** Liste les types de livrable connus du référentiel. */
    @WebMethod(operationName = "listerTypesLivrable")
    @WebResult(name = "type")
    List<String> listerTypesLivrable();
}
