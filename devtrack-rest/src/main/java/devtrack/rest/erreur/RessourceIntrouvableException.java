package devtrack.rest.erreur;

import java.util.List;

/** 404 Not Found : la ressource demandée n'existe pas. */
public class RessourceIntrouvableException extends ErreurMetier {

    public RessourceIntrouvableException(String typeRessource, long id) {
        super(404, typeRessource + " " + id + " introuvable.", List.of());
    }
}
