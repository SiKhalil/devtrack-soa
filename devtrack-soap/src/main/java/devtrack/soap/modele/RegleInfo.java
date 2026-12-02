package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Description d'une règle du référentiel, telle qu'exposée aux clients du service. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RegleInfo",
        propOrder = {"id", "metrique", "operateur", "seuil", "poids", "severite", "bloquante", "message"})
public class RegleInfo {

    private String id;
    private String metrique;
    private String operateur;
    private double seuil;
    private int poids;
    private String severite;
    private boolean bloquante;
    private String message;

    public RegleInfo() {
    }

    public RegleInfo(String id, String metrique, String operateur, double seuil, int poids, String severite,
                     boolean bloquante, String message) {
        this.id = id;
        this.metrique = metrique;
        this.operateur = operateur;
        this.seuil = seuil;
        this.poids = poids;
        this.severite = severite;
        this.bloquante = bloquante;
        this.message = message;
    }

    public String getId() {
        return id;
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

    public int getPoids() {
        return poids;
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
