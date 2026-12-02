package devtrack.rest.metier;

import devtrack.rest.erreur.RequeteInvalideException;
import devtrack.rest.erreur.RessourceIntrouvableException;
import devtrack.rest.modele.Incident;
import devtrack.rest.modele.Livrable;
import devtrack.rest.modele.Severite;
import devtrack.rest.modele.StatutIncident;
import devtrack.rest.persistance.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.List;

/** Couche MÉTIER des incidents. */
public class IncidentService {

    /** Filtres facultatifs : chaque filtre absent est simplement ignoré. */
    public List<Incident> lister(String statut, String severite, Long projetId) {
        StatutIncident statutFiltre = lireEnum(StatutIncident.class, statut, "statut");
        Severite severiteFiltre = lireEnum(Severite.class, severite, "severite");
        return JpaUtil.lire(em -> {
            List<String> conditions = new ArrayList<>();
            if (statutFiltre != null) {
                conditions.add("i.statut = :statut");
            }
            if (severiteFiltre != null) {
                conditions.add("i.severite = :severite");
            }
            if (projetId != null) {
                conditions.add("i.projetId = :projetId");
            }
            String requete = "select i from Incident i"
                    + (conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions)) + " order by i.id";
            TypedQuery<Incident> q = em.createQuery(requete, Incident.class);
            if (statutFiltre != null) {
                q.setParameter("statut", statutFiltre);
            }
            if (severiteFiltre != null) {
                q.setParameter("severite", severiteFiltre);
            }
            if (projetId != null) {
                q.setParameter("projetId", projetId);
            }
            return q.getResultList();
        });
    }

    public Incident trouver(long id) {
        return JpaUtil.lire(em -> chercher(em, id));
    }

    public Incident creer(Incident donnees) {
        valider(donnees, true);
        return JpaUtil.ecrire(em -> {
            Long projetId = donnees.getProjetId();
            verifierProjetExiste(em, projetId);
            verifierLivrable(em, donnees.getLivrableId(), projetId);
            Incident nouveau = new Incident();
            nouveau.copierDepuis(donnees);
            nouveau.rattacherAuProjet(projetId);
            em.persist(nouveau);
            return nouveau;
        });
    }

    public Incident mettreAJour(long id, Incident donnees) {
        valider(donnees, false);
        return JpaUtil.ecrire(em -> {
            Incident existant = chercher(em, id);
            verifierLivrable(em, donnees.getLivrableId(), existant.getProjetId());
            existant.copierDepuis(donnees);
            return existant;
        });
    }

    /** PATCH : change le statut et/ou l'assigné sans toucher au reste. */
    public Incident modifierPartiellement(long id, ModificationIncident modification) {
        if (modification == null || (modification.getStatut() == null && modification.getAssigne() == null)) {
            throw new RequeteInvalideException("Indiquez au moins un champ à modifier : statut ou assigne.");
        }
        return JpaUtil.ecrire(em -> {
            Incident existant = chercher(em, id);
            if (modification.getStatut() != null) {
                existant.changerStatut(modification.getStatut());
            }
            if (modification.getAssigne() != null) {
                if (modification.getAssigne().length() > 100) {
                    throw new RequeteInvalideException("L'assigné ne doit pas dépasser 100 caractères.");
                }
                existant.assignerA(modification.getAssigne());
            }
            return existant;
        });
    }

    public void supprimer(long id) {
        JpaUtil.ecrire(em -> {
            em.remove(chercher(em, id));
            return null;
        });
    }

    // ---------- Utilitaires ----------

    private static Incident chercher(EntityManager em, long id) {
        Incident i = em.find(Incident.class, id);
        if (i == null) {
            throw new RessourceIntrouvableException("Incident", id);
        }
        return i;
    }

    /** Une référence dans le CORPS vers un projet inexistant est une erreur de données : 400 (et non 404). */
    private static void verifierProjetExiste(EntityManager em, Long projetId) {
        if (em.find(devtrack.rest.modele.Projet.class, projetId) == null) {
            throw new RequeteInvalideException("Le projet " + projetId + " n'existe pas.");
        }
    }

    private static void verifierLivrable(EntityManager em, Long livrableId, Long projetId) {
        if (livrableId == null) {
            return;
        }
        Livrable livrable = em.find(Livrable.class, livrableId);
        if (livrable == null) {
            throw new RequeteInvalideException("Le livrable " + livrableId + " n'existe pas.");
        }
        if (!livrable.getProjetId().equals(projetId)) {
            throw new RequeteInvalideException("Le livrable " + livrableId + " n'appartient pas au projet " + projetId + ".");
        }
    }

    private static <E extends Enum<E>> E lireEnum(Class<E> type, String valeur, String nomParametre) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, valeur.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RequeteInvalideException("Valeur '" + valeur + "' invalide pour le paramètre " + nomParametre + ".");
        }
    }

    /** @param creation vrai pour un POST : le projetId est alors obligatoire (il est immuable ensuite). */
    private static void valider(Incident i, boolean creation) {
        new Erreurs().exiger(i != null, "Le corps de la requête est obligatoire.").leverSiErreurs();
        new Erreurs()
                .exiger(!creation || i.getProjetId() != null, "projetId est obligatoire.")
                .exiger(Erreurs.texte(i.getTitre(), 150), "Le titre est obligatoire (150 caractères maximum).")
                .exiger(Erreurs.texteFacultatif(i.getDescription(), 1000), "La description ne doit pas dépasser 1000 caractères.")
                .exiger(i.getSeverite() != null, "La sévérité est obligatoire (MINEURE, MAJEURE ou CRITIQUE).")
                .exiger(i.getStatut() != null, "Le statut doit être OUVERT, EN_COURS ou RESOLU.")
                .exiger(Erreurs.texteFacultatif(i.getAssigne(), 100), "L'assigné ne doit pas dépasser 100 caractères.")
                .leverSiErreurs();
    }
}
