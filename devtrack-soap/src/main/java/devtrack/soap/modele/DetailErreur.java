package devtrack.soap.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/**
 * Contenu structuré d'un SOAP Fault : un code lisible par un programme et un détail lisible par un humain.
 * Il apparaît dans le WSDL, donc le client sait à l'avance ce qu'il peut recevoir en cas d'erreur.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "DetailErreur", propOrder = {"code", "detail"})
public class DetailErreur {

    private String code;
    private String detail;

    public DetailErreur() {
    }

    public DetailErreur(String code, String detail) {
        this.code = code;
        this.detail = detail;
    }

    public String getCode() {
        return code;
    }

    public String getDetail() {
        return detail;
    }
}
