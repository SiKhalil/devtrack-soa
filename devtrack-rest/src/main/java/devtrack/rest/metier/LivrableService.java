package devtrack.rest.metier;

import devtrack.rest.erreur.ConflitException;
import devtrack.rest.erreur.RessourceIntrouvableException;
import devtrack.rest.modele.Livrable;
import devtrack.rest.persistance.JpaUtil;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;

/** Couche MÉTIER des livrables. */
public class LivrableService {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public List<Livrable> listerParProjet(long projetId) {
        return JpaUtil.lire(em -> {
            ProjetService.chercher(em, projetId); // 404 si le projet n'existe pas
            return em.createQuery("select l from Livrable l where l.projetId = :id order by l.id", Livrable.class)
                    .setParameter("id", projetId).getResultList();
        });
    }

    public Livrable trouver(long id) {
        return JpaUtil.lire(em -> chercher(em, id));
    }

    public Livrable creer(long projetId, Livrable donnees) {
        valider(donnees);
        return JpaUtil.ecrire(em -> {
            ProjetService.chercher(em, projetId);
            verifierUnicite(em, projetId, donnees, null);
            Livrable nouveau = new Livrable();
            nouveau.copierDepuis(donnees);
            nouveau.rattacherAuProjet(projetId);
            em.persist(nouveau);
            return nouveau;
        });
    }

    public Livrable mettreAJour(long id, Livrable donnees) {
        valider(donnees);
        return JpaUtil.ecrire(em -> {
            Livrable existant = chercher(em, id);
            verifierUnicite(em, existant.getProjetId(), donnees, id);
            existant.copierDepuis(donnees);
            return existant;
        });
    }

    /**
     * Supprime le livrable ET ses dépendances, dans la même transaction : ses audits disparaissent,
     * et les incidents qui le mentionnaient sont conservés mais détachés du livrable.
     */
    public void supprimer(long id) {
        JpaUtil.ecrire(em -> {
            Livrable existant = chercher(em, id);
            em.createQuery("delete from Audit a where a.livrableId = :id").setParameter("id", id).executeUpdate();
            em.createQuery("update Incident i set i.livrableId = null where i.livrableId = :id")
                    .setParameter("id", id).executeUpdate();
            em.remove(existant);
            return null;
        });
    }

    static Livrable chercher(EntityManager em, long id) {
        Livrable l = em.find(Livrable.class, id);
        if (l == null) {
            throw new RessourceIntrouvableException("Livrable", id);
        }
        return l;
    }

    private static void verifierUnicite(EntityManager em, long projetId, Livrable l, Long idIgnore) {
        long autres = em.createQuery("select count(x) from Livrable x where x.projetId = :p and x.nom = :n "
                        + "and x.version = :v and (:ignore is null or x.id <> :ignore)", Long.class)
                .setParameter("p", projetId).setParameter("n", l.getNom()).setParameter("v", l.getVersion())
                .setParameter("ignore", idIgnore).getSingleResult();
        if (autres > 0) {
            throw new ConflitException("Le livrable '" + l.getNom() + "' en version " + l.getVersion()
                    + " existe déjà dans ce projet.");
        }
    }

    private static void valider(Livrable l) {
        new Erreurs().exiger(l != null, "Le corps de la requête est obligatoire.").leverSiErreurs();
        new Erreurs()
                .exiger(Erreurs.texte(l.getNom(), 100), "Le nom est obligatoire (100 caractères maximum).")
                .exiger(l.getType() != null, "Le type est obligatoire (RELEASE, RAPPORT_TESTS ou DOCUMENTATION).")
                .exiger(Erreurs.texte(l.getVersion(), 20), "La version est obligatoire (20 caractères maximum).")
                .exiger(l.getCouvertureTests() != null && l.getCouvertureTests().signum() >= 0
                        && l.getCouvertureTests().compareTo(CENT) <= 0,
                        "La couverture de tests est obligatoire et doit être comprise entre 0 et 100.")
                .exiger(l.getBugsCritiques() != null && l.getBugsCritiques() >= 0,
                        "Le nombre de bugs critiques doit être un entier positif ou nul.")
                .exiger(l.getNbTodo() != null && l.getNbTodo() >= 0,
                        "Le nombre de TODO doit être un entier positif ou nul.")
                .exiger(l.getDocumentationPresente() != null, "documentationPresente doit valoir true ou false.")
                .leverSiErreurs();
    }
}
