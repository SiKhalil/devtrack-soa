package devtrack.rest.modele;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Un incident signalé sur un projet et, éventuellement, sur un de ses livrables. */
@Entity
@Table(name = "incident")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "projet_id", nullable = false, updatable = false)
    private Long projetId;

    @Column(name = "livrable_id")
    private Long livrableId;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severite severite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutIncident statut = StatutIncident.OUVERT;

    @Column(length = 100)
    private String assigne;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_maj", nullable = false)
    private LocalDateTime dateMaj;

    public Incident() {
    }

    @PrePersist
    void avantInsertion() {
        dateCreation = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        dateMaj = dateCreation;
    }

    @PreUpdate
    void avantModification() {
        dateMaj = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void copierDepuis(Incident autre) {
        this.livrableId = autre.livrableId;
        this.titre = autre.titre;
        this.description = autre.description;
        this.severite = autre.severite;
        this.statut = autre.statut;
        this.assigne = autre.assigne;
    }

    public void rattacherAuProjet(Long projetId) {
        this.projetId = projetId;
    }

    public void changerStatut(StatutIncident statut) {
        this.statut = statut;
    }

    public void assignerA(String assigne) {
        this.assigne = assigne;
    }

    public Long getId() {
        return id;
    }

    public Long getProjetId() {
        return projetId;
    }

    public Long getLivrableId() {
        return livrableId;
    }

    public String getTitre() {
        return titre;
    }

    public String getDescription() {
        return description;
    }

    public Severite getSeverite() {
        return severite;
    }

    public StatutIncident getStatut() {
        return statut;
    }

    public String getAssigne() {
        return assigne;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public LocalDateTime getDateMaj() {
        return dateMaj;
    }
}
