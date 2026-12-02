package devtrack.client.ihm;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

/** Petites fabriques qui évitent de répéter le même code JavaFX dans chaque onglet. */
final class Outils {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Outils() {
    }

    /** Colonne de tableau : on donne un titre, une largeur et la façon de lire la valeur dans la ligne. */
    static <T> TableColumn<T, String> colonne(String titre, double largeur, Function<T, Object> valeur) {
        TableColumn<T, String> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeur);
        colonne.setCellValueFactory(donnees -> new SimpleStringProperty(texte(valeur.apply(donnees.getValue()))));
        return colonne;
    }

    /** Les colonnes se partagent la largeur disponible : pas de barre de défilement horizontale inutile. */
    static <T> javafx.scene.control.TableView<T> ajuster(javafx.scene.control.TableView<T> table) {
        table.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return table;
    }

    static String texte(Object valeur) {
        if (valeur == null) {
            return "";
        }
        if (valeur instanceof LocalDateTime date) {
            return date.format(DATE);
        }
        if (valeur instanceof Boolean b) {
            return b ? "oui" : "non";
        }
        if (valeur instanceof BigDecimal d) {
            return d.stripTrailingZeros().toPlainString();
        }
        return valeur.toString();
    }

    /** Grille de formulaire : une colonne de libellés et une colonne de champs qui s'étire. */
    static GridPane formulaire() {
        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        grille.setPadding(new Insets(0, 0, 0, 0));
        javafx.scene.layout.ColumnConstraints libelles = new javafx.scene.layout.ColumnConstraints();
        libelles.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE); // les libellés ne rétrécissent jamais (« … »)
        javafx.scene.layout.ColumnConstraints champs = new javafx.scene.layout.ColumnConstraints();
        champs.setHgrow(Priority.ALWAYS);
        grille.getColumnConstraints().addAll(libelles, champs);
        return grille;
    }

    static void ligne(GridPane grille, int rang, String libelle, Node champ) {
        grille.add(new Label(libelle), 0, rang);
        grille.add(champ, 1, rang);
        if (champ instanceof javafx.scene.layout.Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
    }

    static Button bouton(String texte, String classeStyle, Runnable action) {
        Button bouton = new Button(texte);
        if (classeStyle != null) {
            bouton.getStyleClass().add(classeStyle);
        }
        bouton.setOnAction(e -> action.run());
        return bouton;
    }

    static Label titreSection(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("titre-section");
        return label;
    }

    /** Lit un nombre entier saisi ; renvoie null si le texte n'est pas un entier. */
    static Integer entier(String texte) {
        try {
            return Integer.valueOf(texte.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Lit un nombre décimal saisi (virgule ou point) ; renvoie null si invalide. */
    static BigDecimal decimal(String texte) {
        try {
            return new BigDecimal(texte.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Texte vide devient null (le JSON enverra alors « null » pour un champ facultatif). */
    static String ouNull(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
