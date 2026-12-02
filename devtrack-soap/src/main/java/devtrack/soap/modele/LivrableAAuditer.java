package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Données d'un livrable envoyées au service d'audit : son type et ses métriques mesurées. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "LivrableAAuditer",
        propOrder = {"nom", "type", "version", "couvertureTests", "bugsCritiques", "documentationPresente", "nbTodo"})
public class LivrableAAuditer {

    private String nom;
    /** Code du type : RELEASE, RAPPORT_TESTS ou DOCUMENTATION (défini par le référentiel XML). */
    private String type;
    private String version;
    private double couvertureTests;
    private int bugsCritiques;
    private boolean documentationPresente;
    private int nbTodo;

    /** Constructeur sans argument exigé par JAXB. */
    public LivrableAAuditer() {
    }

    public LivrableAAuditer(String nom, String type, String version, double couvertureTests, int bugsCritiques,
                            boolean documentationPresente, int nbTodo) {
        this.nom = nom;
        this.type = type;
        this.version = version;
        this.couvertureTests = couvertureTests;
        this.bugsCritiques = bugsCritiques;
        this.documentationPresente = documentationPresente;
        this.nbTodo = nbTodo;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public double getCouvertureTests() {
        return couvertureTests;
    }

    public void setCouvertureTests(double couvertureTests) {
        this.couvertureTests = couvertureTests;
    }

    public int getBugsCritiques() {
        return bugsCritiques;
    }

    public void setBugsCritiques(int bugsCritiques) {
        this.bugsCritiques = bugsCritiques;
    }

    public boolean isDocumentationPresente() {
        return documentationPresente;
    }

    public void setDocumentationPresente(boolean documentationPresente) {
        this.documentationPresente = documentationPresente;
    }

    public int getNbTodo() {
        return nbTodo;
    }

    public void setNbTodo(int nbTodo) {
        this.nbTodo = nbTodo;
    }
}
