package devtrack.client.ihm;

import devtrack.client.modele.AuditHistorique;
import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import devtrack.client.soap.RapportAudit;
import devtrack.client.soap.RegleInfo;
import devtrack.client.soap.Verdict;
import devtrack.client.soap.Violation;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Onglet « Audit » : lance l'audit d'un livrable (SOAP), affiche le rapport, les règles applicables (SOAP)
 * et l'historique des audits précédents (REST).
 */
public class OngletAudit extends Tab implements Rafraichissable {

    private final Contexte ctx;
    private final ComboBox<Projet> projet = new ComboBox<>();
    private final ObservableList<Livrable> livrablesDuProjet = FXCollections.observableArrayList();
    private final ComboBox<Livrable> livrable = new ComboBox<>(livrablesDuProjet);

    private final Label verdict = new Label("Aucun audit lancé");
    private final ProgressBar barreScore = new ProgressBar(0);
    private final Label texteScore = new Label("");
    private final ObservableList<Violation> violations = FXCollections.observableArrayList();
    private final ObservableList<RegleInfo> regles = FXCollections.observableArrayList();
    private final ObservableList<AuditHistorique> historique = FXCollections.observableArrayList();

    /** Livrable à sélectionner et auditer dès que la liste du projet est chargée (demande venant d'un autre onglet). */
    private Livrable demandeExterne;

    public OngletAudit(Contexte ctx) {
        super("Audit qualité");
        this.ctx = ctx;
        setClosable(false);

        projet.setItems(ctx.projets);
        projet.setPromptText("Projet");
        projet.setPrefWidth(220);
        projet.getSelectionModel().selectedItemProperty().addListener((obs, ancien, p) -> chargerLivrables(null));
        livrable.setPromptText("Livrable");
        livrable.setPrefWidth(240);
        livrable.getSelectionModel().selectedItemProperty().addListener((obs, ancien, l) -> livrableChoisi(l));

        HBox choix = new HBox(10, new Label("Projet :"), projet, new Label("Livrable :"), livrable,
                Outils.bouton("Lancer l'audit", "bouton-audit", this::lancer));
        choix.setAlignment(Pos.CENTER_LEFT);

        // --- résultat ---
        verdict.getStyleClass().addAll("badge", "badge-neutre");
        verdict.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE); // le badge ne doit jamais être tronqué
        texteScore.getStyleClass().add("score");
        texteScore.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        barreScore.setPrefWidth(140);
        HBox resume = new HBox(16, verdict, barreScore, texteScore);
        resume.setAlignment(Pos.CENTER_LEFT);

        TableView<Violation> tableViolations = Outils.ajuster(new TableView<>(violations));
        tableViolations.getColumns().add(Outils.colonne("Règle", 55, Violation::getRegleId));
        tableViolations.getColumns().add(Outils.colonne("Sévérité", 80, Violation::getSeverite));
        tableViolations.getColumns().add(Outils.colonne("Bloquante", 75, Violation::isBloquante));
        tableViolations.getColumns().add(Outils.colonne("Mesuré", 65, Violation::getValeurMesuree));
        tableViolations.getColumns().add(Outils.colonne("Attendu", 80, v -> v.getOperateur() + " " + v.getSeuil()));
        tableViolations.getColumns().add(Outils.colonne("Explication", 380, Violation::getMessage));
        tableViolations.setPlaceholder(new Label("Aucune règle violée (ou audit non lancé)."));

        VBox resultat = new VBox(10, Outils.titreSection("Rapport d'audit (service SOAP)"), resume,
                Outils.titreSection("Règles non respectées"), tableViolations);
        VBox.setVgrow(tableViolations, Priority.ALWAYS);
        resultat.getStyleClass().add("panneau");
        HBox.setHgrow(resultat, Priority.ALWAYS);

        // --- règles applicables ---
        TableView<RegleInfo> tableRegles = Outils.ajuster(new TableView<>(regles));
        tableRegles.getColumns().add(Outils.colonne("Règle", 50, RegleInfo::getId));
        tableRegles.getColumns().add(Outils.colonne("Métrique", 150, RegleInfo::getMetrique));
        tableRegles.getColumns().add(Outils.colonne("Condition", 75, r -> r.getOperateur() + " " + r.getSeuil()));
        tableRegles.getColumns().add(Outils.colonne("Poids", 50, RegleInfo::getPoids));
        tableRegles.getColumns().add(Outils.colonne("Bloquante", 70, RegleInfo::isBloquante));
        tableRegles.setPlaceholder(new Label("Choisissez un livrable."));
        VBox panneauRegles = new VBox(10, Outils.titreSection("Règles applicables (référentiel XML via SOAP)"),
                tableRegles);
        VBox.setVgrow(tableRegles, Priority.ALWAYS);
        panneauRegles.getStyleClass().add("panneau");
        panneauRegles.setPrefWidth(420);
        panneauRegles.setMinWidth(380);

