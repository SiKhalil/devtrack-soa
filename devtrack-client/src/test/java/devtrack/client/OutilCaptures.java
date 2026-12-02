package devtrack.client;

import devtrack.client.ihm.AppliDevTrack;
import java.awt.image.BufferedImage;
import java.io.File;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * OUTIL DE VÉRIFICATION (hors application) : lance la vraie fenêtre contre les vrais serveurs, parcourt les
 * onglets comme un utilisateur et enregistre des captures PNG. Nécessite que Tomcat (REST) et le service SOAP tournent.
 */
public final class OutilCaptures {

    private OutilCaptures() {
    }

    public static void main(String[] args) {
        Application.launch(Captureur.class, args);
    }

    public static class Captureur extends AppliDevTrack {

        private final File dossier = new File(System.getProperty("capture.dossier", "docs/captures"));
        private Stage principale;
        private TabPane onglets;

        @Override
        public void start(Stage fenetre) {
            super.start(fenetre);
            principale = fenetre;
            dossier.mkdirs();
            onglets = (TabPane) fenetre.getScene().getRoot().lookup(".tab-pane");

            // Chronologie absolue (en secondes) : chaque étape laisse le temps aux appels réseau de répondre.
            a(2.5, () -> choisirLigne(0, 0));
            a(3.2, () -> capturer("01-projets"));
            a(3.6, () -> onglets.getSelectionModel().select(1));
            a(5.2, () -> choisirLigne(1, 1));
            a(6.0, () -> capturer("02-livrables"));
            a(6.4, () -> declencher(1, ".bouton-audit"));           // « Auditer ce livrable » : bascule vers l'onglet Audit
            a(10.0, () -> capturer("03-audit"));
            a(10.4, () -> onglets.getSelectionModel().select(2));
            a(12.0, () -> choisirLigne(2, 0));
            a(12.8, () -> capturer("04-incidents"));
            a(13.2, () -> onglets.getSelectionModel().select(0));
            a(14.2, () -> declencherTexte(0, "Nouveau"));            // vide le formulaire
            a(14.8, () -> declencher(0, ".bouton-principal"));      // « Enregistrer » avec un formulaire vide : erreur 400
            a(16.4, this::capturerDialogue);
            a(16.9, Platform::exit);
        }

        private void a(double secondes, Runnable action) {
            PauseTransition pause = new PauseTransition(Duration.seconds(secondes));
            pause.setOnFinished(e -> {
                try {
                    action.run();
                } catch (RuntimeException ex) {
                    System.out.println("ÉCHEC à " + secondes + " s : " + ex);
                }
            });
            pause.play();
        }

        private Node contenu(int onglet) {
            return onglets.getTabs().get(onglet).getContent();
        }

        private void choisirLigne(int onglet, int ligne) {
            TableView<?> table = (TableView<?>) contenu(onglet).lookup(".table-view");
            table.getSelectionModel().select(ligne);
        }

        private void declencher(int onglet, String selecteur) {
            ((Button) contenu(onglet).lookup(selecteur)).fire();
        }

        private void declencherTexte(int onglet, String texte) {
            contenu(onglet).lookupAll(".button").stream().map(n -> (Button) n)
                    .filter(b -> texte.equals(b.getText())).findFirst().orElseThrow().fire();
        }

        private void capturer(String nom) {
            ecrire(principale.getScene(), nom);
        }

        private void capturerDialogue() {
            for (Window fenetre : Window.getWindows()) {
                if (fenetre != principale && fenetre.isShowing()) {
                    ecrire(fenetre.getScene(), "05-erreur-validation");
                    return;
                }
            }
            System.out.println("Aucune fenêtre de dialogue trouvée.");
        }

        private void ecrire(Scene scene, String nom) {
            WritableImage image = scene.snapshot(null);
            PixelReader lecteur = image.getPixelReader();
            int largeur = (int) image.getWidth();
            int hauteur = (int) image.getHeight();
            BufferedImage tampon = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < hauteur; y++) {
                for (int x = 0; x < largeur; x++) {
                    tampon.setRGB(x, y, lecteur.getArgb(x, y));
                }
            }
            try {
                javax.imageio.ImageIO.write(tampon, "png", new File(dossier, nom + ".png"));
                System.out.println("Capture : " + nom + ".png (" + largeur + "x" + hauteur + ")");
            } catch (java.io.IOException e) {
                System.out.println("Écriture impossible : " + e);
            }
        }
    }
}
