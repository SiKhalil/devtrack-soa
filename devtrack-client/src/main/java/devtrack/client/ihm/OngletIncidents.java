package devtrack.client.ihm;

import devtrack.client.modele.Incident;
import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Onglet « Incidents » : suivi des incidents avec filtres, modification complète et changement rapide de statut. */
public class OngletIncidents extends Tab implements Rafraichissable {

    private static final String TOUS = "(tous)";
    private static final Projet TOUS_LES_PROJETS = new Projet(null, "(tous les projets)", null, null, null);
    private static final Livrable AUCUN_LIVRABLE = new Livrable(null, null, "(aucun)", "", null, null, null, null,
            null, null);

    private final Contexte ctx;
    private final ObservableList<Incident> incidents = FXCollections.observableArrayList();
    private final TableView<Incident> table = new TableView<>(incidents);

    // Filtres
    private final ObservableList<Projet> projetsFiltre = FXCollections.observableArrayList();
    private final ComboBox<Projet> filtreProjet = new ComboBox<>(projetsFiltre);
    private final ComboBox<String> filtreStatut = new ComboBox<>(
            FXCollections.observableArrayList(TOUS, "OUVERT", "EN_COURS", "RESOLU"));
    private final ComboBox<String> filtreSeverite = new ComboBox<>(
            FXCollections.observableArrayList(TOUS, "MINEURE", "MAJEURE", "CRITIQUE"));

    // Formulaire
    private final ComboBox<Projet> projet = new ComboBox<>();
    private final ObservableList<Livrable> livrablesDuProjet = FXCollections.observableArrayList();
    private final ComboBox<Livrable> livrable = new ComboBox<>(livrablesDuProjet);
    private final TextField titre = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<String> severite = new ComboBox<>(
            FXCollections.observableArrayList("MINEURE", "MAJEURE", "CRITIQUE"));
    private final ComboBox<String> statut = new ComboBox<>(
            FXCollections.observableArrayList("OUVERT", "EN_COURS", "RESOLU"));
    private final TextField assigne = new TextField();

