package devtrack.rest.modele;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Historique d'un audit : le résultat calculé par le service SOAP, enregistré ici par le client.
 * L'API REST ne recalcule rien, elle conserve seulement le résultat.
 */
@Entity
@Table(name = "audit")
public class Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "livrable_id", nullable = false, updatable = false)
    private Long livrableId;

    @Column(nullable = false)
    private Integer score;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerdictAudit verdict;

    /** Règles violées, en texte libre (par exemple « R01, R02 »). */
    @Column(length = 4000)
    private String violations;

    @Column(name = "date_audit", nullable = false, updatable = false)
    private LocalDateTime dateAudit;

    public Audit() {
    }

    @PrePersist
    void avantInsertion() {
        dateAudit = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void copierDepuis(Audit autre) {
        this.score = autre.score;
        this.verdict = autre.verdict;
        this.violations = autre.violations;
    }

    public void rattacherAuLivrable(Long livrableId) {
        this.livrableId = livrableId;
    }

    public Long getId() {
        return id;
    }

    public Long getLivrableId() {
        return livrableId;
    }

    public Integer getScore() {
        return score;
    }

    public VerdictAudit getVerdict() {
        return verdict;
    }

    public String getViolations() {
        return violations;
    }

    public LocalDateTime getDateAudit() {
        return dateAudit;
    }
}
