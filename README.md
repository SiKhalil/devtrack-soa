# DevTrack SOA

Plateforme d'audit de qualité logicielle, de gestion d'incidents et de conformité de livrables, destinée aux chefs de projet, responsables techniques et équipes de développement.

Mini-projet « Architecture SOA et services web » (LSI3, Faculté des Sciences de Sfax, 2026-2027).

> État : phases 0 (squelette, base de données), 1 (XML, XSD, XPath) et 2 (service SOAP) terminées. Le README sera complété au fil des phases.

## Architecture prévue

| Module | Rôle | Technologies |
|---|---|---|
| `devtrack-xml` | Référentiel qualité XML, schéma XSD, requêtes XPath | XML, XSD, JAXP |
| `devtrack-soap` | Service d'audit d'un livrable | Jakarta XML Web Services, JAXB |
| `devtrack-rest` | API REST (projets, livrables, incidents) | Jersey, Tomcat 10, JPA/Hibernate, MySQL |
| `devtrack-client` | Interface graphique | JavaFX |

## Prérequis

- JDK 17 ou plus (le code est compilé avec `--release 17`)
- XAMPP (MySQL/MariaDB) démarré
- Maven : fourni par le wrapper (`mvnw`), rien à installer

## Créer la base de données

Démarrer le module MySQL dans XAMPP, puis :

```powershell
& "C:\xampp\mysql\bin\mysql.exe" -u root --default-character-set=utf8mb4 -e "source base-de-donnees/schema.sql"
```

Le script supprime et recrée la base `devtrack`, avec 3 projets, 6 livrables et 6 incidents de test.

## Compiler

```powershell
.\mvnw.cmd compile
```

## Module XML (phase 1)

Fichiers de référence : [referentiel-qualite.xml](devtrack-xml/src/main/resources/referentiel-qualite.xml) (règles qualité par type de livrable) et [referentiel-qualite.xsd](devtrack-xml/src/main/resources/referentiel-qualite.xsd) (schéma de validation). Un document volontairement invalide est fourni dans `exemples/referentiel-invalide.xml`.

Lancer les tests, puis la démonstration (validation XSD et requêtes XPath) :

```powershell
.\mvnw.cmd -pl devtrack-xml test
```

```powershell
.\mvnw.cmd -pl devtrack-xml compile exec:java
```

## Service SOAP d'audit (phase 2)

Le service `ServiceAudit` (Jakarta XML Web Services + JAXB) applique les règles du référentiel XML à un livrable et renvoie un rapport (score, verdict, violations). Trois opérations : `auditerLivrable`, `listerRegles`, `listerTypesLivrable`. Les erreurs sont renvoyées sous forme de SOAP Fault typé (`AuditFault` : `TYPE_INCONNU`, `DONNEES_INVALIDES`).

Organisation en couches : `modele` (objets JAXB), `metier` (`MoteurAudit`, sans aucune notion de SOAP), `service` (contrat `ServiceAudit` et implémentation `ServiceAuditImpl`).

Installer les modules une fois, puis publier le service :

```powershell
.\mvnw.cmd install -DskipTests
```

```powershell
.\mvnw.cmd -pl devtrack-soap exec:exec
```

Le WSDL est alors consultable sur http://localhost:8081/audit?wsdl et le XSD généré sur http://localhost:8081/audit?xsd=1. Des copies versionnées sont dans [contrat/](contrat/) (`ServiceAudit.wsdl`, `ServiceAudit.xsd`) avec des requêtes SOAP prêtes à l'emploi et leurs réponses dans `contrat/exemples/`. Pour SoapUI : *New SOAP Project*, puis indiquer l'URL du WSDL ci-dessus (ou le fichier `contrat/ServiceAudit.wsdl`).

Client de démonstration (proxy généré par `wsimport` à partir du WSDL du dossier `contrat/`), service publié dans un autre terminal :

```powershell
.\mvnw.cmd -pl devtrack-client compile exec:exec
```

Si le contrat change (nouvelle opération...), republier le service et régénérer `contrat/ServiceAudit.wsdl` et `contrat/ServiceAudit.xsd` ; le WSDL doit référencer le XSD par `schemaLocation="ServiceAudit.xsd"`.

Tests (unitaires, JAXB, et intégration SOAP réelle sur un port libre) :

```powershell
.\mvnw.cmd test
```
