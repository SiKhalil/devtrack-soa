# DevTrack SOA

Plateforme d'audit de qualité logicielle, de gestion d'incidents et de conformité de livrables, destinée aux chefs de projet, responsables techniques et équipes de développement.

Mini-projet « Architecture SOA et services web » (LSI3, Faculté des Sciences de Sfax, 2026-2027).

> État : phases 0 à 4 terminées (squelette et base, XML/XSD/XPath, service SOAP, API REST + MySQL, interface JavaFX). Il reste le rapport PDF, la vidéo et les fiches de feedback.

Rapport PDF : [docs/rapport/Rapport-DevTrack-SOA.pdf](docs/rapport/Rapport-DevTrack-SOA.pdf) (générateur : `docs/rapport/generer_rapport.py`, nécessite `reportlab`).
Présentation : [docs/presentation/DevTrack_SOA_presentation.pptx](docs/presentation/DevTrack_SOA_presentation.pptx) · Vidéo de démonstration (2 min, sous-titrée) : [docs/video/demo-devtrack.mp4](docs/video/demo-devtrack.mp4).

## Démarrage rapide (3 terminaux)

1. Démarrer MySQL dans XAMPP et créer la base (voir plus bas).
2. `.\serveur-rest.cmd` : API REST sur Tomcat 10 (`http://localhost:8080/devtrack/api`).
3. `.\serveur-soap.cmd` : service SOAP d'audit (`http://localhost:8081/audit?wsdl`).
4. `.\client.cmd` : interface graphique JavaFX.

Ordre conseillé : base, REST, SOAP, puis client. Si un service est arrêté, l'interface l'indique clairement.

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

## API REST (phase 3)

API JAX-RS (Jersey 3) déployée sur Tomcat 10, persistance JPA/Hibernate dans MySQL, échanges en JSON. Trois entités (`projet`, `livrable`, `incident`) plus l'historique des `audit`.

Prérequis : MySQL (XAMPP) démarré et base créée avec `base-de-donnees/schema.sql`. Lancer ensuite (construit le WAR et démarre Tomcat sans modifier son installation ; Ctrl+C pour arrêter) :

```powershell
.\serveur-rest.cmd
```

Si Tomcat n'est pas dans `Downloads\apache-tomcat-10.1.62`, définir d'abord `CATALINA_HOME`. L'API est alors sur `http://localhost:8080/devtrack/api`. Connexion à la base (par défaut XAMPP : `root`, sans mot de passe) modifiable par les variables d'environnement `DEVTRACK_DB_URL`, `DEVTRACK_DB_USER`, `DEVTRACK_DB_PASSWORD`. Après avoir rejoué `schema.sql`, redémarrer Tomcat (ses connexions pointent vers l'ancienne base).

| Verbe | Adresse | Rôle | Statuts |
|---|---|---|---|
| GET | `/projets` (`?responsable=`) | lister | 200 |
| GET | `/projets/{id}` | lire | 200, 404 |
| POST | `/projets` | créer | 201 + `Location`, 400, 409 |
| PUT | `/projets/{id}` | remplacer | 200, 400, 404, 409 |
| DELETE | `/projets/{id}` | supprimer | 204, 404, 409 (projet non vide) |
| GET / POST | `/projets/{id}/livrables` | lister / déposer un livrable | 200, 201, 400, 404, 409 |
| GET / PUT / DELETE | `/livrables/{id}` | lire / remplacer / supprimer (avec ses audits) | 200, 204, 400, 404, 409 |
| GET / POST | `/livrables/{id}/audits` | historique / enregistrer un audit | 200, 201, 400, 404 |
| GET | `/audits/{id}` | lire un audit | 200, 404 |
| GET | `/incidents` (`?statut=&severite=&projetId=`) | lister avec filtres | 200, 400 |
| POST | `/incidents` | créer (`projetId` dans le corps) | 201, 400 |
| GET / PUT / DELETE | `/incidents/{id}` | lire / remplacer / supprimer | 200, 204, 400, 404 |
| PATCH | `/incidents/{id}` | modifier le statut et/ou l'assigné | 200, 400, 404 |

Toute erreur renvoie le même JSON : `{"statut", "erreur", "message", "details", "chemin"}`. Exemple de création :

```powershell
curl.exe -i -X POST -H "Content-Type: application/json" -d '{\"nom\":\"Mon projet\",\"responsable\":\"Sami\"}' http://localhost:8080/devtrack/api/projets
```

Organisation en couches : `modele` (entités JPA), `metier` (validation et règles de cohérence), `ressource` (JAX-RS, traduit HTTP en appels métier), `erreur` (exceptions et gestionnaire JSON), `persistance` (`JpaUtil`).

**Postman** : la collection [docs/postman/DevTrack.postman_collection.json](docs/postman/DevTrack.postman_collection.json) contient 27 requêtes (REST et SOAP) avec leurs tests. Dans Postman : *Import*, choisir le fichier, puis clic droit sur la collection, *Run collection* (MySQL, `serveur-rest.cmd` et `serveur-soap.cmd` doivent tourner). Les requêtes s'enchaînent (les identifiants créés sont réutilisés) et la collection supprime ce qu'elle a créé.

Les tests d'intégration (`ApiRestTest`) lancent l'API réelle sur un port libre avec une base H2 en mémoire : aucun MySQL n'est nécessaire pour `.\mvnw.cmd test`.

## Interface graphique (phase 4)

Application JavaFX qui remplace la console et consomme les deux services :

- **Projets, Livrables, Incidents** : CRUD complet via l'API REST (JSON sur HTTP). Les erreurs du serveur (validation 400, conflit 409, absence 404) sont affichées avec les messages de l'API.
- **Audit qualité** : le client envoie les métriques d'un livrable au service **SOAP** (proxy généré par `wsimport` depuis le WSDL), affiche le rapport (verdict, score, règles violées) et les règles du référentiel XML, puis enregistre le résultat dans l'historique via **REST**. C'est le client qui orchestre les deux services, qui ne se connaissent pas. Le verdict s'affiche en feu tricolore : rouge (NON CONFORME), orange (CONFORME + ALERTE : une règle non bloquante n'est pas respectée) ou vert (CONFORME sans violation).
- Les appels réseau s'exécutent hors du thread JavaFX : la fenêtre ne se fige jamais.

| | |
|---|---|
| ![Projets](docs/captures/01-projets.png) | ![Livrables](docs/captures/02-livrables.png) |
| ![Audit](docs/captures/03-audit.png) | ![Incidents](docs/captures/04-incidents.png) |

Erreur de validation renvoyée par l'API et affichée telle quelle :

![Erreur de validation](docs/captures/05-erreur-validation.png)

Adresses des services modifiables sans recompiler : propriétés `devtrack.rest.url` et `devtrack.soap.url`.

Une vidéo de démonstration sous-titrée (scénario « du rouge au vert ») est produite par `OutilVideoDemo` : il pilote la vraie fenêtre et la filme avec FFmpeg (services démarrés, base dans l'état de `schema.sql`, `ffmpeg` dans le PATH) :

```powershell
.\mvnw.cmd -pl devtrack-client test-compile exec:exec -Dexec.classpathScope=test -Dclient.mainClass=devtrack.client.OutilVideoDemo -Dcapture.dossier=C:\chemin\de\sortie
```

Les captures ci-dessus sont produites par un outil de test (`OutilCaptures`) qui pilote la vraie fenêtre contre les vrais serveurs :

```powershell
.\mvnw.cmd -pl devtrack-client test-compile exec:exec -Dexec.classpathScope=test -Dclient.mainClass=devtrack.client.OutilCaptures
```
