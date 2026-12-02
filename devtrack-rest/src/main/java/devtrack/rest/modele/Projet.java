package devtrack.rest.modele;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Un projet suivi par un responsable. Cette classe est à la fois l'entité JPA (table « projet »)
 * et le document JSON échangé par l'API : le mapping JSON se fait sur les champs.
 */
@Entity
@Table(name = "projet", uniqueConstraints = @UniqueConstraint(name = "uq_projet_nom", columnNames = "nom"))
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 100)
    private String responsable;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    public Projet() {
    }

    @PrePersist
    void avantInsertion() {
        // Précision à la seconde, comme la colonne DATETIME : la réponse du POST est identique à un GET ultérieur.
        dateCreation = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    /** Recopie les champs modifiables : l'identifiant et la date de création ne viennent jamais du client. */
    public void copierDepuis(Projet autre) {
        this.nom = autre.nom;
        this.description = autre.description;
        this.responsable = autre.responsable;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getDescription() {
        return description;
    }

    public String getResponsable() {
        return responsable;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }
}
