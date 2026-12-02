package devtrack.rest.ressource;

import devtrack.rest.metier.IncidentService;
import devtrack.rest.metier.ModificationIncident;
import devtrack.rest.modele.Incident;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;

/**
 *   GET    /incidents                liste, filtres ?statut= ?severite= ?projetId=   200 / 400
 *   GET    /incidents/{id}           détail                                         200 / 404
 *   POST   /incidents                création (projetId dans le corps)               201 / 400
 *   PUT    /incidents/{id}           remplacement                                   200 / 400 / 404
 *   PATCH  /incidents/{id}           modification partielle (statut, assigne)       200 / 400 / 404
 *   DELETE /incidents/{id}           suppression                                    204 / 404
 */
@Path("incidents")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class IncidentRessource {

    private final IncidentService incidents = new IncidentService();

    @GET
    public List<Incident> lister(@QueryParam("statut") String statut, @QueryParam("severite") String severite,
                                 @QueryParam("projetId") Long projetId) {
        return incidents.lister(statut, severite, projetId);
    }

    @GET
    @Path("{id}")
    public Incident lire(@PathParam("id") long id) {
        return incidents.trouver(id);
    }

    @POST
    public Response creer(Incident incident, @Context UriInfo uriInfo) {
        Incident cree = incidents.creer(incident);
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build())
                .entity(cree).build();
    }

    @PUT
    @Path("{id}")
    public Incident modifier(@PathParam("id") long id, Incident incident) {
        return incidents.mettreAJour(id, incident);
    }

    @PATCH
    @Path("{id}")
    public Incident modifierPartiellement(@PathParam("id") long id, ModificationIncident modification) {
        return incidents.modifierPartiellement(id, modification);
    }

    @DELETE
    @Path("{id}")
    public Response supprimer(@PathParam("id") long id) {
        incidents.supprimer(id);
        return Response.noContent().build();
    }
}
