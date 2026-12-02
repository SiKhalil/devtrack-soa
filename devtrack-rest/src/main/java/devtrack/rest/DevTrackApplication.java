package devtrack.rest;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * Point d'entrée de l'API : toutes les adresses commencent par /api.
 * Jersey parcourt le package pour trouver les ressources (@Path) et les fournisseurs (@Provider).
 */
@ApplicationPath("/api")
public class DevTrackApplication extends ResourceConfig {

    public DevTrackApplication() {
        packages("devtrack.rest");
        // Jackson sans ses gestionnaires d'erreurs intégrés (qui répondent en texte brut) :
        // les erreurs de JSON sont traitées par GestionnaireErreurs, au même format que toutes les autres.
        register(JacksonFeature.withoutExceptionMappers());
    }
}
