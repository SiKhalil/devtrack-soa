package devtrack.rest.ressource;

import devtrack.rest.metier.AuditService;
import devtrack.rest.metier.LivrableService;
import devtrack.rest.modele.Audit;
import devtrack.rest.modele.Livrable;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;

/**
 *   GET    /livrables/{id}          détail                       200 / 404
 *   PUT    /livrables/{id}          remplacement                 200 / 400 / 404 / 409
 *   DELETE /livrables/{id}          suppression (avec ses audits) 204 / 404
 *   GET    /livrables/{id}/audits   historique des audits        200 / 404
 *   POST   /livrables/{id}/audits   enregistre un audit          201 / 400 / 404
 */
@Path("livrables")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LivrableRessource {

    private final LivrableService livrables = new LivrableService();
    private final AuditService audits = new AuditService();

    @GET
    @Path("{id}")
    public Livrable lire(@PathParam("id") long id) {
        return livrables.trouver(id);
    }

    @PUT
    @Path("{id}")
    public Livrable modifier(@PathParam("id") long id, Livrable livrable) {
        return livrables.mettreAJour(id, livrable);
    }

    @DELETE
    @Path("{id}")
    public Response supprimer(@PathParam("id") long id) {
        livrables.supprimer(id);
        return Response.noContent().build();
    }

    @GET
    @Path("{id}/audits")
    public List<Audit> historique(@PathParam("id") long id) {
        return audits.listerParLivrable(id);
    }

    @POST
    @Path("{id}/audits")
    public Response enregistrerAudit(@PathParam("id") long id, Audit audit, @Context UriInfo uriInfo) {
        Audit cree = audits.enregistrer(id, audit);
        return Response.created(uriInfo.getBaseUriBuilder().path("audits").path(String.valueOf(cree.getId())).build())
                .entity(cree).build();
    }
}
