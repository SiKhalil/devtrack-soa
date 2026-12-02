-- =====================================================================
-- DevTrack SOA : script de création de la base de données + jeu de test
-- Compatible MySQL 8 et MariaDB 10.4 (XAMPP).
-- Rejouable à volonté : il supprime puis recrée toute la base.
-- =====================================================================

DROP DATABASE IF EXISTS devtrack;
CREATE DATABASE devtrack CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE devtrack;

-- ---------------------------------------------------------------------
-- PROJET : un projet suivi par un responsable
-- ---------------------------------------------------------------------
CREATE TABLE projet (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    nom            VARCHAR(100) NOT NULL,
    description    VARCHAR(500) NULL,
    responsable    VARCHAR(100) NOT NULL,
    date_creation  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_projet_nom UNIQUE (nom)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- LIVRABLE : un élément remis dans un projet, avec ses métriques qualité.
-- ON DELETE RESTRICT : on ne peut pas supprimer un projet qui a encore des
-- livrables (l'API REST répondra alors 409 Conflict).
-- ---------------------------------------------------------------------
CREATE TABLE livrable (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    projet_id              BIGINT        NOT NULL,
    nom                    VARCHAR(100)  NOT NULL,
    type                   ENUM('RELEASE', 'RAPPORT_TESTS', 'DOCUMENTATION') NOT NULL,
    version                VARCHAR(20)   NOT NULL,
    couverture_tests       DECIMAL(5, 2) NOT NULL,
    bugs_critiques         INT           NOT NULL DEFAULT 0,
    documentation_presente BOOLEAN       NOT NULL DEFAULT FALSE,
    nb_todo                INT           NOT NULL DEFAULT 0,
    date_depot             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_livrable_projet FOREIGN KEY (projet_id) REFERENCES projet (id) ON DELETE RESTRICT,
    CONSTRAINT uq_livrable UNIQUE (projet_id, nom, version),
    CONSTRAINT ck_livrable_couverture CHECK (couverture_tests BETWEEN 0 AND 100),
    CONSTRAINT ck_livrable_bugs CHECK (bugs_critiques >= 0),
    CONSTRAINT ck_livrable_todo CHECK (nb_todo >= 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- INCIDENT : un problème signalé sur un projet (et éventuellement un livrable).
-- Si le livrable disparaît, l'incident est conservé (livrable_id devient NULL).
-- ---------------------------------------------------------------------
CREATE TABLE incident (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    projet_id     BIGINT       NOT NULL,
    livrable_id   BIGINT       NULL,
    titre         VARCHAR(150) NOT NULL,
    description   VARCHAR(1000) NULL,
    severite      ENUM('MINEURE', 'MAJEURE', 'CRITIQUE') NOT NULL,
    statut        ENUM('OUVERT', 'EN_COURS', 'RESOLU') NOT NULL DEFAULT 'OUVERT',
    assigne       VARCHAR(100) NULL,
    date_creation DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_maj      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_incident_projet   FOREIGN KEY (projet_id)   REFERENCES projet (id)   ON DELETE RESTRICT,
    CONSTRAINT fk_incident_livrable FOREIGN KEY (livrable_id) REFERENCES livrable (id) ON DELETE SET NULL
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- AUDIT : historique des audits d'un livrable (résultat du service SOAP).
-- Les violations sont stockées en texte (liste d'identifiants de règles).
-- ---------------------------------------------------------------------
CREATE TABLE audit (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    livrable_id BIGINT   NOT NULL,
    score       INT      NOT NULL,
    verdict     ENUM('CONFORME', 'NON_CONFORME') NOT NULL,
    violations  TEXT     NULL,
    date_audit  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_livrable FOREIGN KEY (livrable_id) REFERENCES livrable (id) ON DELETE CASCADE,
    CONSTRAINT ck_audit_score CHECK (score BETWEEN 0 AND 100)
) ENGINE = InnoDB;

-- =====================================================================
-- JEU DE DONNÉES DE TEST
-- =====================================================================
INSERT INTO projet (nom, description, responsable) VALUES
    ('Portail Scolarité',   'Application web de gestion des inscriptions',  'Sami Ben Ali'),
    ('API Paiement',        'Service de paiement en ligne',                'Rania Trabelsi'),
    ('Application Mobile',  'Application Android pour les étudiants',      'Youssef Kammoun');

INSERT INTO livrable (projet_id, nom, type, version, couverture_tests, bugs_critiques, documentation_presente, nb_todo) VALUES
    (1, 'Release Portail',      'RELEASE',        '1.0', 82.50, 0, TRUE,  3),
    (1, 'Release Portail',      'RELEASE',        '1.1', 65.00, 1, TRUE,  12),
    (1, 'Rapport de tests',     'RAPPORT_TESTS',  '1.1', 90.00, 0, TRUE,  0),
    (2, 'Release API',          'RELEASE',        '2.0', 74.00, 2, FALSE, 25),
    (2, 'Documentation API',    'DOCUMENTATION',  '2.0', 100.00, 0, TRUE, 1),
    (3, 'Release Mobile',       'RELEASE',        '0.9', 55.00, 3, FALSE, 40);

INSERT INTO incident (projet_id, livrable_id, titre, description, severite, statut, assigne) VALUES
    (1, 2, 'Erreur 500 à l''inscription',     'Le formulaire plante quand le nom contient une apostrophe.', 'CRITIQUE', 'EN_COURS', 'Sami Ben Ali'),
    (1, 2, 'Libellé mal aligné',               'Décalage sur la page de connexion.',                          'MINEURE',  'OUVERT',   NULL),
    (2, 4, 'Double débit possible',            'Deux paiements identiques acceptés en moins d''une seconde.', 'CRITIQUE', 'OUVERT',   'Rania Trabelsi'),
    (2, 4, 'Documentation Swagger absente',    'Aucun contrat d''API publié pour la version 2.0.',            'MAJEURE',  'OUVERT',   NULL),
    (3, 6, 'Plantage au démarrage',            'Crash sur Android 12 au lancement.',                          'CRITIQUE', 'OUVERT',   'Youssef Kammoun'),
    (3, NULL, 'Mettre à jour les dépendances', 'Plusieurs bibliothèques sont obsolètes.',                      'MAJEURE',  'RESOLU',   'Youssef Kammoun');
