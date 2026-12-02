package devtrack.rest.erreur;

import java.util.List;

/** 400 Bad Request : les données envoyées ne respectent pas les règles de validation. */
public class RequeteInvalideException extends ErreurMetier {

    public RequeteInvalideException(List<String> details) {
        super(400, "Les données envoyées sont invalides.", details);
    }

    public RequeteInvalideException(String detail) {
        this(List.of(detail));
    }
}
