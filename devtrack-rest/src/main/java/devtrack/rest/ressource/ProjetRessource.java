package devtrack.rest.ressource;

import devtrack.rest.metier.LivrableService;
import devtrack.rest.metier.ProjetService;
import devtrack.rest.modele.Livrable;
import devtrack.rest.modele.Projet;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;
import java.util.List;

/**
 * Couche RESSOURCE : traduit HTTP (verbe, adresse, code de statut) en appels au service métier.
 * Elle ne contient aucune règle métier.
 *
 *   GET    /projets                  liste (filtre facultatif ?responsable=)      200
 *   GET    /projets/{id}             détail                                       200 / 404
 *   POST   /projets                  création                                     201 + Location / 400 / 409
 *   PUT    /projets/{id}             remplacement                                 200 / 400 / 404 / 409
 *   DELETE /projets/{id}             suppression                                  204 / 404 / 409
 *   GET    /projets/{id}/livrables   livrables du projet                          200 / 404
 *   POST   /projets/{id}/livrables   dépôt d'un livrable                          201 / 400 / 404 / 409
 */
@Path("projets")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProjetRessource {

    private final ProjetService projets = new ProjetService();
    private final LivrableService livrables = new LivrableService();

    @GET
    public List<Projet> lister(@QueryParam("responsable") String responsable) {
        return projets.lister(responsable);
    }

    @GET
    @Path("{id}")
    public Projet lire(@PathParam("id") long id) {
        return projets.trouver(id);
    }

    @POST
    public Response creer(Projet projet, @Context UriInfo uriInfo) {
        Projet cree = projets.creer(projet);
        // 201 Created + en-tête Location : l'adresse de la ressource qui vient d'être créée
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build())
                .entity(cree).build();
    }

    @PUT
    @Path("{id}")
    public Projet modifier(@PathParam("id") long id, Projet projet) {
        return projets.mettreAJour(id, projet);
    }

    @DELETE
    @Path("{id}")
    public Response supprimer(@PathParam("id") long id) {
        projets.supprimer(id);
        return Response.noContent().build(); // 204 : succès, rien à renvoyer
    }

    @GET
    @Path("{id}/livrables")
    public List<Livrable> listerLivrables(@PathParam("id") long projetId) {
        return livrables.listerParProjet(projetId);
    }

    @POST
    @Path("{id}/livrables")
    public Response deposerLivrable(@PathParam("id") long projetId, Livrable livrable, @Context UriInfo uriInfo) {
        Livrable cree = livrables.creer(projetId, livrable);
        return Response.created(uriInfo.getBaseUriBuilder().path("livrables").path(String.valueOf(cree.getId())).build())
                .entity(cree).build();
    }
}
