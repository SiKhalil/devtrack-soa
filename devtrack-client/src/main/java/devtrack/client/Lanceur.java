package devtrack.client;

import devtrack.client.ihm.AppliDevTrack;
import javafx.application.Application;

/**
 * Point d'entrée. Il est séparé de la classe Application car JavaFX refuse de démarrer quand la classe
 * principale hérite de Application et que les modules JavaFX sont sur le classpath (et non le module path).
 */
public final class Lanceur {

    private Lanceur() {
    }

    public static void main(String[] args) {
        Application.launch(AppliDevTrack.class, args);
    }
}
