package devtrack.client.ihm;

import devtrack.client.modele.Projet;
import javafx.geometry.Insets;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Onglet « Projets » : liste à gauche, formulaire de création / modification à droite. */
public class OngletProjets extends Tab implements Rafraichissable {

    private final Contexte ctx;
    private final TableView<Projet> table = new TableView<>();
    private final TextField nom = new TextField();
    private final TextField responsable = new TextField();
    private final TextArea description = new TextArea();

    public OngletProjets(Contexte ctx) {
        super("Projets");
        this.ctx = ctx;
        setClosable(false);

        Outils.ajuster(table);
        table.setItems(ctx.projets);
        table.getColumns().add(Outils.colonne("N°", 50, Projet::id));
        table.getColumns().add(Outils.colonne("Nom", 220, Projet::nom));
        table.getColumns().add(Outils.colonne("Responsable", 160, Projet::responsable));
        table.getColumns().add(Outils.colonne("Créé le", 130, Projet::dateCreation));
        table.setPlaceholder(new javafx.scene.control.Label("Aucun projet. Créez-en un avec le formulaire."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, ancien, projet) -> remplir(projet));

        description.setPrefRowCount(4);
        description.setWrapText(true);
        GridPane formulaire = Outils.formulaire();
        Outils.ligne(formulaire, 0, "Nom *", nom);
        Outils.ligne(formulaire, 1, "Responsable *", responsable);
        Outils.ligne(formulaire, 2, "Description", description);

        HBox boutons = new HBox(8,
                Outils.bouton("Nouveau", null, this::nouveau),
                Outils.bouton("Enregistrer", "bouton-principal", this::enregistrer),
                Outils.bouton("Supprimer", "bouton-danger", this::supprimer),
                Outils.bouton("Actualiser", null, ctx::rafraichirProjets));

        VBox panneau = new VBox(12, Outils.titreSection("Détail du projet"), formulaire, boutons);
        panneau.getStyleClass().add("panneau");
        panneau.setPrefWidth(380);
        panneau.setMinWidth(340);

        VBox liste = new VBox(8, Outils.titreSection("Projets suivis"), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(liste, Priority.ALWAYS);

        HBox contenu = new HBox(14, liste, panneau);
        contenu.setPadding(new Insets(14));
        setContent(contenu);
    }

    @Override
    public void rafraichir() {
        ctx.rafraichirProjets();
    }

    private void remplir(Projet projet) {
        if (projet == null) {
            nom.clear();
            responsable.clear();
            description.clear();
        } else {
            nom.setText(projet.nom());
            responsable.setText(projet.responsable());
            description.setText(projet.description() == null ? "" : projet.description());
        }
    }

    private void nouveau() {
        table.getSelectionModel().clearSelection();
        remplir(null);
        nom.requestFocus();
    }

    private void enregistrer() {
        Projet choisi = table.getSelectionModel().getSelectedItem();
        // La validation complète est faite par le serveur : ses messages sont affichés tels quels.
        Projet saisi = new Projet(null, nom.getText().trim(), Outils.ouNull(description.getText()),
                responsable.getText().trim(), null);
        ctx.executer(
                () -> choisi == null ? ctx.rest.creerProjet(saisi) : ctx.rest.modifierProjet(choisi.id(), saisi),
                resultat -> {
                    ctx.info("Projet « " + resultat.nom() + " » " + (choisi == null ? "créé." : "modifié."));
                    ctx.rafraichirProjets();
                });
    }

    private void supprimer() {
        Projet choisi = table.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            ctx.refuser("Sélectionnez d'abord un projet dans la liste.");
            return;
        }
        if (!ctx.confirmer("Supprimer le projet « " + choisi.nom() + " » ?")) {
            return;
        }
        ctx.executer(() -> {
            ctx.rest.supprimerProjet(choisi.id());
            return choisi;
        }, supprime -> {
            ctx.info("Projet « " + supprime.nom() + " » supprimé.");
            ctx.rafraichirProjets();
        });
    }
}
