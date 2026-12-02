package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Une règle du référentiel qui n'est pas respectée par le livrable audité. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Violation",
        propOrder = {"regleId", "metrique", "operateur", "seuil", "valeurMesuree", "severite", "bloquante", "message"})
public class Violation {

    private String regleId;
    private String metrique;
    private String operateur;
    private double seuil;
    private double valeurMesuree;
    private String severite;
    private boolean bloquante;
    private String message;

    public Violation() {
    }

    public Violation(String regleId, String metrique, String operateur, double seuil, double valeurMesuree,
                     String severite, boolean bloquante, String message) {
        this.regleId = regleId;
        this.metrique = metrique;
        this.operateur = operateur;
        this.seuil = seuil;
        this.valeurMesuree = valeurMesuree;
        this.severite = severite;
        this.bloquante = bloquante;
        this.message = message;
    }

    public String getRegleId() {
        return regleId;
    }

    public String getMetrique() {
        return metrique;
    }

    public String getOperateur() {
        return operateur;
    }

    public double getSeuil() {
        return seuil;
    }

    public double getValeurMesuree() {
        return valeurMesuree;
    }

    public String getSeverite() {
        return severite;
    }

    public boolean isBloquante() {
        return bloquante;
    }

    public String getMessage() {
        return message;
    }
}
