package devtrack.xml;

/**
 * Une règle qualité lue dans le référentiel XML.
 * Exemple : « couvertureTests MIN 70 » signifie que la couverture doit être d'au moins 70.
 */
public record Regle(
        String id,
        String metrique,
        String operateur,
        double seuil,
        int poids,
        String severite,
        boolean bloquante,
        String message) {

    /** Indique si la valeur mesurée respecte la règle. */
    public boolean estRespectee(double valeur) {
        return switch (operateur) {
            case "MIN" -> valeur >= seuil;
            case "MAX" -> valeur <= seuil;
            case "EGAL" -> Double.compare(valeur, seuil) == 0;
            default -> throw new IllegalStateException("Opérateur inconnu : " + operateur);
        };
    }
}
