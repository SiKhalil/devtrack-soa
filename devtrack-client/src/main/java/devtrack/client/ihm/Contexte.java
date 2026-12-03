package devtrack.client.ihm;

import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import devtrack.client.rest.ClientRest;
import devtrack.client.rest.ErreurRest;
import devtrack.client.service.OrchestrateurAudit;
import devtrack.client.service.ServiceAuditClient;
import devtrack.client.soap.AuditException;
import jakarta.xml.ws.WebServiceException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;

/**
 * Ce que partagent tous les onglets : les services, la liste des projets, la barre d'état, et surtout
 * {@link #executer} qui fait les appels réseau HORS du thread de l'interface puis revient dessus.
 *
 * Règle JavaFX : tout ce qui touche à l'interface se fait sur le thread JavaFX ; tout ce qui attend le réseau
 * se fait sur un autre thread, sinon la fenêtre se fige pendant l'attente.
 */
public final class Contexte {

    public final ClientRest rest;
    public final ServiceAuditClient soap;
    public final OrchestrateurAudit orchestrateur;

    /** Liste des projets partagée : les listes déroulantes de tous les onglets s'y rattachent. */
    public final ObservableList<Projet> projets = FXCollections.observableArrayList();

    private static final ExecutorService THREADS = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "devtrack-reseau");
        t.setDaemon(true); // ne retient pas la fermeture de l'application
        return t;
    });

    private final Label barreEtat;
    private Consumer<Livrable> versAudit = l -> { };
    private javafx.stage.Window fenetre;

    public Contexte(ClientRest rest, ServiceAuditClient soap, Label barreEtat) {
        this.rest = rest;
        this.soap = soap;
        this.orchestrateur = new OrchestrateurAudit(soap, rest);
        this.barreEtat = barreEtat;
    }

    /** Fenêtre principale : propriétaire des boîtes de dialogue (centrées sur elle, toujours au-dessus d'elle). */
    public void setFenetre(javafx.stage.Window fenetre) {
        this.fenetre = fenetre;
    }

    private Alert alerte(Alert.AlertType type, String message, ButtonType... boutons) {
        Alert alerte = new Alert(type, message, boutons);
        if (fenetre != null) {
            alerte.initOwner(fenetre);
        }
        return alerte;
    }

    /** Branché par l'application : permet à l'onglet Livrables d'envoyer un livrable vers l'onglet Audit. */
    public void setVersAudit(Consumer<Livrable> versAudit) {
        this.versAudit = versAudit;
    }

    public void ouvrirAudit(Livrable livrable) {
        versAudit.accept(livrable);
    }

    // ---------------- Exécution asynchrone ----------------

    /** Exécute le travail en arrière-plan ; en cas d'erreur, affiche un message clair à l'utilisateur. */
    public <T> void executer(Callable<T> travail, Consumer<T> succes) {
        executer(travail, succes, this::erreur);
    }

    /** Variante où l'appelant décide comment réagir à l'échec (par exemple en silence). */
    public <T> void executer(Callable<T> travail, Consumer<T> succes, Consumer<Throwable> echec) {
        THREADS.submit(() -> {
            try {
                T resultat = travail.call();
                Platform.runLater(() -> succes.accept(resultat));
            } catch (Throwable e) {
                Platform.runLater(() -> echec.accept(e));
            }
        });
    }

    public void rafraichirProjets() {
        executer(rest::projets, liste -> {
            projets.setAll(liste);
            info(liste.size() + " projet(s) chargé(s).");
        });
    }

    // ---------------- Messages ----------------

    public void info(String message) {
        barreEtat.getStyleClass().remove("etat-erreur");
        barreEtat.setText(message);
    }

    /** Message d'erreur dans la barre d'état ET fenêtre explicative. */
    public void erreur(Throwable e) {
        String titre;
        String detail = "";

        if (e instanceof ErreurRest er) {
            titre = er.getStatut() > 0 ? er.getMessage() + " (HTTP " + er.getStatut() + ")" : er.getMessage();
            detail = String.join("\n", er.getDetails());
        } else if (e instanceof AuditException fault) {
            titre = "Le service d'audit a refusé la demande (SOAP Fault)";
            detail = fault.getFaultInfo().getDetail() + "\nCode : " + fault.getFaultInfo().getCode();
        } else if (e instanceof WebServiceException) {
            titre = "Le service d'audit SOAP est injoignable (" + soap.getAdresseWsdl() + ")";
            detail = "Vérifiez qu'il est publié : mvnw -pl devtrack-soap exec:exec";
        } else {
            titre = "Erreur inattendue";
            detail = String.valueOf(e);
        }
        barreEtat.getStyleClass().remove("etat-erreur");
        barreEtat.getStyleClass().add("etat-erreur");
        barreEtat.setText(titre);

        Alert alerte = alerte(Alert.AlertType.ERROR, "");
        alerte.setTitle("Erreur");
        alerte.setHeaderText(titre);
        alerte.setContentText(detail);
        alerte.show();
    }

    /** Refus local (saisie invalide) : pas besoin d'interroger le serveur. */
    public void refuser(String message) {
        Alert alerte = alerte(Alert.AlertType.WARNING, message);
        alerte.setHeaderText("Saisie incorrecte");
        alerte.show();
    }

    public boolean confirmer(String message) {
        Alert alerte = alerte(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alerte.setHeaderText("Confirmation");
        return alerte.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** Aide : cherche un projet par identifiant dans la liste partagée. */
    public Projet projetParId(Long id) {
        List<Projet> liste = projets;
        return liste.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }
}
