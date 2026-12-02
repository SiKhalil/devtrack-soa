package devtrack.xml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.namespace.QName;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Accès au référentiel qualité : charge le document XML (après validation XSD)
 * et l'interroge avec des requêtes XPath.
 *
 * Le document est en lecture seule après chargement ; chaque requête crée son propre
 * objet XPath (XPath n'est pas thread-safe), donc la classe peut être partagée.
 */
public final class ReferentielQualite {

    private static final String XML_PAR_DEFAUT = "/referentiel-qualite.xml";
    private static final String XSD_PAR_DEFAUT = "/referentiel-qualite.xsd";

    private final Document document;

    private ReferentielQualite(Document document) {
        this.document = document;
    }

    /** Charge le référentiel fourni avec l'application (dans les ressources). */
    public static ReferentielQualite chargerParDefaut() {
        try (InputStream xml = ReferentielQualite.class.getResourceAsStream(XML_PAR_DEFAUT);
             InputStream xsd = ReferentielQualite.class.getResourceAsStream(XSD_PAR_DEFAUT)) {
            if (xml == null || xsd == null) {
                throw new IllegalStateException("Ressources du référentiel introuvables");
            }
            return charger(xml, xsd);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture du référentiel impossible", e);
        }
    }

    /**
     * Valide le XML avec le XSD puis le charge.
     *
     * @throws ReferentielInvalideException si le document ne respecte pas le schéma
     */
    public static ReferentielQualite charger(InputStream xml, InputStream xsd) {
        try {
            byte[] contenu = xml.readAllBytes();
            List<String> erreurs = ValidateurXsd.valider(contenu, xsd);
            if (!erreurs.isEmpty()) {
                throw new ReferentielInvalideException(erreurs);
            }
            return new ReferentielQualite(analyser(contenu));
        } catch (IOException | SAXException | ParserConfigurationException e) {
            throw new IllegalStateException("Chargement du référentiel impossible", e);
        }
    }

    private static Document analyser(byte[] contenu) throws ParserConfigurationException, IOException, SAXException {
        DocumentBuilderFactory fabrique = DocumentBuilderFactory.newInstance();
        fabrique.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrique.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // anti-XXE
        DocumentBuilder constructeur = fabrique.newDocumentBuilder();
        return constructeur.parse(new java.io.ByteArrayInputStream(contenu));
    }

    // ===================== Requêtes XPath =====================

    /** XPath : /referentiel/typeLivrable/@code */
    public List<String> typesDisponibles() {
        NodeList noeuds = (NodeList) evaluer("/referentiel/typeLivrable/@code", null, XPathConstants.NODESET);
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < noeuds.getLength(); i++) {
            codes.add(noeuds.item(i).getNodeValue());
        }
        return codes;
    }

    /** XPath : count(/referentiel/typeLivrable[@code=$valeur]) > 0 */
    public boolean typeConnu(String code) {
        return (Boolean) evaluer("count(/referentiel/typeLivrable[@code=$valeur]) > 0", code, XPathConstants.BOOLEAN);
    }

    /** XPath : /referentiel/typeLivrable[@code=$valeur]/@seuilConformite */
    public int seuilConformite(String code) {
        String valeur = (String) evaluer("/referentiel/typeLivrable[@code=$valeur]/@seuilConformite", code,
                XPathConstants.STRING);
        if (valeur.isEmpty()) {
            throw new IllegalArgumentException("Type de livrable inconnu : " + code);
        }
        return Integer.parseInt(valeur);
    }

    /** XPath : /referentiel/typeLivrable[@code=$valeur]/regle */
    public List<Regle> regles(String code) {
        return lireRegles("/referentiel/typeLivrable[@code=$valeur]/regle", code);
    }

    /** XPath avec prédicat : .../regle[@bloquante='true' or @bloquante='1'] */
    public List<Regle> reglesBloquantes(String code) {
        return lireRegles("/referentiel/typeLivrable[@code=$valeur]/regle[@bloquante='true' or @bloquante='1']", code);
    }

    /** XPath : sum(/referentiel/typeLivrable[@code=$valeur]/regle/@poids) */
    public int poidsTotal(String code) {
        double somme = (Double) evaluer("sum(/referentiel/typeLivrable[@code=$valeur]/regle/@poids)", code,
                XPathConstants.NUMBER);
        return (int) somme;
    }

    /** XPath : //regle[@id=$valeur] ; renvoie null si la règle n'existe pas. */
    public Regle regleParId(String id) {
        List<Regle> trouvees = lireRegles("//regle[@id=$valeur]", id);
        return trouvees.isEmpty() ? null : trouvees.get(0);
    }

    // ===================== Utilitaires =====================

    private List<Regle> lireRegles(String expression, String parametre) {
        NodeList noeuds = (NodeList) evaluer(expression, parametre, XPathConstants.NODESET);
        List<Regle> regles = new ArrayList<>();
        for (int i = 0; i < noeuds.getLength(); i++) {
            regles.add(versRegle((Element) noeuds.item(i)));
        }
        return regles;
    }

    private static Regle versRegle(Element e) {
        String bloquante = e.getAttribute("bloquante");
        Node message = e.getElementsByTagName("message").item(0);
        return new Regle(
                e.getAttribute("id"),
                e.getAttribute("metrique"),
                e.getAttribute("operateur"),
                Double.parseDouble(e.getAttribute("seuil")),
                Integer.parseInt(e.getAttribute("poids")),
                e.getAttribute("severite"),
                "true".equals(bloquante) || "1".equals(bloquante),
                message == null ? "" : message.getTextContent().trim());
    }

    /**
     * Évalue une expression XPath. La valeur venant de l'extérieur (code du type, id de règle)
     * est passée comme VARIABLE XPath ($valeur) et jamais concaténée dans l'expression :
     * cela empêche l'injection XPath (équivalent de l'injection SQL).
     */
    private Object evaluer(String expression, String valeur, QName typeRetour) {
        try {
            XPath xpath = XPathFactory.newInstance().newXPath();
            xpath.setXPathVariableResolver(nom -> "valeur".equals(nom.getLocalPart()) ? valeur : null);
            return xpath.evaluate(expression, document, typeRetour);
        } catch (XPathExpressionException e) {
            throw new IllegalStateException("Requête XPath invalide : " + expression, e);
        }
    }
}
