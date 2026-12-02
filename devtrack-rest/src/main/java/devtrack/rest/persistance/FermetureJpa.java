package devtrack.rest.persistance;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Ferme proprement JPA quand Tomcat arrête ou redéploie l'application. */
@WebListener
public class FermetureJpa implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent evenement) {
        JpaUtil.fermer();
    }
}