    public OngletIncidents(Contexte ctx) {
        super("Incidents");
        this.ctx = ctx;
        setClosable(false);

        // --- filtres ---
        filtreProjet.getSelectionModel().select(TOUS_LES_PROJETS);
        filtreStatut.getSelectionModel().select(TOUS);
        filtreSeverite.getSelectionModel().select(TOUS);
        majProjetsFiltre();
        ctx.projets.addListener((ListChangeListener<Projet>) c -> majProjetsFiltre());
        HBox filtres = new HBox(10, new Label("Projet :"), filtreProjet, new Label("Statut :"), filtreStatut,
                new Label("Sévérité :"), filtreSeverite, Outils.bouton("Filtrer / actualiser", null, this::rafraichir));
        filtres.setAlignment(Pos.CENTER_LEFT);

        // --- tableau ---
        Outils.ajuster(table);
        table.getColumns().add(Outils.colonne("N°", 45, Incident::id));
        table.getColumns().add(Outils.colonne("Projet", 140, i -> {
            Projet p = ctx.projetParId(i.projetId());
            return p == null ? i.projetId() : p.nom();
        }));
        table.getColumns().add(Outils.colonne("Titre", 220, Incident::titre));
        table.getColumns().add(Outils.colonne("Sévérité", 80, Incident::severite));
        table.getColumns().add(Outils.colonne("Statut", 80, Incident::statut));
        table.getColumns().add(Outils.colonne("Assigné à", 110, Incident::assigne));
        table.getColumns().add(Outils.colonne("Créé le", 120, Incident::dateCreation));
        table.setPlaceholder(new Label("Aucun incident pour ces filtres."));
        // Les incidents critiques non résolus sont surlignés, les résolus atténués.
        table.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Incident i, boolean vide) {
                super.updateItem(i, vide);
                getStyleClass().removeAll("ligne-critique", "ligne-resolue");
                if (!vide && i != null) {
                    if ("RESOLU".equals(i.statut())) {
                        getStyleClass().add("ligne-resolue");
                    } else if ("CRITIQUE".equals(i.severite())) {
                        getStyleClass().add("ligne-critique");
                    }
                }
            }
        });
        table.getSelectionModel().selectedItemProperty().addListener((obs, ancien, i) -> remplir(i));

        // --- formulaire ---
        projet.setItems(ctx.projets);
        projet.setPromptText("Choisissez un projet");
        projet.getSelectionModel().selectedItemProperty().addListener((obs, ancien, p) -> {
            if (table.getSelectionModel().getSelectedItem() == null) {
                chargerLivrables(p == null ? null : p.id(), null);
            }
        });
        livrable.setItems(livrablesDuProjet);
        description.setPrefRowCount(3);
        description.setWrapText(true);
        for (ComboBox<?> c : List.of(projet, livrable, severite, statut)) {
            c.setMaxWidth(Double.MAX_VALUE);
        }
        GridPane formulaire = Outils.formulaire();
        Outils.ligne(formulaire, 0, "Projet *", projet);
        Outils.ligne(formulaire, 1, "Livrable", livrable);
        Outils.ligne(formulaire, 2, "Titre *", titre);
        Outils.ligne(formulaire, 3, "Description", description);
        Outils.ligne(formulaire, 4, "Sévérité *", severite);
        Outils.ligne(formulaire, 5, "Statut", statut);
        Outils.ligne(formulaire, 6, "Assigné à", assigne);

        HBox boutons1 = new HBox(8,
                Outils.bouton("Nouveau", null, this::nouveau),
                Outils.bouton("Enregistrer", "bouton-principal", this::enregistrer),
                Outils.bouton("Supprimer", "bouton-danger", this::supprimer));
        HBox boutons2 = new HBox(8,
                Outils.bouton("▶ Prendre en charge", null, () -> changerStatut("EN_COURS")),
                Outils.bouton("✔ Marquer résolu", null, () -> changerStatut("RESOLU")));

        VBox panneau = new VBox(12, Outils.titreSection("Détail de l'incident"), formulaire, boutons1, boutons2);
        panneau.getStyleClass().add("panneau");
        panneau.setPrefWidth(400);
        panneau.setMinWidth(360);

        VBox liste = new VBox(8, filtres, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(liste, Priority.ALWAYS);
        HBox contenu = new HBox(14, liste, panneau);
        contenu.setPadding(new Insets(14));
        setContent(contenu);
        remplir(null);
    }

    private void majProjetsFiltre() {
        Projet selection = filtreProjet.getSelectionModel().getSelectedItem();
        List<Projet> nouveaux = new ArrayList<>();
        nouveaux.add(TOUS_LES_PROJETS);
        nouveaux.addAll(ctx.projets);
        projetsFiltre.setAll(nouveaux);
        filtreProjet.getSelectionModel().select(selection != null && nouveaux.contains(selection) ? selection
                : TOUS_LES_PROJETS);
    }

    @Override
    public void rafraichir() {
        Projet p = filtreProjet.getSelectionModel().getSelectedItem();
        String s = filtreStatut.getValue();
        String g = filtreSeverite.getValue();
        Long projetId = p == null ? null : p.id();
        String statutFiltre = TOUS.equals(s) ? null : s;
        String severiteFiltre = TOUS.equals(g) ? null : g;
        ctx.executer(() -> ctx.rest.incidents(statutFiltre, severiteFiltre, projetId), liste -> {
            incidents.setAll(liste);
            ctx.info(liste.size() + " incident(s) affiché(s).");
        });
    }

    /** Charge les livrables du projet pour la liste déroulante ; sélectionne ensuite celui demandé (ou « aucun »). */
    private void chargerLivrables(Long projetId, Long livrableASelectionner) {
        if (projetId == null) {
            livrablesDuProjet.setAll(AUCUN_LIVRABLE);
            livrable.getSelectionModel().select(AUCUN_LIVRABLE);
            return;
        }
        ctx.executer(() -> ctx.rest.livrables(projetId), liste -> {
            List<Livrable> choix = new ArrayList<>();
            choix.add(AUCUN_LIVRABLE);
            choix.addAll(liste);
            livrablesDuProjet.setAll(choix);
            livrable.getSelectionModel().select(choix.stream()
                    .filter(l -> l.id() != null && l.id().equals(livrableASelectionner)).findFirst()
                    .orElse(AUCUN_LIVRABLE));
        });
    }

    private void remplir(Incident i) {
        if (i == null) {
            projet.setDisable(false);
            projet.getSelectionModel().clearSelection();
            livrablesDuProjet.setAll(AUCUN_LIVRABLE);
            livrable.getSelectionModel().select(AUCUN_LIVRABLE);
            titre.clear();
            description.clear();
            severite.getSelectionModel().select("MAJEURE");
            statut.getSelectionModel().select("OUVERT");
            assigne.clear();
        } else {
            projet.setDisable(true); // le projet d'un incident ne change pas (règle de l'API)
            projet.getSelectionModel().select(ctx.projetParId(i.projetId()));
            chargerLivrables(i.projetId(), i.livrableId());
            titre.setText(i.titre());
            description.setText(i.description() == null ? "" : i.description());
            severite.getSelectionModel().select(i.severite());
            statut.getSelectionModel().select(i.statut());
            assigne.setText(i.assigne() == null ? "" : i.assigne());
        }
    }

    private void nouveau() {
        table.getSelectionModel().clearSelection();
        remplir(null);
        titre.requestFocus();
    }

    private void enregistrer() {
        Incident existant = table.getSelectionModel().getSelectedItem();
        Projet projetChoisi = projet.getSelectionModel().getSelectedItem();
        if (existant == null && projetChoisi == null) {
            ctx.refuser("Choisissez le projet concerné par l'incident.");
            return;
        }
        Livrable livrableChoisi = livrable.getSelectionModel().getSelectedItem();
        Long livrableId = livrableChoisi == null ? null : livrableChoisi.id();
        Long projetId = existant == null ? projetChoisi.id() : existant.projetId();
        Incident saisi = new Incident(null, projetId, livrableId, titre.getText().trim(),
                Outils.ouNull(description.getText()), severite.getValue(), statut.getValue(),
                Outils.ouNull(assigne.getText()), null, null);
        ctx.executer(() -> existant == null ? ctx.rest.creerIncident(saisi)
                : ctx.rest.modifierIncident(existant.id(), saisi), resultat -> {
                    ctx.info("Incident n°" + resultat.id() + (existant == null ? " créé." : " modifié."));
                    rafraichir();
                });
    }

    private void changerStatut(String nouveauStatut) {
        Incident choisi = table.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            ctx.refuser("Sélectionnez d'abord un incident dans la liste.");
            return;
        }
        ctx.executer(() -> ctx.rest.changerStatut(choisi.id(), nouveauStatut), resultat -> {
            ctx.info("Incident n°" + resultat.id() + " : statut " + resultat.statut() + ".");
            rafraichir();
        });
    }

    private void supprimer() {
        Incident choisi = table.getSelectionModel().getSelectedItem();
        if (choisi == null) {
            ctx.refuser("Sélectionnez d'abord un incident dans la liste.");
            return;
        }
        if (!ctx.confirmer("Supprimer l'incident « " + choisi.titre() + " » ?")) {
            return;
        }
        ctx.executer(() -> {
            ctx.rest.supprimerIncident(choisi.id());
            return choisi;
        }, supprime -> {
            ctx.info("Incident n°" + supprime.id() + " supprimé.");
            rafraichir();
        });
    }
}
