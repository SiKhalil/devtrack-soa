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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Un livrable remis dans un projet, avec les métriques qualité mesurées.
 * Le lien vers le projet est gardé sous forme d'identifiant (projetId) : la clé étrangère est dans la base
 * et les règles d'existence sont vérifiées par la couche métier.
 */
@Entity
@Table(name = "livrable", uniqueConstraints = @UniqueConstraint(name = "uq_livrable",
        columnNames = {"projet_id", "nom", "version"}))
public class Livrable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "projet_id", nullable = false, updatable = false)
    private Long projetId;

    @Column(nullable = false, length = 100)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeLivrable type;

    @Column(nullable = false, length = 20)
    private String version;

    @Column(name = "couverture_tests", nullable = false, precision = 5, scale = 2)
    private BigDecimal couvertureTests;

    @Column(name = "bugs_critiques", nullable = false)
    private Integer bugsCritiques = 0;

    @Column(name = "documentation_presente", nullable = false)
    private Boolean documentationPresente = false;

    @Column(name = "nb_todo", nullable = false)
    private Integer nbTodo = 0;

    @Column(name = "date_depot", nullable = false, updatable = false)
    private LocalDateTime dateDepot;

    public Livrable() {
    }

    @PrePersist
    void avantInsertion() {
        dateDepot = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void copierDepuis(Livrable autre) {
        this.nom = autre.nom;
        this.type = autre.type;
        this.version = autre.version;
        this.couvertureTests = autre.couvertureTests;
        this.bugsCritiques = autre.bugsCritiques;
        this.documentationPresente = autre.documentationPresente;
        this.nbTodo = autre.nbTodo;
    }

    /** Rattache un nouveau livrable à son projet (fait par le service, jamais par le client). */
    public void rattacherAuProjet(Long projetId) {
        this.projetId = projetId;
    }

    public Long getId() {
        return id;
    }

    public Long getProjetId() {
        return projetId;
    }

    public String getNom() {
        return nom;
    }

    public TypeLivrable getType() {
        return type;
    }

    public String getVersion() {
        return version;
    }

    public BigDecimal getCouvertureTests() {
        return couvertureTests;
    }

    public Integer getBugsCritiques() {
        return bugsCritiques;
    }

    public Boolean getDocumentationPresente() {
        return documentationPresente;
    }

    public Integer getNbTodo() {
        return nbTodo;
    }

    public LocalDateTime getDateDepot() {
        return dateDepot;
    }
}
