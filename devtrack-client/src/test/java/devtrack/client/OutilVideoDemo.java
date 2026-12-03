package devtrack.client;

import devtrack.client.ihm.AppliDevTrack;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * OUTIL DE DÉMONSTRATION (hors application) : lance la vraie fenêtre contre les vrais serveurs, filme la fenêtre avec
 * FFmpeg et joue le scénario « du rouge au vert » de la présentation, avec des sous-titres.
 * Prérequis : MySQL, l'API REST (Tomcat) et le service SOAP démarrés ; base dans l'état de schema.sql ; ffmpeg dans le PATH.
 * La vidéo est écrite dans le dossier donné par -Dcapture.dossier (fichier demo-devtrack.mp4).
 */
public final class OutilVideoDemo {

    private OutilVideoDemo() {
    }

    public static void main(String[] args) {
        Application.launch(Demo.class, args);
    }

    public static class Demo extends AppliDevTrack {

        private Stage fenetre;
        private TabPane onglets;
        private Label sousTitre;
        private VBox carte;
        private Process ffmpeg;
        private double t;

        @Override
        public void start(Stage stage) {
            super.start(stage);
            fenetre = stage;
            stage.setX(24);
            stage.setY(24);
            stage.setAlwaysOnTop(true);

            // Surcouche : sous-titre en bas et carte plein écran pour l'introduction et la conclusion
            Scene scene = stage.getScene();
            Parent ancienne = scene.getRoot();
            scene.setRoot(new StackPane());
            sousTitre = new Label();
            sousTitre.setWrapText(true);
            sousTitre.setMaxWidth(1000);
            sousTitre.setStyle("-fx-background-color: rgba(11,31,58,0.93); -fx-text-fill: white; -fx-font-size: 18px;"
                    + "-fx-padding: 10 20 10 20; -fx-background-radius: 10;");
            sousTitre.setVisible(false);
            StackPane.setAlignment(sousTitre, Pos.BOTTOM_CENTER);
            StackPane.setMargin(sousTitre, new Insets(0, 0, 44, 0));
            carte = new VBox(14);
            carte.setAlignment(Pos.CENTER);
            carte.setStyle("-fx-background-color: #0B1F3A;");
            carte.setVisible(false);
            StackPane racine = new StackPane(ancienne, sousTitre, carte);
            scene.setRoot(racine);
            onglets = (TabPane) ancienne.lookup(".tab-pane");

            // On laisse les projets se charger, puis on démarre l'enregistrement et le scénario
            PauseTransition attente = new PauseTransition(Duration.seconds(2.5));
            attente.setOnFinished(e -> {
                demarrerEnregistrement();
                scenario();
            });
            attente.play();
        }

        // ------------------------------------------------------------------ scénario

        private void scenario() {
            puis(0.8, () -> afficherCarte("DevTrack SOA", "Démonstration · audit qualité des livrables",
                    "Client JavaFX  →  service SOAP d'audit (règles XML, XSD, XPath)",
                    "                         →  API REST (Jersey, Tomcat 10, JPA)  →  MySQL"));
            puis(7.5, this::masquerCarte);

            // 1. Projets (REST)
            puis(1.0, () -> dire("Projets : la liste vient de l'API REST  ·  GET /api/projets  →  JSON"));
            puis(4.0, () -> {
                cliquer(0, "Nouveau");
                dire("Créer un projet  ·  POST /api/projets  →  201 Created");
            });
            puis(1.2, () -> taper(champ(0, 0), "Projet Démo"));
            puis(1.4, () -> taper(champ(0, 1), "Ameni"));
            puis(1.2, () -> cliquer(0, "Enregistrer"));
            puis(3.2, () -> {
                cliquer(0, "Nouveau");
                dire("Validation : un formulaire vide  →  l'API répond 400 avec la liste des erreurs");
            });
            puis(1.5, () -> cliquer(0, "Enregistrer"));
            puis(4.5, this::fermerDialogues);

            // 2. Livrable et premier audit (SOAP)
            puis(0.6, () -> {
                onglets.getSelectionModel().select(1);
                dire("Livrables du projet « Portail Scolarité »");
            });
            puis(2.0, () -> {
                choisirLigne(1, 1);
                dire("Release Portail 1.1  ·  couverture 65 %  ·  1 bug critique  ·  12 TODO");
            });
            puis(4.0, () -> {
                cliquer(1, "Auditer ce livrable  →");
                dire("Audit : le client appelle le service SOAP via le proxy généré par wsimport");
            });
            puis(3.5, () -> dire("ROUGE · NON CONFORME · score 50/100  —  R01 et R02 sont bloquantes"));
            puis(5.0, () -> dire("Les règles viennent du référentiel XML (XPath)  ·  l'audit est enregistré via REST"));

            // 3. Incident résolu (PATCH) et bug corrigé (PUT)
            puis(4.5, () -> {
                onglets.getSelectionModel().select(2);
                dire("Incidents : l'incident critique de cette release");
            });
            puis(2.2, () -> choisirLigne(2, 0));
            puis(2.0, () -> {
                cliquer(2, "✔ Marquer résolu");
                dire("Incident résolu  ·  PATCH /api/incidents/1  {\"statut\":\"RESOLU\"}");
            });
            puis(4.0, () -> {
                onglets.getSelectionModel().select(1);
                dire("Le bug est corrigé : 0 bug critique  ·  PUT /api/livrables/2");
            });
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.2, () -> remplacer(champ(1, 3), "0"));
            puis(1.2, () -> cliquer(1, "Enregistrer"));
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.0, () -> cliquer(1, "Auditer ce livrable  →"));
            puis(3.2, () -> dire("Toujours ROUGE · score 70 ≥ seuil, mais R01 (couverture 65 %) est éliminatoire"));

