package devtrack.xml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * Valide un document XML par rapport à un schéma XSD avec JAXP.
 * Deux niveaux de contrôle : « bien formé » (syntaxe XML correcte)
 * puis « valide » (respecte les types et restrictions du XSD).
 */
public final class ValidateurXsd {

    private ValidateurXsd() {
    }

    /**
     * @return la liste des erreurs trouvées ; une liste vide signifie « document valide ».
     */
    public static List<String> valider(InputStream xml, InputStream xsd) throws IOException, SAXException {
        SchemaFactory fabrique = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        // Sécurité : interdire tout accès à des ressources externes (protection contre XXE).
        fabrique.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrique.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Schema schema = fabrique.newSchema(new StreamSource(xsd));

        Validator validateur = schema.newValidator();
        validateur.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        validateur.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

        List<String> erreurs = new ArrayList<>();
        validateur.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException e) {
                erreurs.add(formater(e));
            }

            @Override
            public void error(SAXParseException e) {
                erreurs.add(formater(e));
            }

            @Override
            public void fatalError(SAXParseException e) throws SAXException {
                erreurs.add(formater(e));
                throw e; // document mal formé : inutile de continuer
            }
        });

        try {
            validateur.validate(new StreamSource(xml));
        } catch (SAXParseException e) {
            // déjà enregistrée par fatalError
        }
        return erreurs;
    }

    /** Variante pratique quand le XML est déjà en mémoire. */
    public static List<String> valider(byte[] xml, InputStream xsd) throws IOException, SAXException {
        return valider(new ByteArrayInputStream(xml), xsd);
    }

    private static String formater(SAXParseException e) {
        return "ligne " + e.getLineNumber() + " : " + e.getMessage();
    }
}
