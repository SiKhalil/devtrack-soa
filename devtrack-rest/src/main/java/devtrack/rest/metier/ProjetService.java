package devtrack.rest.metier;

import devtrack.rest.erreur.ConflitException;
import devtrack.rest.erreur.RessourceIntrouvableException;
import devtrack.rest.modele.Projet;
import devtrack.rest.persistance.JpaUtil;
import jakarta.persistence.EntityManager;
import java.util.List;

/** Couche MÉTIER des projets : validation, règles de cohérence et accès JPA. */
public class ProjetService {

    public List<Projet> lister(String responsable) {
        return JpaUtil.lire(em -> {
            if (responsable == null || responsable.isBlank()) {
                return em.createQuery("select p from Projet p order by p.id", Projet.class).getResultList();
            }
            return em.createQuery("select p from Projet p where p.responsable = :r order by p.id", Projet.class)
                    .setParameter("r", responsable).getResultList();
        });
    }

    public Projet trouver(long id) {
        return JpaUtil.lire(em -> chercher(em, id));
    }

    public Projet creer(Projet donnees) {
        valider(donnees);
        return JpaUtil.ecrire(em -> {
            verifierNomLibre(em, donnees.getNom(), null);
            Projet nouveau = new Projet(); // jamais l'objet du client : l'identifiant et les dates sont à nous
            nouveau.copierDepuis(donnees);
            em.persist(nouveau);
            return nouveau;
        });
    }

    public Projet mettreAJour(long id, Projet donnees) {
        valider(donnees);
        return JpaUtil.ecrire(em -> {
            Projet existant = chercher(em, id);
            verifierNomLibre(em, donnees.getNom(), id);
            existant.copierDepuis(donnees);
            return existant;
        });
    }

    public void supprimer(long id) {
        JpaUtil.ecrire(em -> {
            Projet existant = chercher(em, id);
            long livrables = compter(em, "select count(l) from Livrable l where l.projetId = :id", id);
            long incidents = compter(em, "select count(i) from Incident i where i.projetId = :id", id);
            if (livrables > 0 || incidents > 0) {
                throw new ConflitException("Impossible de supprimer le projet " + id + " : il contient "
                        + livrables + " livrable(s) et " + incidents + " incident(s).");
            }
            em.remove(existant);
            return null;
        });
    }

    // ---------- Utilitaires (réutilisés par les autres services) ----------

    static Projet chercher(EntityManager em, long id) {
        Projet p = em.find(Projet.class, id);
        if (p == null) {
            throw new RessourceIntrouvableException("Projet", id);
        }
        return p;
    }

    static long compter(EntityManager em, String requete, long id) {
        return em.createQuery(requete, Long.class).setParameter("id", id).getSingleResult();
    }

    private static void verifierNomLibre(EntityManager em, String nom, Long idIgnore) {
        long autres = em.createQuery("select count(p) from Projet p where p.nom = :nom and (:ignore is null or p.id <> :ignore)",
                Long.class).setParameter("nom", nom).setParameter("ignore", idIgnore).getSingleResult();
        if (autres > 0) {
            throw new ConflitException("Un projet nommé '" + nom + "' existe déjà.");
        }
    }

    private static void valider(Projet p) {
        new Erreurs()
                .exiger(p != null, "Le corps de la requête est obligatoire.")
                .leverSiErreurs();
        new Erreurs()
                .exiger(Erreurs.texte(p.getNom(), 100), "Le nom est obligatoire (100 caractères maximum).")
                .exiger(Erreurs.texte(p.getResponsable(), 100), "Le responsable est obligatoire (100 caractères maximum).")
                .exiger(Erreurs.texteFacultatif(p.getDescription(), 500), "La description ne doit pas dépasser 500 caractères.")
                .leverSiErreurs();
    }
}
