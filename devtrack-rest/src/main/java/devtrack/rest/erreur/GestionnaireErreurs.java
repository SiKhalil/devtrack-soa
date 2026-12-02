package devtrack.rest.erreur;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.hibernate.exception.ConstraintViolationException;

/**
 * Transforme TOUTE exception en réponse JSON cohérente avec le bon code HTTP.
 * Ainsi le client reçoit toujours {statut, erreur, message, details, chemin}, jamais une page HTML ni une trace Java.
 */
@Provider
public class GestionnaireErreurs implements ExceptionMapper<Throwable> {

    private static final Logger JOURNAL = Logger.getLogger(GestionnaireErreurs.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable exception) {
        int statut;
        String message;
        List<String> details = List.of();

        if (exception instanceof ErreurMetier erreur) {
            statut = erreur.getStatut();
            message = erreur.getMessage();
            details = erreur.getDetails();
        } else if (exception instanceof JsonProcessingException json) {
            statut = 400;
            message = "Corps JSON illisible ou contenant une valeur non reconnue.";
            details = List.of(decrire(json));
        } else if (exception instanceof WebApplicationException web) {
            statut = web.getResponse().getStatus();
            message = messageHttp(statut);
        } else if (contientViolationDeContrainte(exception)) {
            // Filet de sécurité : une contrainte de la base (unicité, clé étrangère) a refusé l'opération.
            statut = 409;
            message = "L'opération viole une contrainte d'intégrité de la base de données.";
        } else {
            statut = 500;
            message = "Erreur interne du serveur.";
            JOURNAL.log(Level.SEVERE, "Erreur inattendue", exception);
        }

        CorpsErreur corps = new CorpsErreur(statut, raisonHttp(statut), message, details, chemin());
        return Response.status(statut).type(MediaType.APPLICATION_JSON).entity(corps).build();
    }

    private String chemin() {
        return uriInfo == null ? null : "/" + uriInfo.getPath();
    }

    private static String raisonHttp(int statut) {
        Response.Status s = Response.Status.fromStatusCode(statut);
        return s == null ? "Erreur" : s.getReasonPhrase();
    }

    private static String messageHttp(int statut) {
        return switch (statut) {
            case 404 -> "Ressource introuvable : vérifiez l'adresse demandée.";
            case 405 -> "Méthode HTTP non autorisée sur cette ressource.";
            case 406 -> "Format de réponse non disponible : cette API répond en application/json.";
            case 415 -> "Type de contenu non supporté : envoyez du application/json.";
            default -> raisonHttp(statut);
        };
    }

    /** Décrit un défaut de JSON en nommant le champ en cause quand on le connaît. */
    private static String decrire(JsonProcessingException e) {
        if (e instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            String champ = mapping.getPath().get(mapping.getPath().size() - 1).getFieldName();
            return "Valeur invalide pour le champ '" + champ + "'.";
        }
        return "JSON mal formé (ligne " + (e.getLocation() == null ? "?" : e.getLocation().getLineNr()) + ").";
    }

    private static boolean contientViolationDeContrainte(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException) {
                return true;
            }
        }
        return false;
    }
}