            // 4. Orange
            puis(5.5, () -> {
                onglets.getSelectionModel().select(1);
                dire("On ajoute des tests : couverture 78 %  ·  mais il reste 25 TODO");
            });
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.0, () -> remplacer(champ(1, 2), "78"));
            puis(1.0, () -> remplacer(champ(1, 4), "25"));
            puis(1.2, () -> cliquer(1, "Enregistrer"));
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.0, () -> cliquer(1, "Auditer ce livrable  →"));
            puis(3.2, () -> dire("ORANGE · CONFORME + ALERTE · score 75  —  R04 (TODO) n'est pas bloquante"));

            // 5. Vert
            puis(5.5, () -> {
                onglets.getSelectionModel().select(1);
                dire("On nettoie les TODO : 12");
            });
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.0, () -> remplacer(champ(1, 4), "12"));
            puis(1.2, () -> cliquer(1, "Enregistrer"));
            puis(2.0, () -> choisirLigne(1, 1));
            puis(1.0, () -> cliquer(1, "Auditer ce livrable  →"));
            puis(3.2, () -> dire("VERT · CONFORME · 100/100  —  l'historique (REST) garde les 4 audits"));

            // 6. Cohérence des données : 409
            puis(6.0, () -> {
                onglets.getSelectionModel().select(0);
                dire("Cohérence : supprimer un projet qui contient des livrables…");
            });
            puis(2.0, () -> choisirLigne(0, 0));
            puis(1.5, () -> cliquer(0, "Supprimer"));
            puis(2.0, this::confirmer);
            puis(1.2, () -> dire("…  refusé par l'API : 409 Conflict"));
            puis(4.5, this::fermerDialogues);

            // Conclusion
            puis(0.8, () -> {
                masquerSousTitre();
                afficherCarte("Merci", "XML · XSD · XPath   ·   SOAP (JAX-WS, JAXB, WSDL)",
                        "REST (JAX-RS Jersey, JPA, MySQL)   ·   JavaFX",
                        "Les deux services ne se connaissent pas : c'est le client qui les orchestre");
            });
            puis(6.5, this::terminer);
        }

        // ------------------------------------------------------------------ aides de mise en scène

        /** Programme une action « attente » secondes après la précédente. */
        private void puis(double attente, Runnable action) {
            t += attente;
            PauseTransition pause = new PauseTransition(Duration.seconds(t));
            // runLater : hors du traitement d'animation (indispensable pour les boîtes de dialogue modales)
            pause.setOnFinished(e -> Platform.runLater(() -> {
                try {
                    action.run();
                } catch (RuntimeException ex) {
                    System.out.println("ÉCHEC d'une étape à " + Math.round(t) + " s : " + ex);
                }
            }));
            pause.play();
        }

        private Node contenu(int onglet) {
            return onglets.getTabs().get(onglet).getContent();
        }

        private TextField champ(int onglet, int rang) {
            List<Node> champs = List.copyOf(contenu(onglet).lookupAll(".text-field"));
            return (TextField) champs.get(rang);
        }

        private void cliquer(int onglet, String texte) {
            contenu(onglet).lookupAll(".button").stream().map(n -> (Button) n)
                    .filter(b -> texte.equals(b.getText())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("bouton introuvable : " + texte)).fire();
        }

        private void choisirLigne(int onglet, int ligne) {
            ((TableView<?>) contenu(onglet).lookup(".table-view")).getSelectionModel().select(ligne);
        }

        /** Saisie caractère par caractère, pour que la vidéo montre la frappe. */
        private void taper(TextField champ, String texte) {
            champ.clear();
            champ.requestFocus();
            Timeline frappe = new Timeline();
            for (int i = 1; i <= texte.length(); i++) {
                String debut = texte.substring(0, i);
                frappe.getKeyFrames().add(new KeyFrame(Duration.millis(70 * i), e -> {
                    champ.setText(debut);
                    champ.positionCaret(debut.length());
                }));
            }
            frappe.play();
        }

        private void remplacer(TextField champ, String texte) {
            champ.selectAll();
            taper(champ, texte);
        }

        private void dire(String texte) {
            sousTitre.setText(texte);
            sousTitre.setVisible(true);
        }

        private void masquerSousTitre() {
            sousTitre.setVisible(false);
        }

        private void afficherCarte(String titre, String... lignes) {
            carte.getChildren().clear();
            Label grand = new Label(titre);
            grand.setStyle("-fx-text-fill: white; -fx-font-size: 46px; -fx-font-weight: bold;");
            carte.getChildren().add(grand);
            for (int i = 0; i < lignes.length; i++) {
                Label l = new Label(lignes[i]);
                l.setStyle(i == 0 ? "-fx-text-fill: #F2A541; -fx-font-size: 22px;"
                        : "-fx-text-fill: #B8C7DC; -fx-font-size: 17px;");
                carte.getChildren().add(l);
            }
            carte.setOpacity(0);
            carte.setVisible(true);
            FadeTransition fondu = new FadeTransition(Duration.millis(500), carte);
            fondu.setToValue(1);
            fondu.play();
        }

        private void masquerCarte() {
            FadeTransition fondu = new FadeTransition(Duration.millis(500), carte);
            fondu.setToValue(0);
            fondu.setOnFinished(e -> carte.setVisible(false));
            fondu.play();
        }

        /** Clique OK dans la boîte de confirmation ouverte. */
        private void confirmer() {
            for (Window w : Window.getWindows()) {
                if (w != fenetre && w.isShowing() && w.getScene().getRoot() instanceof DialogPane dp) {
                    ((Button) dp.lookupButton(ButtonType.OK)).fire();
                    return;
                }
            }
            System.out.println("Aucune confirmation à valider.");
        }

        private void fermerDialogues() {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w != fenetre && w.isShowing()) {
                    w.hide();
                }
            }
        }

        // ------------------------------------------------------------------ enregistrement FFmpeg

        private void demarrerEnregistrement() {
            double echelle = Screen.getPrimary().getOutputScaleX(); // 1,25 avec une mise à l'échelle Windows de 125 %
            int x = (int) Math.round(fenetre.getX() * echelle);
            int y = (int) Math.round(fenetre.getY() * echelle);
            int w = ((int) Math.round(fenetre.getWidth() * echelle)) / 2 * 2; // dimensions paires pour H.264
            int h = ((int) Math.round(fenetre.getHeight() * echelle)) / 2 * 2;
            File dossier = new File(System.getProperty("capture.dossier", "."));
            File sortie = new File(dossier, "demo-devtrack.mp4");
            try {
                ffmpeg = new ProcessBuilder("ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
                        "-f", "gdigrab", "-framerate", "25", "-draw_mouse", "0",
                        "-offset_x", String.valueOf(x), "-offset_y", String.valueOf(y),
                        "-video_size", w + "x" + h, "-i", "desktop",
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "22", "-pix_fmt", "yuv420p",
                        "-movflags", "+faststart", sortie.getAbsolutePath())
                        .redirectErrorStream(true)
                        .redirectOutput(new File(dossier, "demo-devtrack-ffmpeg.log"))
                        .start();
                System.out.println("Enregistrement : " + sortie + " (" + w + "x" + h + " à " + x + "," + y + ")");
            } catch (IOException e) {
                System.out.println("FFmpeg introuvable : " + e.getMessage());
            }
        }

        private void terminer() {
            if (ffmpeg != null) {
                try (OutputStream entree = ffmpeg.getOutputStream()) {
                    entree.write("q".getBytes(StandardCharsets.US_ASCII)); // arrêt propre : le MP4 est finalisé
                    entree.flush();
                } catch (IOException e) {
                    System.out.println("Arrêt FFmpeg : " + e.getMessage());
                }
                try {
                    boolean fini = ffmpeg.waitFor(20, TimeUnit.SECONDS);
                    System.out.println("Enregistrement terminé : " + fini + ", code " + (fini ? ffmpeg.exitValue() : "?"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            Platform.exit();
        }
    }
}
