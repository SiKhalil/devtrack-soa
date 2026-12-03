package devtrack.client.ihm;

import devtrack.client.rest.ClientRest;
import devtrack.client.service.ServiceAuditClient;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Fenêtre principale. Adresses des services (modifiables sans recompiler) :
 *   -Ddevtrack.rest.url=http://localhost:8080/devtrack/api
 *   -Ddevtrack.soap.url=http://localhost:8081/audit?wsdl
 */
public class AppliDevTrack extends Application {

    @Override
    public void start(Stage fenetre) {
        String urlRest = System.getProperty("devtrack.rest.url", "http://localhost:8080/devtrack/api");
        String urlSoap = System.getProperty("devtrack.soap.url", "http://localhost:8081/audit?wsdl");

        Label barreEtat = new Label("Prêt.");
        barreEtat.getStyleClass().add("barre-etat");
        barreEtat.setMaxWidth(Double.MAX_VALUE);
        Contexte ctx = new Contexte(new ClientRest(urlRest), new ServiceAuditClient(urlSoap), barreEtat);
        ctx.setFenetre(fenetre);

        OngletProjets projets = new OngletProjets(ctx);
        OngletLivrables livrables = new OngletLivrables(ctx);
        OngletIncidents incidents = new OngletIncidents(ctx);
        OngletAudit audit = new OngletAudit(ctx);
        TabPane onglets = new TabPane(projets, livrables, incidents, audit);

        // Envoi d'un livrable de l'onglet Livrables vers l'onglet Audit
        ctx.setVersAudit(livrable -> {
            onglets.getSelectionModel().select(audit);
            audit.ouvrir(livrable);
        });
        // Chaque onglet recharge ses données quand on l'ouvre
        onglets.getSelectionModel().selectedItemProperty().addListener((obs, ancien, onglet) -> {
            if (onglet instanceof Rafraichissable r && onglet != audit) {
                r.rafraichir();
            }
        });

        Label titre = new Label("DevTrack SOA");
        titre.getStyleClass().add("titre");
        Label sousTitre = new Label("Audit de qualité logicielle, incidents et conformité des livrables   ·   REST : "
                + urlRest + "   ·   SOAP : " + urlSoap);
        sousTitre.getStyleClass().add("sous-titre");
        VBox entete = new VBox(2, titre, sousTitre);
        entete.getStyleClass().add("entete");
        entete.setPadding(new Insets(12, 18, 12, 18));

        BorderPane racine = new BorderPane();
        racine.setTop(entete);
        racine.setCenter(onglets);
        racine.setBottom(barreEtat);

        Scene scene = new Scene(racine, 1180, 740);
        scene.getStylesheets().add(getClass().getResource("/devtrack.css").toExternalForm());
        fenetre.setTitle("DevTrack SOA");
        fenetre.setScene(scene);
        fenetre.setMinWidth(1000);
        fenetre.setMinHeight(620);
        fenetre.show();

        ctx.rafraichirProjets();
    }
}
