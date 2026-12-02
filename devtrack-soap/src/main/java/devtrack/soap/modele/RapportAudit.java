package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Résultat d'un audit : score, verdict et liste des règles violées. */
@XmlRootElement(name = "rapportAudit")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RapportAudit",
        propOrder = {"nomLivrable", "typeLivrable", "score", "seuilConformite", "verdict", "violations", "dateAudit"})
public class RapportAudit {

    private String nomLivrable;
    private String typeLivrable;
    /** Pourcentage de poids des règles respectées (0 à 100). */
    private int score;
    private int seuilConformite;
    private Verdict verdict;

    @XmlElementWrapper(name = "violations")
    @XmlElement(name = "violation")
    private List<Violation> violations = new ArrayList<>();

    /** Date de l'audit au format ISO 8601 (texte, pour rester simple côté JAXB). */
    private String dateAudit;

    public RapportAudit() {
    }

    public String getNomLivrable() {
        return nomLivrable;
    }

    public void setNomLivrable(String nomLivrable) {
        this.nomLivrable = nomLivrable;
    }

    public String getTypeLivrable() {
        return typeLivrable;
    }

    public void setTypeLivrable(String typeLivrable) {
        this.typeLivrable = typeLivrable;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getSeuilConformite() {
        return seuilConformite;
    }

    public void setSeuilConformite(int seuilConformite) {
        this.seuilConformite = seuilConformite;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public void setVerdict(Verdict verdict) {
        this.verdict = verdict;
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public void setViolations(List<Violation> violations) {
        this.violations = violations;
    }

    public String getDateAudit() {
        return dateAudit;
    }

    public void setDateAudit(String dateAudit) {
        this.dateAudit = dateAudit;
    }
}
