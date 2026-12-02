package devtrack.xml;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Démonstration de la phase 1 (à lancer depuis la ligne de commande) :
 * validation XSD d'un document valide et d'un document invalide, puis requêtes XPath.
 */
public final class DemoXml {

    private DemoXml() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== 1. Validation XSD du référentiel ===");
        afficherValidation("referentiel-qualite.xml", "/referentiel-qualite.xml");
        afficherValidation("exemples/referentiel-invalide.xml", "/exemples/referentiel-invalide.xml");

        System.out.println();
        System.out.println("=== 2. Requêtes XPath ===");
        ReferentielQualite referentiel = ReferentielQualite.chargerParDefaut();

        System.out.println("/referentiel/typeLivrable/@code");
        System.out.println("  -> " + referentiel.typesDisponibles());

        System.out.println("/referentiel/typeLivrable[@code='RELEASE']/@seuilConformite");
        System.out.println("  -> " + referentiel.seuilConformite("RELEASE"));

        System.out.println("/referentiel/typeLivrable[@code='RELEASE']/regle");
        referentiel.regles("RELEASE").forEach(r -> System.out.println("  -> " + r));

        System.out.println("/referentiel/typeLivrable[@code='RELEASE']/regle[@bloquante='true']");
        referentiel.reglesBloquantes("RELEASE").forEach(r -> System.out.println("  -> " + r.id() + " : " + r.message()));

        System.out.println("sum(/referentiel/typeLivrable[@code='RELEASE']/regle/@poids)");
        System.out.println("  -> " + referentiel.poidsTotal("RELEASE"));

        System.out.println("//regle[@id='R02']");
        System.out.println("  -> " + referentiel.regleParId("R02"));
    }

    private static void afficherValidation(String nom, String ressource) throws IOException, org.xml.sax.SAXException {
        try (InputStream xml = DemoXml.class.getResourceAsStream(ressource);
             InputStream xsd = DemoXml.class.getResourceAsStream("/referentiel-qualite.xsd")) {
            List<String> erreurs = ValidateurXsd.valider(xml, xsd);
            if (erreurs.isEmpty()) {
                System.out.println(nom + " : VALIDE");
            } else {
                System.out.println(nom + " : INVALIDE (" + erreurs.size() + " erreur(s))");
                erreurs.forEach(e -> System.out.println("  - " + e));
            }
        }
    }
}