        HBox milieu = new HBox(14, resultat, panneauRegles);
        VBox.setVgrow(milieu, Priority.ALWAYS);

        // --- historique ---
        TableView<AuditHistorique> tableHistorique = Outils.ajuster(new TableView<>(historique));
        tableHistorique.getColumns().add(Outils.colonne("Date", 130, AuditHistorique::dateAudit));
        tableHistorique.getColumns().add(Outils.colonne("Score", 60, AuditHistorique::score));
        tableHistorique.getColumns().add(Outils.colonne("Verdict", 120, AuditHistorique::verdict));
        tableHistorique.getColumns().add(Outils.colonne("Règles violées", 300, AuditHistorique::violations));
        tableHistorique.setPlaceholder(new Label("Aucun audit enregistré pour ce livrable."));
        tableHistorique.setPrefHeight(150);
        tableHistorique.setMinHeight(120);
        VBox panneauHistorique = new VBox(8, Outils.titreSection("Historique des audits (API REST)"), tableHistorique);
        panneauHistorique.getStyleClass().add("panneau");

        VBox contenu = new VBox(12, choix, milieu, panneauHistorique);
        contenu.setPadding(new Insets(14));
        setContent(contenu);
    }

    @Override
    public void rafraichir() {
        Livrable l = livrable.getSelectionModel().getSelectedItem();
        if (l != null) {
            chargerHistorique(l);
        }
    }

    /** Appelé depuis l'onglet Livrables : sélectionne le livrable puis lance l'audit. */
    public void ouvrir(Livrable l) {
        demandeExterne = l;
        Projet cible = ctx.projetParId(l.projetId());
        if (cible != null && cible.equals(projet.getSelectionModel().getSelectedItem())) {
            chargerLivrables(l.id()); // le projet est déjà le bon : pas d'événement de sélection, on charge nous-mêmes
        } else {
            projet.getSelectionModel().select(cible); // déclenche chargerLivrables via l'écouteur
        }
    }

    /** @param demande identifiant de livrable à sélectionner ensuite, ou null. */
    private void chargerLivrables(Long demande) {
        Projet p = projet.getSelectionModel().getSelectedItem();
        if (p == null) {
            livrablesDuProjet.clear();
            return;
        }
        ctx.executer(() -> ctx.rest.livrables(p.id()), liste -> {
            livrablesDuProjet.setAll(liste);
            Long aChoisir = demande != null ? demande : demandeExterne == null ? null : demandeExterne.id();
            liste.stream().filter(l -> l.id().equals(aChoisir)).findFirst()
                    .ifPresentOrElse(l -> {
                        livrable.getSelectionModel().select(l);
                        if (demandeExterne != null) {
                            demandeExterne = null;
                            lancer();
                        }
                    }, () -> demandeExterne = null);
        });
    }

    private void livrableChoisi(Livrable l) {
        regles.clear();
        historique.clear();
        if (l == null) {
            return;
        }
        // Les règles viennent du service SOAP ; si lui seul est arrêté, l'historique REST reste utilisable.
        ctx.executer(() -> ctx.soap.regles(l.type()), regles::setAll, e -> {
            java.util.logging.Logger.getLogger(OngletAudit.class.getName())
                    .log(java.util.logging.Level.WARNING, "Chargement des règles impossible", e);
            ctx.info("Règles indisponibles : service SOAP injoignable.");
        });
        chargerHistorique(l);
    }

    private void chargerHistorique(Livrable l) {
        ctx.executer(() -> ctx.rest.audits(l.id()), historique::setAll);
    }

    private void lancer() {
        Livrable l = livrable.getSelectionModel().getSelectedItem();
        if (l == null) {
            ctx.refuser("Choisissez d'abord un livrable à auditer.");
            return;
        }
        ctx.info("Audit de « " + l + " » en cours…");
        ctx.executer(() -> ctx.orchestrateur.auditerEtEnregistrer(l), resultat -> {
            afficher(resultat.rapport());
            if (resultat.avertissement() != null) {
                ctx.info(resultat.avertissement());
            } else {
                ctx.info("Audit de « " + l + " » terminé et enregistré.");
                chargerHistorique(l);
            }
        });
    }

    private void afficher(RapportAudit rapport) {
        EtatBadge etat = EtatBadge.pour(rapport.getVerdict() == Verdict.CONFORME,
                rapport.getViolations().getViolation().size());
        verdict.setText(etat.texte());
        verdict.getStyleClass().removeAll("badge-neutre", "badge-conforme", "badge-alerte", "badge-non-conforme");
        verdict.getStyleClass().add(etat.classeCss());
        barreScore.setProgress(rapport.getScore() / 100.0);
        texteScore.setText("Score " + rapport.getScore() + "/100 · seuil " + rapport.getSeuilConformite());
        List<Violation> liste = rapport.getViolations().getViolation();
        violations.setAll(liste);
    }
}
