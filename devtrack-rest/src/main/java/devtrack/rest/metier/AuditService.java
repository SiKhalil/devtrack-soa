package devtrack.rest.metier;

import devtrack.rest.modele.Audit;
import devtrack.rest.persistance.JpaUtil;
import java.util.List;

/** Couche MÉTIER de l'historique des audits (le calcul de l'audit est fait par le service SOAP, pas ici). */
public class AuditService {

    public List<Audit> listerParLivrable(long livrableId) {
        return JpaUtil.lire(em -> {
            LivrableService.chercher(em, livrableId); // 404 si le livrable n'existe pas
            return em.createQuery("select a from Audit a where a.livrableId = :id order by a.id desc", Audit.class)
                    .setParameter("id", livrableId).getResultList();
        });
    }

    public Audit trouver(long id) {
        return JpaUtil.lire(em -> {
            Audit a = em.find(Audit.class, id);
            if (a == null) {
                throw new devtrack.rest.erreur.RessourceIntrouvableException("Audit", id);
            }
            return a;
        });
    }

    public Audit enregistrer(long livrableId, Audit donnees) {
        new Erreurs().exiger(donnees != null, "Le corps de la requête est obligatoire.").leverSiErreurs();
        new Erreurs()
                .exiger(donnees.getScore() != null && donnees.getScore() >= 0 && donnees.getScore() <= 100,
                        "Le score est obligatoire et doit être compris entre 0 et 100.")
                .exiger(donnees.getVerdict() != null, "Le verdict est obligatoire (CONFORME ou NON_CONFORME).")
                .exiger(Erreurs.texteFacultatif(donnees.getViolations(), 4000),
                        "Les violations ne doivent pas dépasser 4000 caractères.")
                .leverSiErreurs();
        return JpaUtil.ecrire(em -> {
            LivrableService.chercher(em, livrableId);
            Audit nouveau = new Audit();
            nouveau.copierDepuis(donnees);
            nouveau.rattacherAuLivrable(livrableId);
            em.persist(nouveau);
            return nouveau;
        });
    }
}
