package devtrack.client.ihm;

/**
 * Feu tricolore affiché pour un rapport d'audit :
 *   rouge  : NON CONFORME (règle bloquante violée ou score sous le seuil) ;
 *   orange : CONFORME, mais au moins une règle non bloquante n'est pas respectée (alerte) ;
 *   vert   : CONFORME, aucune règle violée.
 * Le service SOAP ne renvoie que CONFORME ou NON_CONFORME : l'orange est déduit côté client
 * à partir de la liste des violations.
 */
public record EtatBadge(String texte, String classeCss) {

    public static EtatBadge pour(boolean conforme, int nombreViolations) {
        if (!conforme) {
            return new EtatBadge("NON CONFORME", "badge-non-conforme");
        }
        if (nombreViolations > 0) {
            return new EtatBadge("CONFORME + ALERTE", "badge-alerte");
        }
        return new EtatBadge("CONFORME", "badge-conforme");
    }
}
