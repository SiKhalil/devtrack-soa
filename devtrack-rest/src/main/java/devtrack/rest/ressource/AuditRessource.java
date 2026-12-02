package devtrack.rest.ressource;

import devtrack.rest.metier.AuditService;
import devtrack.rest.modele.Audit;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 *   GET /audits/{id}   détail d'un audit (c'est l'adresse renvoyée dans Location après POST /livrables/{id}/audits)
 */
@Path("audits")
@Produces(MediaType.APPLICATION_JSON)
public class AuditRessource {

    private final AuditService audits = new AuditService();

    @GET
    @Path("{id}")
    public Audit lire(@PathParam("id") long id) {
        return audits.trouver(id);
    }
}
