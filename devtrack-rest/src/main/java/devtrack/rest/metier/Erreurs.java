package devtrack.rest.metier;

import devtrack.rest.erreur.RequeteInvalideException;
import java.util.ArrayList;
import java.util.List;

/** Petit collecteur d'erreurs de validation : on les cumule toutes, puis on répond une seule fois (400). */
final class Erreurs {

    private final List<String> messages = new ArrayList<>();

    Erreurs exiger(boolean condition, String message) {
        if (!condition) {
            messages.add(message);
        }
        return this;
    }

    /** Vrai si le texte est non vide et ne dépasse pas la longueur maximale. */
    static boolean texte(String valeur, int longueurMax) {
        return valeur != null && !valeur.isBlank() && valeur.length() <= longueurMax;
    }

    /** Vrai si le texte est absent ou ne dépasse pas la longueur maximale (champ facultatif). */
    static boolean texteFacultatif(String valeur, int longueurMax) {
        return valeur == null || valeur.length() <= longueurMax;
    }

    void leverSiErreurs() {
        if (!messages.isEmpty()) {
            throw new RequeteInvalideException(messages);
        }
    }
}
