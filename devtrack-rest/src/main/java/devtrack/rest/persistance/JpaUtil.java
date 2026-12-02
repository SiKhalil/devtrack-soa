package devtrack.rest.persistance;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Point d'accès unique à JPA. Il crée l'EntityManagerFactory (coûteuse, donc une seule fois) et fournit
 * deux méthodes qui gèrent le cycle de vie d'un EntityManager et des transactions :
 * {@link #lire} pour une lecture, {@link #ecrire} pour une écriture (transaction avec annulation en cas d'erreur).
 *
 * Configuration (propriété système -D ou variable d'environnement, sinon valeur XAMPP par défaut) :
 * DEVTRACK_DB_URL, DEVTRACK_DB_USER, DEVTRACK_DB_PASSWORD, DEVTRACK_DB_HBM2DDL.
 */
public final class JpaUtil {

    private static final String URL_PAR_DEFAUT =
            "jdbc:mysql://localhost:3306/devtrack?useUnicode=true&characterEncoding=UTF-8";

    private static EntityManagerFactory fabrique;

    private JpaUtil() {
    }

    private static synchronized EntityManagerFactory fabrique() {
        if (fabrique == null) {
            Map<String, Object> proprietes = new HashMap<>();
            proprietes.put("jakarta.persistence.jdbc.url", parametre("DEVTRACK_DB_URL", URL_PAR_DEFAUT));
            proprietes.put("jakarta.persistence.jdbc.user", parametre("DEVTRACK_DB_USER", "root"));
            proprietes.put("jakarta.persistence.jdbc.password", parametre("DEVTRACK_DB_PASSWORD", ""));
            // « none » : la base est créée par le script SQL du dépôt, Hibernate ne touche jamais au schéma.
            proprietes.put("hibernate.hbm2ddl.auto", parametre("DEVTRACK_DB_HBM2DDL", "none"));
            fabrique = Persistence.createEntityManagerFactory("devtrack", proprietes);
        }
        return fabrique;
    }

    /** Lit une valeur : propriété système (devtrack.db.url) puis variable d'environnement (DEVTRACK_DB_URL). */
    private static String parametre(String nomEnvironnement, String valeurParDefaut) {
        String propriete = System.getProperty(nomEnvironnement.toLowerCase().replace('_', '.'));
        if (propriete != null) {
            return propriete;
        }
        String environnement = System.getenv(nomEnvironnement);
        return environnement != null ? environnement : valeurParDefaut;
    }

    /** Exécute une lecture, sans transaction. */
    public static <T> T lire(Function<EntityManager, T> travail) {
        try (EntityManager em = fabrique().createEntityManager()) {
            return travail.apply(em);
        }
    }

    /** Exécute une écriture dans une transaction : validée si tout réussit, annulée à la moindre exception. */
    public static <T> T ecrire(Function<EntityManager, T> travail) {
        try (EntityManager em = fabrique().createEntityManager()) {
            EntityTransaction transaction = em.getTransaction();
            transaction.begin();
            try {
                T resultat = travail.apply(em);
                transaction.commit();
                return resultat;
            } catch (RuntimeException e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    /** Libère les connexions (appelée à l'arrêt de l'application). */
    public static synchronized void fermer() {
        if (fabrique != null) {
            fabrique.close();
            fabrique = null;
        }
    }
}
