package devtrack.rest.erreur;

import java.util.List;

/** 409 Conflict : la demande est valide mais incompatible avec l'état actuel des données. */
public class ConflitException extends ErreurMetier {

    public ConflitException(String message) {
        super(409, message, List.of());
    }
}
