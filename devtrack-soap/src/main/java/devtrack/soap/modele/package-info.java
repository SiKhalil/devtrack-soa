/**
 * Modèle métier échangé avec les clients : ces classes sont converties en XML par JAXB.
 * L'espace de noms est fixé ici pour que le WSDL ne contienne qu'un seul schéma XSD.
 */
@XmlSchema(namespace = "http://devtrack/audit", elementFormDefault = XmlNsForm.QUALIFIED)
package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlNsForm;
import jakarta.xml.bind.annotation.XmlSchema;
