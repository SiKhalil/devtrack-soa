# DevTrack SOA

Plateforme d'audit de qualité logicielle, de gestion d'incidents et de conformité de livrables, destinée aux chefs de projet, responsables techniques et équipes de développement.

Mini-projet « Architecture SOA et services web » (LSI3, Faculté des Sciences de Sfax, 2026-2027).

> État : phases 0 (squelette, base de données) et 1 (XML, XSD, XPath) terminées. Le README sera complété au fil des phases.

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
