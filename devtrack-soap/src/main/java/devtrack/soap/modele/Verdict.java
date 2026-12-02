package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

/** Résultat global d'un audit. Devient une énumération XSD dans le contrat. */
@XmlType(name = "Verdict")
@XmlEnum
public enum Verdict {
    CONFORME,
    NON_CONFORME
}
