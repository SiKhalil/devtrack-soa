package devtrack.client.ihm;

import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import java.math.BigDecimal;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Onglet « Livrables » : les livrables du projet choisi, avec leurs métriques qualité. */
public class OngletLivrables extends Tab implements Rafraichissable {

    private static final List<String> TYPES = List.of("RELEASE", "RAPPORT_TESTS", "DOCUMENTATION");

    private final Contexte ctx;
    private final ComboBox<Projet> projet = new ComboBox<>();
    private Long dernierProjetId;
    private final ObservableList<Livrable> livrables = FXCollections.observableArrayList();
    private final TableView<Livrable> table = new TableView<>(livrables);

    private final TextField nom = new TextField();
    private final ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(TYPES));
    private final TextField version = new TextField();
    private final TextField couverture = new TextField();
    private final TextField bugs = new TextField();
    private final CheckBox documentation = new CheckBox("Documentation présente");
    private final TextField todo = new TextField();

    public OngletLivrables(Contexte ctx) {
        super("Livrables");
        this.ctx = ctx;
        setClosable(false);

        projet.setItems(ctx.projets);
        projet.setPromptText("Choisissez un projet");
        projet.setPrefWidth(280);
        projet.getSelectionModel().selectedItemProperty().addListener((obs, ancien, p) -> {
            if (p != null) {
                dernierProjetId = p.id();
            }
            chargerLivrables();
        });
        // Quand la liste des projets est rechargée (création, modification...), la liste déroulante perd sa sélection :
        // on resélectionne le même projet (ou le premier). runLater : après le traitement interne du ComboBox.
        ctx.projets.addListener((javafx.collections.ListChangeListener<Projet>) c -> javafx.application.Platform.runLater(() -> {
            if (projet.getSelectionModel().getSelectedItem() == null && !ctx.projets.isEmpty()) {
                Projet memeProjet = ctx.projetParId(dernierProjetId);
                projet.getSelectionModel().select(memeProjet != null ? memeProjet : ctx.projets.get(0));
            }
        }));

        Outils.ajuster(table);
        table.getColumns().add(Outils.colonne("N°", 45, Livrable::id));
        table.getColumns().add(Outils.colonne("Nom", 150, Livrable::nom));
        table.getColumns().add(Outils.colonne("Type", 115, Livrable::type));
        table.getColumns().add(Outils.colonne("Version", 70, Livrable::version));
        table.getColumns().add(Outils.colonne("Couv. %", 65, Livrable::couvertureTests));
        table.getColumns().add(Outils.colonne("Bugs crit.", 70, Livrable::bugsCritiques));
        table.getColumns().add(Outils.colonne("Doc", 50, Livrable::documentationPresente));
        table.getColumns().add(Outils.colonne("TODO", 55, Livrable::nbTodo));
        table.setPlaceholder(new Label("Aucun livrable pour ce projet."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, ancien, l) -> remplir(l));

        type.setMaxWidth(Double.MAX_VALUE);
        GridPane formulaire = Outils.formulaire();
        Outils.ligne(formulaire, 0, "Nom *", nom);
        Outils.ligne(formulaire, 1, "Type *", type);
        Outils.ligne(formulaire, 2, "Version *", version);
        Outils.ligne(formulaire, 3, "Couverture (0-100) *", couverture);
        Outils.ligne(formulaire, 4, "Bugs critiques", bugs);
        Outils.ligne(formulaire, 5, "TODO dans le code", todo);
        formulaire.add(documentation, 1, 6);

        HBox lignesBoutons1 = new HBox(8,
                Outils.bouton("Nouveau", null, this::nouveau),
                Outils.bouton("Enregistrer", "bouton-principal", this::enregistrer),
                Outils.bouton("Supprimer", "bouton-danger", this::supprimer));
        HBox ligneAudit = new HBox(Outils.bouton("Auditer ce livrable  →", "bouton-audit", this::auditer));

        VBox panneau = new VBox(12, Outils.titreSection("Détail du livrable"), formulaire, lignesBoutons1, ligneAudit);
        panneau.getStyleClass().add("panneau");
        panneau.setPrefWidth(380);
        panneau.setMinWidth(340);

        HBox haut = new HBox(10, new Label("Projet :"), projet,
                Outils.bouton("Actualiser", null, this::rafraichir));
        haut.setAlignment(Pos.CENTER_LEFT);
        VBox liste = new VBox(8, haut, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(liste, Priority.ALWAYS);

        HBox contenu = new HBox(14, liste, panneau);
        contenu.setPadding(new Insets(14));
        setContent(contenu);
        nouveau();
    }

    @Override
    public void rafraichir() {
        chargerLivrables();
    }

    private void chargerLivrables() {
        Projet choisi = projet.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            livrables.clear();
            return;
        }
        ctx.executer(() -> ctx.rest.livrables(choisi.id()), liste -> {
            livrables.setAll(liste);
            ctx.info(liste.size() + " livrable(s) dans « " + choisi.nom() + " ».");
        });
    }

    private void remplir(Livrable l) {
        if (l == null) {
            nom.clear();
            type.getSelectionModel().select("RELEASE");
            version.clear();
            couverture.clear();
            bugs.setText("0");
            todo.setText("0");
            documentation.setSelected(false);
        } else {
            nom.setText(l.nom());
            type.getSelectionModel().select(l.type());
            version.setText(l.version());
            couverture.setText(Outils.texte(l.couvertureTests()));
            bugs.setText(String.valueOf(l.bugsCritiques()));
            todo.setText(String.valueOf(l.nbTodo()));
            documentation.setSelected(Boolean.TRUE.equals(l.documentationPresente()));
        }
    }

    private void nouveau() {
        table.getSelectionModel().clearSelection();
        remplir(null);
    }

    /** Lit le formulaire ; renvoie null (après avoir prévenu l'utilisateur) si un nombre est mal saisi. */
    private Livrable lireFormulaire() {
        BigDecimal couvertureSaisie = Outils.decimal(couverture.getText());
        Integer bugsSaisis = Outils.entier(bugs.getText());
        Integer todoSaisis = Outils.entier(todo.getText());
        if (couvertureSaisie == null) {
            ctx.refuser("La couverture de tests doit être un nombre (par exemple 82,5).");
            return null;
        }
        if (bugsSaisis == null || todoSaisis == null) {
            ctx.refuser("Les bugs critiques et les TODO doivent être des nombres entiers.");
            return null;
        }
        return new Livrable(null, null, nom.getText().trim(), type.getValue(), version.getText().trim(),
                couvertureSaisie, bugsSaisis, documentation.isSelected(), todoSaisis, null);
    }

    private void enregistrer() {
        Projet projetChoisi = projet.getSelectionModel().getSelectedItem();
        if (projetChoisi == null) {
            ctx.refuser("Choisissez d'abord un projet.");
            return;
        }
        Livrable saisi = lireFormulaire();
        if (saisi == null) {
            return;
        }
        Livrable existant = table.getSelectionModel().getSelectedItem();
        ctx.executer(
                () -> existant == null ? ctx.rest.creerLivrable(projetChoisi.id(), saisi)
                        : ctx.rest.modifierLivrable(existant.id(), saisi),
                resultat -> {
                    ctx.info("Livrable « " + resultat + " » " + (existant == null ? "déposé." : "modifié."));
                    chargerLivrables();
                });
    }

    private void supprimer() {
        Livrable choisi = table.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            ctx.refuser("Sélectionnez d'abord un livrable dans la liste.");
            return;
        }
        if (!ctx.confirmer("Supprimer le livrable « " + choisi + " » ?\nSes audits seront supprimés aussi.")) {
            return;
        }
        ctx.executer(() -> {
            ctx.rest.supprimerLivrable(choisi.id());
            return choisi;
        }, supprime -> {
            ctx.info("Livrable « " + supprime + " » supprimé.");
            chargerLivrables();
        });
    }

    private void auditer() {
        Livrable choisi = table.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            ctx.refuser("Sélectionnez d'abord le livrable à auditer.");
            return;
        }
        ctx.ouvrirAudit(choisi);
    }
}
