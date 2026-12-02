# -*- coding: utf-8 -*-
"""
Génère le rapport PDF du mini-projet DevTrack SOA.

Usage (depuis la racine du dépôt) :
    python docs/rapport/generer_rapport.py
Dépendance : reportlab (pip install reportlab). Les captures viennent de docs/captures/.
"""
import os
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.graphics.shapes import Drawing, Rect, String, Line, Polygon
from reportlab.platypus import (BaseDocTemplate, CondPageBreak, Frame, HRFlowable, Image, KeepTogether,
                                NextPageTemplate, PageBreak, PageTemplate, Paragraph, Preformatted, Spacer,
                                Table, TableStyle)
from reportlab.platypus.tableofcontents import TableOfContents

RACINE = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
CAPTURES = os.path.join(RACINE, "docs", "captures")
SORTIE = os.path.join(RACINE, "docs", "rapport", "Rapport-DevTrack-SOA.pdf")

# ---------------------------------------------------------------- polices
FONTS = r"C:\Windows\Fonts"
pdfmetrics.registerFont(TTFont("Arial", os.path.join(FONTS, "arial.ttf")))
pdfmetrics.registerFont(TTFont("Arial-Bold", os.path.join(FONTS, "arialbd.ttf")))
pdfmetrics.registerFont(TTFont("Arial-Italic", os.path.join(FONTS, "ariali.ttf")))
pdfmetrics.registerFont(TTFont("Arial-BoldItalic", os.path.join(FONTS, "arialbi.ttf")))
pdfmetrics.registerFontFamily("Arial", normal="Arial", bold="Arial-Bold", italic="Arial-Italic",
                              boldItalic="Arial-BoldItalic")
pdfmetrics.registerFont(TTFont("Consolas", os.path.join(FONTS, "consola.ttf")))
pdfmetrics.registerFont(TTFont("Consolas-Bold", os.path.join(FONTS, "consolab.ttf")))

BLEU = colors.HexColor("#1f3a5f")
BLEU2 = colors.HexColor("#2b5084")
GRIS = colors.HexColor("#5b6b7c")
FOND = colors.HexColor("#f3f5f8")
BORD = colors.HexColor("#cfd8e3")
VERT = colors.HexColor("#2e7d32")
ROUGE = colors.HexColor("#c62828")

# ---------------------------------------------------------------- styles
CORPS = ParagraphStyle("Corps", fontName="Arial", fontSize=10, leading=14.2, spaceAfter=6, alignment=TA_LEFT)
H1 = ParagraphStyle("H1", fontName="Arial-Bold", fontSize=17, leading=21, textColor=BLEU, spaceBefore=10,
                    spaceAfter=6)
H2 = ParagraphStyle("H2", fontName="Arial-Bold", fontSize=12.5, leading=16, textColor=BLEU2, spaceBefore=10,
                    spaceAfter=4, keepWithNext=1)
H3 = ParagraphStyle("H3", fontName="Arial-Bold", fontSize=10.5, leading=14, textColor=BLEU, spaceBefore=6,
                    spaceAfter=2, keepWithNext=1)
PUCE = ParagraphStyle("Puce", parent=CORPS, leftIndent=16, bulletIndent=4, spaceAfter=3)
LEGENDE = ParagraphStyle("Legende", fontName="Arial-Italic", fontSize=8.5, leading=11, textColor=GRIS,
                         spaceBefore=3, spaceAfter=10)
CELLULE = ParagraphStyle("Cellule", fontName="Arial", fontSize=8.8, leading=11.2)
CELLULE_B = ParagraphStyle("CelluleB", parent=CELLULE, fontName="Arial-Bold", textColor=colors.white)
CODE = ParagraphStyle("Code", fontName="Consolas", fontSize=7.6, leading=9.6, backColor=FOND, borderColor=BORD,
                      borderWidth=0.5, borderPadding=5, spaceBefore=4, spaceAfter=10, leftIndent=4, rightIndent=4)
NOTE = ParagraphStyle("Note", parent=CORPS, backColor=colors.HexColor("#eaf1fb"), borderColor=BLEU2, borderWidth=0.6,
                      borderPadding=7, spaceBefore=12, spaceAfter=14, leftIndent=6, rightIndent=6)
TOC1 = ParagraphStyle("TOC1", fontName="Arial", fontSize=11, leading=15, leftIndent=0, spaceBefore=4,
                      spaceAfter=2)
TOC2 = ParagraphStyle("TOC2", fontName="Arial", fontSize=8.3, leading=9.6, leftIndent=16, textColor=GRIS,
                      spaceBefore=0, spaceAfter=0)


def esc(t):
    return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def p(texte, style=CORPS):
    return Paragraph(texte, style)


def h1(t):
    return [CondPageBreak(6 * cm), Paragraph(t, H1), HRFlowable(width="100%", thickness=0.8, color=BLEU,
                                                                spaceAfter=6)]


def h2(t):
    return Paragraph(t, H2)


def h3(t):
    return Paragraph(t, H3)


def puces(*lignes):
    return [Paragraph(l, PUCE, bulletText="•") for l in lignes]


def code(texte):
    return Preformatted(texte.strip("\n"), CODE)


def note(texte):
    return Paragraph(texte, NOTE)


def tableau(lignes, largeurs, zebra=True, taille_entete=True):
    data = []
    for i, ligne in enumerate(lignes):
        style = CELLULE_B if (i == 0 and taille_entete) else CELLULE
        data.append([Paragraph(str(c), style) for c in ligne])
    t = Table(data, colWidths=largeurs, repeatRows=1 if taille_entete else 0)
    st = [("VALIGN", (0, 0), (-1, -1), "TOP"),
          ("GRID", (0, 0), (-1, -1), 0.4, BORD), ("LEFTPADDING", (0, 0), (-1, -1), 5),
          ("RIGHTPADDING", (0, 0), (-1, -1), 5), ("TOPPADDING", (0, 0), (-1, -1), 3.5),
          ("BOTTOMPADDING", (0, 0), (-1, -1), 3.5)]
    if taille_entete:
        st.append(("BACKGROUND", (0, 0), (-1, 0), BLEU))
    if zebra:
        for r in range(1, len(data)):
            if r % 2 == 0:
                st.append(("BACKGROUND", (0, r), (-1, r), FOND))
    t.setStyle(TableStyle(st))
    return [t, Spacer(1, 8)]


def figure(nom, largeur_cm, legende):
    chemin = os.path.join(CAPTURES, nom)
    from reportlab.lib.utils import ImageReader
    w, h = ImageReader(chemin).getSize()
    largeur = largeur_cm * cm
    img = Image(chemin, width=largeur, height=largeur * h / w)
    img.hAlign = "CENTER"
    tbl = Table([[img]], colWidths=[largeur + 4])
    tbl.setStyle(TableStyle([("BOX", (0, 0), (-1, -1), 0.5, BORD), ("ALIGN", (0, 0), (-1, -1), "CENTER"),
                             ("TOPPADDING", (0, 0), (-1, -1), 2), ("BOTTOMPADDING", (0, 0), (-1, -1), 2)]))
    return KeepTogether([tbl, Paragraph(legende, LEGENDE)])


# ---------------------------------------------------------------- schéma d'architecture
def fleche(d, x1, y1, x2, y2, couleur=BLEU2, largeur=1.4):
    import math
    d.add(Line(x1, y1, x2, y2, strokeColor=couleur, strokeWidth=largeur))
    ang = math.atan2(y2 - y1, x2 - x1)
    t = 7
    pts = [x2, y2, x2 - t * math.cos(ang - 0.4), y2 - t * math.sin(ang - 0.4),
           x2 - t * math.cos(ang + 0.4), y2 - t * math.sin(ang + 0.4)]
    d.add(Polygon(pts, fillColor=couleur, strokeColor=couleur))


def boite(d, x, y, w, h, titre, lignes, fond, bord):
    d.add(Rect(x, y, w, h, rx=6, ry=6, fillColor=fond, strokeColor=bord, strokeWidth=1.2))
    d.add(String(x + w / 2, y + h - 17, titre, fontName="Arial-Bold", fontSize=10, fillColor=BLEU, textAnchor="middle"))
    for i, l in enumerate(lignes):
        d.add(String(x + w / 2, y + h - 31 - i * 11, l, fontName="Arial", fontSize=8, fillColor=colors.HexColor("#33475b"),
                     textAnchor="middle"))


def etiquette(d, x, y, texte, largeur):
    d.add(Rect(x - largeur / 2, y - 4, largeur, 12, fillColor=colors.white, strokeColor=None))
    d.add(String(x, y, texte, fontName="Arial-Italic", fontSize=7.8, fillColor=GRIS, textAnchor="middle"))


def schema_architecture():
    d = Drawing(480, 330)
    d.add(Rect(0, 0, 480, 330, fillColor=colors.white, strokeColor=BORD, strokeWidth=0.6))
    bleu_clair = colors.HexColor("#eaf1fb")
    vert_clair = colors.HexColor("#e8f5e9")
    orange_clair = colors.HexColor("#fff3e0")
    # Client
    boite(d, 130, 252, 220, 62, "Client JavaFX  (devtrack-client)",
          ["Interface graphique · orchestration de l'audit", "Proxy SOAP généré + client REST (JSON)"],
          bleu_clair, BLEU)
    # Services
    boite(d, 12, 128, 205, 72, "Service SOAP d'audit", ["devtrack-soap · JAX-WS + JAXB", "publié par Endpoint (port 8081)",
                                                         "contrat : WSDL + XSD"], vert_clair, VERT)
    boite(d, 263, 128, 205, 72, "API REST", ["devtrack-rest · Jersey sur Tomcat 10", "ressources JSON (port 8080)",
                                              "JPA / Hibernate"], vert_clair, VERT)
    # Données
    boite(d, 12, 20, 205, 62, "Référentiel qualité XML", ["devtrack-xml · XSD + XPath (JAXP)", "règles, seuils, poids"],
          orange_clair, colors.HexColor("#ef6c00"))
    boite(d, 263, 20, 205, 62, "Base MySQL  (XAMPP)", ["projet · livrable · incident · audit", "script schema.sql"],
          orange_clair, colors.HexColor("#ef6c00"))
    # Flèches
    fleche(d, 175, 252, 115, 200)
    fleche(d, 305, 252, 365, 200)
    etiquette(d, 124, 232, "SOAP / XML", 62)
    etiquette(d, 356, 232, "HTTP / JSON", 64)
    fleche(d, 115, 128, 115, 82)
    fleche(d, 365, 128, 365, 82)
    etiquette(d, 115, 104, "lit les règles (XPath)", 104)
    etiquette(d, 365, 104, "SQL via JDBC", 70)
    d.add(String(240, 8, "Les deux services ne s'appellent jamais : c'est le client qui les enchaîne.",
                 fontName="Arial-Italic", fontSize=8, fillColor=GRIS, textAnchor="middle"))
    return d


# ---------------------------------------------------------------- gabarit de document
class Rapport(BaseDocTemplate):
    def afterFlowable(self, f):
        # Sommaire limité aux sections principales (H1) : un sommaire à deux niveaux dépasserait une page.
        if isinstance(f, Paragraph) and f.style.name == "H1":
            self.notify("TOCEntry", (0, f.getPlainText(), self.page))


def pied(canvas, doc):
    canvas.saveState()
    canvas.setFont("Arial", 8)
    canvas.setFillColor(GRIS)
    canvas.drawString(2 * cm, 1.2 * cm, "DevTrack SOA - Rapport de mini-projet - Architecture SOA et services web (LSI3)")
    canvas.drawRightString(A4[0] - 2 * cm, 1.2 * cm, "Page %d" % doc.page)
    canvas.setStrokeColor(BORD)
    canvas.line(2 * cm, 1.6 * cm, A4[0] - 2 * cm, 1.6 * cm)
    canvas.restoreState()


def couverture(canvas, doc):
    canvas.saveState()
    canvas.setFillColor(BLEU)
    canvas.rect(0, A4[1] - 9.5 * cm, A4[0], 9.5 * cm, stroke=0, fill=1)
    canvas.restoreState()


# ---------------------------------------------------------------- contenu
def contenu():
    s = []

    # ===== page de garde =====
    s.append(Spacer(1, 2.4 * cm))
    s.append(p("<font color='white' size='30'><b>DevTrack SOA</b></font>", ParagraphStyle("t", leading=36)))
    s.append(p("<font color='#b8c7dc' size='13'>Plateforme d'audit de qualité logicielle, de gestion d'incidents<br/>"
               "et de conformité de livrables</font>", ParagraphStyle("st", leading=18)))
    s.append(Spacer(1, 6.4 * cm))
    s.append(p("<font size='15' color='#1f3a5f'><b>Rapport de mini-projet</b></font>", ParagraphStyle("a", leading=20)))
    s.append(p("Conception et réalisation d'une application orientée services (XML, SOAP, REST)",
               ParagraphStyle("b", fontName="Arial", fontSize=11.5, leading=16, spaceAfter=18)))
    s.extend(tableau([
        ["Matière", "Architecture SOA et services web"],
        ["Filière", "LSI3 - Faculté des Sciences de Sfax - Année universitaire 2026-2027"],
        ["Enseignants", "Corinne Amel ZAYANI, Hela HAKIM, Nader BENHMED"],
        ["Binôme", "Fattoum Mohamed Khalil et Ameni Sammoudi"],
        ["Dépôt du code", "https://github.com/SiKhalil/devtrack-soa"],
        ["Date", "Décembre 2026"],
    ], [3.4 * cm, 13.6 * cm], zebra=False, taille_entete=False))
    s.append(NextPageTemplate("normal"))
    s.append(PageBreak())

    # ===== sommaire =====
    s.append(p("Sommaire", ParagraphStyle("TitreSommaire", parent=H1)))  # style distinct : absent du sommaire
    s.append(HRFlowable(width="100%", thickness=0.8, color=BLEU, spaceAfter=10))
    toc = TableOfContents()
    toc.levelStyles = [TOC1, TOC2]
    s.append(toc)
    s.append(PageBreak())

    # ===== 1. Sujet =====
    s.extend(h1("1. Présentation du sujet"))
    s.append(h2("1.1 Le problème traité"))
    s.append(p("Dans une équipe de développement, décider qu'un livrable (une release, un rapport de tests, la "
               "documentation) est <b>conforme</b> repose souvent sur des vérifications manuelles et sur des règles "
               "qui ne sont écrites nulle part : « la couverture de tests doit être suffisante », « pas de bug "
               "critique ouvert ». Les incidents, eux, sont dispersés (messages, courriels, tableurs) sans lien "
               "avec le livrable concerné. Il en résulte des décisions de livraison peu fiables et impossibles à "
               "retracer."))
    s.append(p("<b>DevTrack SOA</b> répond à ce problème en centralisant trois choses : les <b>règles qualité</b> "
               "(écrites dans un référentiel XML), l'<b>audit automatique</b> des livrables selon ces règles, et le "
               "<b>suivi des incidents</b> rattachés aux projets et aux livrables."))
    s.append(h2("1.2 Utilisateurs concernés"))
    s.extend(tableau([
        ["Utilisateur", "Ce qu'il fait avec DevTrack"],
        ["Chef de projet", "Suit ses projets, lance l'audit d'un livrable avant la livraison, consulte le verdict "
                           "(conforme ou non), le score et l'historique des audits."],
        ["Responsable technique", "Définit et fait évoluer les règles qualité en modifiant le référentiel XML, sans "
                                  "toucher au code. Surveille les incidents critiques."],
        ["Équipe de développement", "Dépose les livrables et leurs métriques, déclare et traite les incidents "
                                    "(prise en charge, résolution)."],
    ], [4.2 * cm, 12.8 * cm]))
    s.append(h2("1.3 Ce qui distingue ce sujet"))
    s.extend(puces(
        "<b>Les règles sont des données, pas du code.</b> Un référentiel XML, validé par un schéma XSD, décrit les "
        "règles de chaque type de livrable (seuils, poids, sévérité, caractère bloquant). Changer « 70 % de "
        "couverture » en « 75 % » ne demande aucune recompilation.",
        "<b>Une vraie logique métier</b> et non un simple CRUD : un score pondéré, des règles « éliminatoires » "
        "(bloquantes) et un verdict qui combine les deux.",
        "<b>Un lien entre qualité et incidents</b> : un incident peut être rattaché au livrable qu'il concerne, et "
        "chaque audit est conservé dans un historique.",
        "<b>Chaque style de service est choisi pour une raison</b> : SOAP pour l'opération d'audit (contrat formel), "
        "REST pour la gestion des données (ressources simples). Les deux sont réellement utilisés ensemble par "
        "l'interface graphique."))
    s.append(h2("1.4 Périmètre"))
    s.append(p("Le projet couvre trois entités métier (projet, livrable, incident) et l'historique des audits, avec "
               "une interface graphique. Ne sont <b>pas</b> traités : l'authentification des utilisateurs, la "
               "notification par courriel et la sécurisation des échanges (HTTPS). Ces points sont repris en "
               "section 10 comme perspectives."))

    # ===== 2. Architecture =====
    s.extend(h1("2. Architecture de la solution"))
    s.append(h2("2.1 Vue d'ensemble"))
    s.append(schema_architecture())
    s.append(p("Figure 1 - Architecture logicielle de DevTrack SOA : un client, deux services indépendants, deux "
               "sources de données.", LEGENDE))
    s.append(p("L'application est un projet Maven de quatre modules. Chaque module a un rôle précis et les services "
               "ne partagent <b>aucune classe</b> : ils ne communiquent que par leur contrat (WSDL pour SOAP, JSON "
               "pour REST)."))
    s.extend(tableau([
        ["Module", "Rôle", "Technologies"],
        ["devtrack-xml", "Référentiel qualité : document XML, schéma XSD, validation, requêtes XPath",
         "XML, XSD, XPath, JAXP"],
        ["devtrack-soap", "Service d'audit d'un livrable, exposé en SOAP", "Jakarta XML Web Services, JAXB"],
        ["devtrack-rest", "API REST de gestion des projets, livrables, incidents et audits, avec persistance",
         "Jersey (JAX-RS), Tomcat 10, JPA/Hibernate, MySQL"],
        ["devtrack-client", "Interface graphique ; consomme le SOAP (proxy généré) et le REST (JSON)", "JavaFX, Jackson"],
    ], [3.3 * cm, 9 * cm, 4.7 * cm]))

    s.append(h2("2.2 Répartition en services et justification"))
    s.append(p("La question centrale d'une architecture orientée services est : <i>quel style pour quel service ?</i> "
               "Nous avons séparé deux besoins de nature différente."))
    s.extend(tableau([
        ["Service", "Style", "Pourquoi ce choix"],
        ["Audit d'un livrable<br/>(calcul du score et du verdict)", "<b>SOAP</b>",
         "C'est une <b>opération métier</b> et non une ressource. Elle bénéficie d'un <b>contrat formel</b> (WSDL + "
         "XSD) qui fixe les types échangés, d'<b>erreurs typées</b> (SOAP Fault déclaré dans le contrat) et d'un "
         "<b>proxy généré</b> automatiquement. Un outil externe (une chaîne d'intégration continue par exemple) peut "
         "l'appeler sans connaître notre code."],
        ["Gestion des projets, livrables, incidents, audits", "<b>REST</b>",
         "Ce sont des <b>ressources</b> que l'on crée, lit, modifie et supprime. REST s'y prête naturellement : URI "
         "qui nomment les ressources, verbes HTTP, codes de statut, JSON léger. Pas besoin d'un contrat lourd, et "
         "l'API se teste facilement (curl, Postman, navigateur)."],
    ], [3.6 * cm, 1.9 * cm, 11.5 * cm]))

    s.append(h2("2.3 Séparation des couches"))
    s.append(p("Dans chaque module, le code est séparé en couches qui ne se connaissent que dans un seul sens "
               "(la couche haute appelle la couche basse) :"))
    s.extend(tableau([
        ["Couche", "Service SOAP", "API REST", "Rôle"],
        ["Modèle", "<font name='Consolas'>soap.modele</font> : objets JAXB, faute SOAP",
         "<font name='Consolas'>rest.modele</font> : entités JPA", "Les données manipulées et leur correspondance "
                                                                  "XML ou base de données."],
        ["Métier", "<font name='Consolas'>MoteurAudit</font> (calcul du score, règles bloquantes)",
         "<font name='Consolas'>ProjetService</font>, <font name='Consolas'>LivrableService</font>, "
         "<font name='Consolas'>IncidentService</font>... (validation, cohérence)",
         "Les règles de gestion. Aucune notion de SOAP, de HTTP ou d'interface."],
        ["Service", "<font name='Consolas'>ServiceAudit</font> (contrat) et <font name='Consolas'>ServiceAuditImpl</font>",
         "<font name='Consolas'>ProjetRessource</font>, <font name='Consolas'>LivrableRessource</font>... (JAX-RS)",
         "Traduit le protocole (SOAP ou HTTP) en appels au métier. Ne contient aucune règle."],
    ], [2.0 * cm, 4.9 * cm, 5.4 * cm, 4.7 * cm]))
    s.append(p("Cette séparation a un bénéfice concret : le moteur d'audit se teste sans démarrer de serveur "
               "(tests unitaires), et le service se teste ensuite seul avec une vraie publication SOAP."))

    s.append(h2("2.4 Interopérabilité"))
    s.extend(puces(
        "Le client n'a <b>aucune dépendance</b> vers les modules serveur : il n'utilise que le WSDL (pour générer son "
        "proxy) et le JSON de l'API. Un client écrit dans un autre langage pourrait s'y substituer.",
        "Le service SOAP et l'API REST tournent dans des <b>processus séparés</b>, sur des ports différents (8081 et "
        "8080), et leurs adresses sont configurables dans le client (propriétés <font name='Consolas'>devtrack.soap.url"
        "</font> et <font name='Consolas'>devtrack.rest.url</font>).",
        "L'API REST et le service SOAP ont été appelés avec un outil tiers (curl), et le service SOAP aussi avec le "
        "client à proxy généré, qui ne partage aucune classe avec le serveur : les deux services sont donc "
        "consommables par autre chose que notre interface."))

    s.append(h2("2.5 L'orchestration de l'audit"))
    s.append(p("Lancer un audit enchaîne les deux services. C'est le <b>client</b> qui orchestre "
               "(classe <font name='Consolas'>OrchestrateurAudit</font>) :"))
    s.extend(tableau([
        ["Étape", "Appel", "Détail"],
        ["1", "REST : lire le livrable", "Les métriques (couverture, bugs critiques, TODO, documentation) viennent de la base."],
        ["2", "SOAP : <font name='Consolas'>auditerLivrable</font>", "Le service applique le référentiel XML et renvoie le rapport."],
        ["3", "REST : enregistrer l'audit", "Le résultat est conservé dans l'historique (table <font name='Consolas'>audit</font>)."],
    ], [1.5 * cm, 5 * cm, 10.5 * cm]))
    s.append(note("<b>Choix assumé.</b> Une alternative aurait été de faire appeler l'API REST par le service SOAP "
                  "(composition côté serveur). Nous avons préféré l'orchestration côté client : les deux services "
                  "restent indépendants (pas de couplage, pas de panne en cascade) et chacun est testable seul. "
                  "Si l'enregistrement échoue après un audit réussi, le client affiche quand même le rapport avec un "
                  "avertissement."))

    # ===== 3. Choix technologiques =====
    s.extend(h1("3. Choix technologiques"))
    s.extend(tableau([
        ["Domaine", "Choix", "Justification"],
        ["Langage et construction", "Java 17 (compilé avec <font name='Consolas'>--release 17</font>), Maven avec "
                                    "Maven Wrapper", "Version conseillée par l'énoncé ; le Wrapper rend le build "
                                                     "reproductible sans installer Maven."],
        ["XML", "JAXP (intégré au JDK) : validation XSD et XPath", "Aucune dépendance externe ; API standard vue en cours."],
        ["SOAP", "Jakarta XML Web Services (implémentation de référence 4.0.3) et JAXB 4.0.5",
         "Annotations <font name='Consolas'>@WebService</font>, publication par <font name='Consolas'>Endpoint</font>, "
         "WSDL généré automatiquement, proxy par <font name='Consolas'>wsimport</font>."],
        ["REST", "JAX-RS avec Jersey 3.1, serveur Tomcat 10.1, JSON par Jackson",
         "Standard Jakarta EE 10 ; Tomcat 10 est la version compatible avec les paquets <font name='Consolas'>jakarta.*"
         "</font>."],
        ["Persistance", "JPA avec Hibernate 6.6, pilote MySQL Connector/J",
         "Mapping objet-relationnel standard : le code manipule des objets, pas du SQL écrit à la main."],
        ["Base de données", "<b>MySQL</b> (fourni par XAMPP ; MariaDB 10.4, compatible)",
         "Les données sont <b>relationnelles</b> (un projet a des livrables et des incidents) et exigent des "
         "contraintes d'intégrité (clés étrangères, unicité, <font name='Consolas'>CHECK</font>) : une base "
         "relationnelle les garantit, ce qu'un NoSQL ferait moins naturellement."],
        ["Interface", "<b>JavaFX 21</b>", "Application de bureau riche, même langage que les services (le proxy SOAP "
                                          "généré est directement utilisable), sans serveur web supplémentaire."],
        ["Tests", "JUnit 5, base H2 en mémoire pour les tests de l'API",
         "Les tests d'intégration de l'API tournent sans MySQL installé."],
        ["Versionnement", "Git et GitHub", "Historique des phases et dépôt demandé comme livrable."],
    ], [3.0 * cm, 5.4 * cm, 8.6 * cm]))

    # ===== 4. XML =====
    s.extend(h1("4. XML, XSD et XPath"))
    s.append(h2("4.1 Le document XML : le référentiel qualité"))
    s.append(p("Le fichier <font name='Consolas'>referentiel-qualite.xml</font> modélise les données de notre "
               "domaine : pour chaque type de livrable, la liste des règles à respecter. Il contient 3 types et 8 "
               "règles. Extrait :"))
    s.append(code("""
<referentiel version="1.0" dateMiseAJour="2026-12-02" ...>
  <typeLivrable code="RELEASE" seuilConformite="70">
    <regle id="R01" metrique="couvertureTests" operateur="MIN" seuil="70" poids="30"
           severite="MAJEURE" bloquante="true">
      <message>La couverture de tests d'une release doit atteindre au moins 70 %.</message>
    </regle>
    <regle id="R02" metrique="bugsCritiques" operateur="MAX" seuil="0" poids="20"
           severite="CRITIQUE" bloquante="true">
      <message>Une release ne doit contenir aucun bug critique ouvert.</message>
    </regle>
    ...
  </typeLivrable>
  ...
</referentiel>"""))
    s.append(p("Une règle se lit « <i>métrique OPÉRATEUR seuil</i> » : par exemple « couvertureTests MIN 70 » "
               "signifie que la couverture doit valoir au moins 70. Les opérateurs sont MIN, MAX et EGAL."))

    s.append(h2("4.2 Le schéma XSD : structure et valeurs"))
    s.append(p("Le schéma <font name='Consolas'>referentiel-qualite.xsd</font> contrôle à la fois la <b>structure</b> "
               "(quels éléments, dans quel ordre, combien) et les <b>valeurs</b> (types et restrictions) :"))
    s.extend(tableau([
        ["Contrainte XSD", "Exemple dans le schéma"],
        ["Énumérations (<font name='Consolas'>xs:enumeration</font>)",
         "Type de livrable (RELEASE, RAPPORT_TESTS, DOCUMENTATION), métrique, opérateur, sévérité."],
        ["Motif (<font name='Consolas'>xs:pattern</font>)", "Identifiant de règle : <font name='Consolas'>R[0-9]{2}</font> (R01, R02...)."],
        ["Bornes (<font name='Consolas'>minInclusive / maxInclusive</font>)",
         "Seuil de conformité entre 0 et 100 ; poids d'une règle entre 1 et 100."],
        ["Longueurs (<font name='Consolas'>minLength / maxLength</font>)", "Message d'une règle : de 5 à 200 caractères."],
        ["Types prédéfinis", "<font name='Consolas'>xs:date</font> (date de mise à jour), <font name='Consolas'>xs:boolean</font> "
                             "(règle bloquante), <font name='Consolas'>xs:decimal</font> (seuil)."],
        ["Cardinalités (<font name='Consolas'>minOccurs / maxOccurs</font>)", "Au moins une règle par type ; entre 1 et 3 types."],
        ["Unicité (<font name='Consolas'>xs:unique</font>)", "Pas deux types avec le même code, pas deux règles avec le même identifiant."],
    ], [6.4 * cm, 10.6 * cm]))

    s.append(h2("4.3 Validation avec JAXP"))
    s.append(p("La classe <font name='Consolas'>ValidateurXsd</font> valide un document avec JAXP et renvoie la liste "
               "de toutes les erreurs trouvées. Distinction importante : un document peut être <b>bien formé</b> "
               "(syntaxe XML correcte) sans être <b>valide</b> (conforme au schéma). Résultat de la démonstration "
               "(<font name='Consolas'>DemoXml</font>) :"))
    s.append(code("""
referentiel-qualite.xml : VALIDE
exemples/referentiel-invalide.xml : INVALIDE (12 erreur(s))
  - ligne 4 : cvc-maxInclusive-valid: Value '150' is not facet-valid with respect to maxInclusive '100'...
  - ligne 5 : cvc-pattern-valid: Value 'R1' is not facet-valid with respect to pattern 'R[0-9]{2}'...
  - ligne 5 : cvc-enumeration-valid: Value 'vitesse' is not facet-valid with respect to enumeration...
  - ligne 5 : cvc-minInclusive-valid: Value '0' is not facet-valid with respect to minInclusive '1'...
  - ligne 6 : cvc-minLength-valid: Value 'Ok' with length = '2' is not facet-valid ... minLength '5'..."""))
    s.append(p("Le document invalide (fourni dans <font name='Consolas'>exemples/</font>) cumule volontairement "
               "plusieurs défauts : seuil de 150, identifiant « R1 », métrique inconnue, poids nul, message trop court."))

    s.append(h2("4.4 Requêtes XPath"))
    s.append(p("La classe <font name='Consolas'>ReferentielQualite</font> interroge le document par six requêtes XPath :"))
    s.extend(tableau([
        ["Requête XPath", "Objectif"],
        ["<font name='Consolas'>/referentiel/typeLivrable/@code</font>", "Lister les types de livrable disponibles."],
        ["<font name='Consolas'>count(/referentiel/typeLivrable[@code=$valeur]) &gt; 0</font>", "Savoir si un type existe."],
        ["<font name='Consolas'>/referentiel/typeLivrable[@code=$valeur]/@seuilConformite</font>", "Lire le seuil de conformité d'un type."],
        ["<font name='Consolas'>/referentiel/typeLivrable[@code=$valeur]/regle</font>", "Lire toutes les règles d'un type."],
        ["<font name='Consolas'>.../regle[@bloquante='true' or @bloquante='1']</font>", "Sélectionner les règles bloquantes (prédicat)."],
        ["<font name='Consolas'>sum(/referentiel/typeLivrable[@code=$valeur]/regle/@poids)</font>", "Calculer le poids total d'un type (fonction)."],
    ], [9.4 * cm, 7.6 * cm]))
    s.append(note("<b>Sécurité : l'injection XPath.</b> Les valeurs venant de l'extérieur (le code du type envoyé par "
                  "un client SOAP) sont passées comme <b>variable XPath</b> (<font name='Consolas'>$valeur</font>) et "
                  "jamais concaténées dans la requête, comme on utilise des requêtes préparées en SQL. Un test envoie "
                  "<font name='Consolas'>RELEASE' or '1'='1</font> : aucune règle n'est renvoyée. Le parseur interdit "
                  "aussi les DOCTYPE et l'accès aux ressources externes (protection contre XXE)."))

    # ===== 5. SOAP =====
    s.extend(h1("5. Le service SOAP d'audit"))
    s.append(h2("5.1 Le contrat"))
    s.append(p("Le service <font name='Consolas'>ServiceAudit</font> (espace de noms "
               "<font name='Consolas'>http://devtrack/audit</font>) expose trois opérations :"))
    s.extend(tableau([
        ["Opération", "Entrée", "Sortie", "Erreurs possibles"],
        ["<font name='Consolas'>auditerLivrable</font>", "<font name='Consolas'>LivrableAAuditer</font> (nom, type, version, couverture, bugs critiques, documentation, TODO)",
         "<font name='Consolas'>RapportAudit</font> (score, seuil, verdict, liste de violations, date)", "<font name='Consolas'>AuditFault</font>"],
        ["<font name='Consolas'>listerRegles</font>", "type de livrable", "liste de <font name='Consolas'>RegleInfo</font>", "<font name='Consolas'>AuditFault</font>"],
        ["<font name='Consolas'>listerTypesLivrable</font>", "(aucune)", "liste des codes de type", "(aucune)"],
    ], [4.2 * cm, 5.2 * cm, 4.8 * cm, 2.8 * cm]))
    s.append(p("<b>SOAP Fault typé.</b> L'exception métier <font name='Consolas'>AuditException</font> est annotée "
               "<font name='Consolas'>@WebFault</font> : elle apparaît dans le WSDL et transporte un détail structuré "
               "(<font name='Consolas'>DetailErreur</font> : un code lisible par un programme, un texte lisible par "
               "un humain). Deux codes existent : <font name='Consolas'>TYPE_INCONNU</font> et "
               "<font name='Consolas'>DONNEES_INVALIDES</font> (couverture hors de 0-100, nombres négatifs, nom vide)."))

    s.append(h2("5.2 La règle de calcul de l'audit"))
    s.append(p("Le moteur (<font name='Consolas'>MoteurAudit</font>) applique les règles du référentiel :"))
    s.extend(puces(
        "<b>Score</b> = somme des poids des règles respectées / somme des poids de toutes les règles, en pourcentage.",
        "<b>Verdict</b> = CONFORME si <u>aucune règle bloquante n'est violée</u> <b>et</b> si le score atteint le seuil "
        "de conformité du type de livrable."))
    s.append(p("Exemples (type RELEASE, seuil 70) :"))
    s.extend(tableau([
        ["Livrable", "Règles violées", "Score", "Verdict", "Explication"],
        ["Release Portail 1.0 (couverture 82,5 %, 0 bug, doc, 3 TODO)", "aucune", "100", "<font color='#2e7d32'><b>CONFORME</b></font>", "Tout est respecté."],
        ["Release Portail 1.1 (couverture 65 %, 1 bug, doc, 12 TODO)", "R01, R02", "50", "<font color='#c62828'><b>NON CONFORME</b></font>",
         "Deux règles bloquantes violées ; score sous le seuil."],
        ["Release (couverture 90 %, <b>1 bug</b>, doc, 0 TODO)", "R02", "80", "<font color='#c62828'><b>NON CONFORME</b></font>",
         "Le score (80) dépasse le seuil (70) mais R02 est <b>bloquante</b> : elle est éliminatoire."],
        ["Release (couverture 90 %, 0 bug, doc, <b>50 TODO</b>)", "R04", "75", "<font color='#2e7d32'><b>CONFORME</b></font>",
         "R04 n'est pas bloquante et le score (75) suffit."],
    ], [5.0 * cm, 2.2 * cm, 1.3 * cm, 2.6 * cm, 5.9 * cm]))
    s.append(p("Ces quatre cas sont vérifiés par des tests automatisés (section 8)."))

    s.append(h2("5.3 Le cycle de vie d'un service web"))
    s.append(p("Voici les étapes du cycle de vie, avec l'endroit où chacune est illustrée dans le projet :"))
    s.extend(tableau([
        ["Étape", "Mise en œuvre dans DevTrack", "Où le voir"],
        ["1. Exposition par annotations",
         "<font name='Consolas'>@WebService</font> sur l'interface et sur la classe, <font name='Consolas'>@WebMethod"
         "</font>, <font name='Consolas'>@WebParam</font>, <font name='Consolas'>@WebResult</font>, "
         "<font name='Consolas'>@SOAPBinding</font> (document/literal/wrapped), <font name='Consolas'>@WebFault</font>.",
         "<font name='Consolas'>ServiceAudit.java</font>, <font name='Consolas'>ServiceAuditImpl.java</font>"],
        ["2. Publication", "<font name='Consolas'>Endpoint.publish(\"http://localhost:8081/audit\", ...)</font> démarre un "
                           "serveur HTTP et écoute les requêtes SOAP.", "<font name='Consolas'>PublicateurAudit.java</font>"],
        ["3. Contrat WSDL et XSD", "Générés automatiquement par JAX-WS à partir des annotations : "
                                   "<font name='Consolas'>?wsdl</font> et <font name='Consolas'>?xsd=1</font>. "
                                   "Copies versionnées dans le dépôt.", "<font name='Consolas'>contrat/ServiceAudit.wsdl</font>, "
                                                                        "<font name='Consolas'>ServiceAudit.xsd</font>"],
        ["4. Génération du proxy", "<font name='Consolas'>wsimport</font> (plugin Maven <font name='Consolas'>jaxws-maven-plugin</font>) "
                                   "produit 17 classes Java à partir du WSDL, sans aucun code partagé avec le serveur.",
         "<font name='Consolas'>devtrack-client/pom.xml</font>, paquet <font name='Consolas'>devtrack.client.soap</font>"],
        ["5. Consommation", "Le client appelle des méthodes Java ordinaires ; le proxy fabrique et décode les messages SOAP.",
         "<font name='Consolas'>ServiceAuditClient</font>, <font name='Consolas'>ClientAuditConsole</font>"],
        ["6. Test et erreurs", "Requêtes SOAP brutes (curl, importables dans SoapUI), client JAX-WS, SOAP Fault.",
         "<font name='Consolas'>contrat/exemples/</font>, <font name='Consolas'>ServiceAuditSoapTest</font>"],
    ], [3.3 * cm, 8.4 * cm, 5.3 * cm]))

    s.append(h2("5.4 Messages échangés (exemples réels)"))
    s.append(p("Requête envoyée au service (fichier <font name='Consolas'>auditer-non-conforme.xml</font>) :"))
    s.append(code("""
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:aud="http://devtrack/audit">
  <soapenv:Body>
    <aud:auditerLivrable>
      <livrable>
        <aud:nom>Release Portail</aud:nom>          <aud:type>RELEASE</aud:type>
        <aud:version>1.1</aud:version>              <aud:couvertureTests>65</aud:couvertureTests>
        <aud:bugsCritiques>1</aud:bugsCritiques>    <aud:documentationPresente>true</aud:documentationPresente>
        <aud:nbTodo>12</aud:nbTodo>
      </livrable>
    </aud:auditerLivrable>
  </soapenv:Body>
</soapenv:Envelope>"""))
    s.append(p("Réponse reçue (HTTP 200), mise en forme pour la lisibilité :"))
    s.append(code("""
<ns2:auditerLivrableResponse xmlns:ns2="http://devtrack/audit">
  <rapport>
    <ns2:nomLivrable>Release Portail</ns2:nomLivrable>   <ns2:typeLivrable>RELEASE</ns2:typeLivrable>
    <ns2:score>50</ns2:score>                            <ns2:seuilConformite>70</ns2:seuilConformite>
    <ns2:verdict>NON_CONFORME</ns2:verdict>
    <ns2:violations>
      <ns2:violation>
        <ns2:regleId>R01</ns2:regleId>        <ns2:metrique>couvertureTests</ns2:metrique>
        <ns2:operateur>MIN</ns2:operateur>    <ns2:seuil>70.0</ns2:seuil>
        <ns2:valeurMesuree>65.0</ns2:valeurMesuree>
        <ns2:severite>MAJEURE</ns2:severite>  <ns2:bloquante>true</ns2:bloquante>
        <ns2:message>La couverture de tests d'une release doit atteindre au moins 70 %.</ns2:message>
      </ns2:violation>
      ... (R02 : bugsCritiques, mesuré 1.0, CRITIQUE)
    </ns2:violations>
    <ns2:dateAudit>2026-12-02T02:35:16+01:00</ns2:dateAudit>
  </rapport>
</ns2:auditerLivrableResponse>"""))
    s.append(p("Avec un type inexistant (<font name='Consolas'>PROTOTYPE</font>), le service répond en HTTP 500 par un "
               "<b>SOAP Fault</b> dont le détail est structuré :"))
    s.append(code("""
<S:Fault>
  <faultcode>S:Server</faultcode>
  <faultstring>Type de livrable inconnu : PROTOTYPE</faultstring>
  <detail>
    <ns2:AuditFault xmlns:ns2="http://devtrack/audit">
      <ns2:code>TYPE_INCONNU</ns2:code>
      <ns2:detail>Le type 'PROTOTYPE' n'existe pas dans le référentiel.</ns2:detail>
    </ns2:AuditFault>
  </detail>
</S:Fault>"""))
    s.append(p("Côté client Java, ce Fault est reconstruit en exception typée : "
               "<font name='Consolas'>catch (AuditException e) { e.getFaultInfo().getCode(); }</font>. Le client de "
               "démonstration affiche : <font name='Consolas'>SOAP Fault reçu -> code=TYPE_INCONNU | message=Type de "
               "livrable inconnu : PROTOTYPE</font>."))

    s.append(h2("5.5 Le rôle de JAXB"))
    s.append(p("JAXB convertit les <b>objets métier</b> en XML et inversement. Les classes du paquet "
               "<font name='Consolas'>soap.modele</font> sont annotées (<font name='Consolas'>@XmlType</font>, "
               "<font name='Consolas'>@XmlAccessorType(FIELD)</font>, <font name='Consolas'>@XmlRootElement</font>, "
               "<font name='Consolas'>@XmlElementWrapper</font>, <font name='Consolas'>@XmlEnum</font> pour le "
               "verdict) et un <font name='Consolas'>package-info</font> fixe l'espace de noms. JAX-WS s'appuie sur "
               "JAXB pour chaque message : c'est lui qui transforme <font name='Consolas'>LivrableAAuditer</font> en "
               "XML à l'envoi et le <font name='Consolas'>RapportAudit</font> reçu en objet Java. Un test isole JAXB "
               "(sans SOAP) : objet, XML, puis objet à nouveau identique."))

    # ===== 6. REST =====
    s.extend(h1("6. L'API REST et la persistance"))
    s.append(h2("6.1 Modèle de données"))
    s.append(p("La base <font name='Consolas'>devtrack</font> est créée par le script "
               "<font name='Consolas'>base-de-donnees/schema.sql</font> (qui insère aussi un jeu de test : "
               "3 projets, 6 livrables, 6 incidents). Les règles d'intégrité sont dans la base elle-même :"))
    s.extend(tableau([
        ["Table", "Contenu", "Contraintes notables"],
        ["projet", "nom, description, responsable, date de création", "nom unique"],
        ["livrable", "projet, nom, type, version, couverture, bugs critiques, documentation, TODO",
         "clé étrangère <font name='Consolas'>RESTRICT</font> vers projet ; unicité (projet, nom, version) ; "
         "<font name='Consolas'>CHECK</font> : couverture entre 0 et 100, compteurs positifs"],
        ["incident", "projet, livrable (facultatif), titre, sévérité, statut, assigné, dates",
         "clé étrangère vers projet <font name='Consolas'>RESTRICT</font> ; vers livrable <font name='Consolas'>SET NULL</font>"],
        ["audit", "livrable, score, verdict, règles violées, date", "clé étrangère vers livrable <font name='Consolas'>CASCADE</font> ; "
                                                                    "<font name='Consolas'>CHECK</font> score entre 0 et 100"],
    ], [2.2 * cm, 6.2 * cm, 8.6 * cm]))

    s.append(h2("6.2 Les endpoints"))
    s.append(p("Adresse de base : <font name='Consolas'>http://localhost:8080/devtrack/api</font>. Les URI désignent "
               "des <b>ressources</b> (des noms, au pluriel), le <b>verbe HTTP</b> exprime l'action."))
    s.extend(tableau([
        ["Verbe", "Adresse", "Rôle", "Statuts"],
        ["GET", "/projets (?responsable=)", "Lister", "200"],
        ["GET", "/projets/{id}", "Lire", "200, 404"],
        ["POST", "/projets", "Créer", "201 + Location, 400, 409"],
        ["PUT", "/projets/{id}", "Remplacer", "200, 400, 404, 409"],
        ["DELETE", "/projets/{id}", "Supprimer", "204, 404, 409"],
        ["GET, POST", "/projets/{id}/livrables", "Lister, déposer un livrable", "200, 201, 400, 404, 409"],
        ["GET, PUT, DELETE", "/livrables/{id}", "Lire, remplacer, supprimer", "200, 204, 400, 404, 409"],
        ["GET, POST", "/livrables/{id}/audits", "Historique, enregistrer un audit", "200, 201, 400, 404"],
        ["GET", "/audits/{id}", "Lire un audit", "200, 404"],
        ["GET", "/incidents (?statut= &amp;severite= &amp;projetId=)", "Lister avec filtres", "200, 400"],
        ["POST", "/incidents", "Créer (projetId dans le corps)", "201, 400"],
        ["GET, PUT, DELETE", "/incidents/{id}", "Lire, remplacer, supprimer", "200, 204, 400, 404"],
        ["<b>PATCH</b>", "/incidents/{id}", "Modifier le statut et/ou l'assigné seulement", "200, 400, 404"],
    ], [2.9 * cm, 5.6 * cm, 5.0 * cm, 3.5 * cm]))

    s.append(h2("6.3 Bonnes pratiques REST appliquées"))
    s.extend(puces(
        "<b>PUT</b> remplace entièrement la ressource ; <b>PATCH</b> en modifie une partie (le changement de statut "
        "d'un incident n'envoie que le statut).",
        "<b>201 Created</b> avec un en-tête <font name='Consolas'>Location</font> vers la ressource créée ; "
        "<b>204 No Content</b> pour une suppression réussie ; chaque erreur a le code qui lui correspond.",
        "L'URI d'un <b>Location</b> désigne une ressource qui existe réellement : l'adresse renvoyée après "
        "l'enregistrement d'un audit (<font name='Consolas'>/audits/{id}</font>) a été vérifiée en l'appelant.",
        "Les <b>filtres</b> sont des paramètres de requête, pas des URI distinctes. Les dates sont en ISO 8601.",
        "L'API est <b>sans état</b> : chaque requête porte toute l'information nécessaire."))

    s.append(h2("6.4 Cohérence des données"))
    s.append(p("Le CRUD complet s'accompagne de contrôles qui protègent les données. Chaque cas est couvert par un test :"))
    s.extend(tableau([
        ["Situation", "Réponse", "Mécanisme"],
        ["Champ obligatoire absent, valeur hors bornes", "400 + liste de toutes les erreurs", "Validation dans la couche métier (cumul des erreurs)"],
        ["Valeur d'énumération inconnue, JSON mal formé", "400 + champ en cause", "Gestionnaire d'erreurs JSON"],
        ["Ressource absente (GET, PUT, DELETE)", "404", "Exception métier <font name='Consolas'>RessourceIntrouvableException</font>"],
        ["Nom de projet déjà pris ; livrable en double (même nom et version)", "409", "Vérification explicite, doublée par la contrainte d'unicité de la base"],
        ["Suppression d'un projet qui contient des livrables ou des incidents", "409 + décompte", "Règle métier explicite (clé étrangère RESTRICT en filet de sécurité)"],
        ["Incident rattaché à un projet ou livrable inexistant, ou à un livrable d'un autre projet", "400", "Contrôle de cohérence des références du corps"],
        ["Suppression d'un livrable", "204", "Ses audits sont supprimés et ses incidents détachés, dans une même transaction"],
        ["Méthode ou type de contenu non supporté", "405, 415", "Gestionnaire d'erreurs commun"],
    ], [6.2 * cm, 3.8 * cm, 7.0 * cm]))
    s.append(p("<b>Transactions.</b> Chaque écriture s'exécute dans une transaction (<font name='Consolas'>JpaUtil.ecrire"
               "</font>) : validée si tout réussit, <b>annulée</b> à la moindre exception, ce qui évite les écritures à "
               "moitié faites. Toute erreur renvoie le même JSON :"))
    s.append(code("""
POST /projets   {"nom":"","responsable":""}   ->   HTTP 400
{"statut":400,"erreur":"Bad Request","message":"Les données envoyées sont invalides.",
 "details":["Le nom est obligatoire (100 caractères maximum).",
            "Le responsable est obligatoire (100 caractères maximum)."],"chemin":"/projets"}"""))

    s.append(h2("6.5 Vérification sur Tomcat 10 avec MySQL"))
    s.append(p("Au-delà des tests automatisés, l'API déployée sur Tomcat 10 a été appelée avec la vraie base MySQL. "
               "Extrait du scénario (curl) :"))
    s.append(code("""
POST   /projets                  -> 201  Location: http://localhost:8080/devtrack/api/projets/4
GET    /projets/4                -> 200  {"id":4,"nom":"Démo Tomcat","responsable":"Khalil", ...}
PUT    /projets/4                -> 200  {"id":4, ..., "responsable":"Ameni", ...}
POST   /projets/4/livrables      -> 201  Location: .../api/livrables/7
POST   /incidents                -> 201  {"id":7,"statut":"OUVERT", ...}
PATCH  /incidents/7 {"statut":"EN_COURS","assigne":"Khalil"}  -> 200  (titre inchangé)
POST   /livrables/7/audits       -> 201  Location: .../api/audits/1
POST   /projets {"nom":"","responsable":""}            -> 400  (2 détails)
POST   /projets (nom déjà pris)                        -> 409  "Un projet nommé 'Démo Tomcat' existe déjà."
DELETE /projets/4 (contient 1 livrable, 1 incident)    -> 409  "...contient 1 livrable(s) et 1 incident(s)."
GET    /projets/999                                    -> 404  "Projet 999 introuvable.\""""))

    # ===== 7. IHM =====
    s.extend(h1("7. L'interface graphique"))
    s.append(p("L'application JavaFX <b>remplace la console</b> et consomme les deux services. Elle comporte quatre "
               "onglets : <b>Projets</b>, <b>Livrables</b> et <b>Incidents</b> (gestion complète par l'API REST) et "
               "<b>Audit qualité</b> (service SOAP puis historique REST). Les captures ci-dessous ont été prises sur "
               "la vraie application, connectée aux vrais serveurs."))
    s.append(figure("01-projets.png", 15.6, "Figure 2 - Onglet Projets : liste (REST) et formulaire de création / modification."))
    s.append(figure("02-livrables.png", 15.6, "Figure 3 - Onglet Livrables : métriques qualité d'un livrable, et bouton « Auditer ce livrable »."))
    s.append(figure("04-incidents.png", 15.6, "Figure 4 - Onglet Incidents : filtres, incidents critiques non résolus surlignés, "
                                              "changement rapide de statut (PATCH)."))
    s.append(figure("03-audit.png", 15.6, "Figure 5 - Onglet Audit qualité : verdict et score (service SOAP), règles du référentiel "
                                          "XML (via SOAP) et historique des audits (REST)."))
    s.append(h2("7.1 Affichage clair des erreurs"))
    s.append(p("Les messages de l'API et du service SOAP sont affichés tels quels, sans trace technique : la fenêtre "
               "ci-dessous montre la réponse 400 de l'API (formulaire de projet vide) ; une erreur SOAP Fault, un "
               "serveur arrêté ou un délai dépassé donnent également un message explicite avec la marche à suivre."))
    s.append(figure("05-erreur-validation.png", 8.2, "Figure 6 - Erreur de validation renvoyée par l'API et affichée à l'utilisateur."))
    s.append(h2("7.2 Choix de conception"))
    s.extend(puces(
        "<b>La fenêtre ne se fige jamais :</b> les appels réseau s'exécutent dans des threads de fond et le résultat "
        "revient sur le thread JavaFX (<font name='Consolas'>Platform.runLater</font>). C'est la règle fondamentale de "
        "JavaFX : tout ce qui touche à l'interface se fait sur le thread JavaFX, tout ce qui attend le réseau se fait "
        "ailleurs.",
        "<b>Aucune règle métier dans l'interface :</b> la validation est faite par les services et leurs messages "
        "sont simplement affichés.",
        "<b>Délais d'attente</b> sur les deux services (3 s de connexion, 10 s de réponse) : une panne n'immobilise pas "
        "l'application."))

    # ===== 8. Tests =====
    s.extend(h1("8. Tests et validation"))
    s.append(h2("8.1 Tests automatisés"))
    s.append(p("La commande <font name='Consolas'>mvnw test</font> exécute <b>53 tests</b>, tous réussis :"))
    s.extend(tableau([
        ["Module", "Tests", "Ce qui est vérifié"],
        ["devtrack-xml", "15", "Validation XSD (document valide, invalide, mal formé, doublon d'identifiant), requêtes XPath, "
                               "opérateurs de comparaison, injection XPath."],
        ["devtrack-soap", "15", "<b>8</b> tests du moteur d'audit (scores, règle bloquante, types inconnus, données invalides) ; "
                                "<b>1</b> test JAXB (aller-retour objet / XML) ; <b>6</b> tests d'intégration avec publication "
                                "réelle du service, lecture du WSDL et du XSD, appels SOAP et SOAP Fault."],
        ["devtrack-rest", "15", "API réelle en HTTP sur base H2 : cycle CRUD complet, filtres, validation 400, conflits 409, "
                                "404, 405, 415, PATCH, cohérence des suppressions, historique des audits."],
        ["devtrack-client", "8", "Client REST contre un faux serveur : lecture du JSON (accents, dates, décimaux), erreurs de "
                                 "l'API, réponse 204, filtres, serveur injoignable."],
    ], [3.2 * cm, 1.5 * cm, 12.3 * cm]))
    s.append(code("""
[INFO] devtrack-xml ...................... Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] devtrack-soap ..................... Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] devtrack-rest ..................... Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] devtrack-client ................... Tests run:  8, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS"""))
    s.append(h2("8.2 Vérifications sur les vrais serveurs"))
    s.extend(puces(
        "Service SOAP publié : WSDL et XSD récupérés, requêtes brutes envoyées avec curl (réponses conservées dans "
        "<font name='Consolas'>contrat/exemples/</font>), client à proxy généré.",
        "API REST déployée sur Tomcat 10 avec MySQL : scénario complet décrit en 6.5.",
        "Collection <b>Postman</b> fournie (<font name='Consolas'>docs/postman/</font>) : 27 requêtes REST et SOAP, avec "
        "assertions, qui s'enchaînent et se nettoient. Son enchaînement a été rejoué contre les vrais serveurs (tous "
        "les statuts HTTP attendus : 201, 200, 400, 404, 405, 409, 204, et 500 pour le SOAP Fault).",
        "Interface JavaFX lancée contre les deux serveurs, parcourue par un outil de test qui prend les captures des "
        "figures 2 à 6 (audit complet : SOAP, rapport, historique REST)."))
    s.append(h2("8.3 Limites des vérifications"))
    s.append(note("Par transparence : les requêtes SOAP ont été envoyées avec <b>curl</b> et un client JAX-WS, les "
                  "requêtes REST avec <b>curl</b> et les tests Java ; les fichiers de <font name='Consolas'>contrat/"
                  "exemples/</font> sont directement importables dans SoapUI. L'application a été testée sur une "
                  "seule machine (localhost). Nous n'avons pas mesuré les performances ni testé la montée en charge."))

    # ===== 9. B6 =====
    s.extend(h1("9. Services web et applications réparties"))
    s.append(h2("9.1 Le besoin des applications réparties"))
    s.append(p("Une <b>application répartie</b> est formée de composants qui s'exécutent sur des machines (ou des "
               "processus) différents et coopèrent par le réseau. Deux difficultés en découlent : faire "
               "<b>communiquer</b> ces composants, et garantir leur <b>interopérabilité</b> quand ils sont écrits dans "
               "des langages ou sur des plateformes différents. Un <b>middleware</b> masque la communication réseau en "
               "donnant l'illusion d'appeler un objet local. Les services web répondent à ce besoin en s'appuyant sur "
               "des standards ouverts (HTTP, XML, JSON) plutôt que sur une technologie liée à un langage."))
    s.append(p("DevTrack est une application répartie au sens strict : le client, le service d'audit, l'API et la "
               "base de données sont quatre composants indépendants qui coopèrent par le réseau."))

    s.append(h2("9.2 Où retrouve-t-on chaque notion dans DevTrack ?"))
    s.extend(tableau([
        ["Notion", "Dans le service SOAP", "Dans l'API REST"],
        ["<b>Service</b>", "<font name='Consolas'>ServiceAudit</font> : un ensemble d'opérations métier exposées",
         "Ensemble de ressources : projets, livrables, incidents, audits"],
        ["<b>Contrat</b>", "<b>WSDL</b> + XSD générés (<font name='Consolas'>contrat/ServiceAudit.wsdl</font>) : "
                           "opérations, messages, types, fautes, adresse", "Pas de contrat formel imposé : les URI, les verbes et "
                                                                          "le JSON (documentés dans le README) font office de contrat"],
        ["<b>Proxy</b> (stub)", "Généré par <b>wsimport</b> à partir du WSDL : <font name='Consolas'>ServiceAudit</font> et "
                                "<font name='Consolas'>ServiceAuditService</font> dans <font name='Consolas'>devtrack.client.soap</font>. "
                                "Le client appelle une méthode Java, le proxy envoie le message SOAP.",
         "Pas de proxy généré : le client écrit à la main (<font name='Consolas'>ClientRest</font>) les requêtes HTTP"],
        ["<b>Skeleton</b>", "La couche d'<font name='Consolas'>Endpoint</font> du runtime JAX-WS : elle reçoit le message, le décode (JAXB) "
                            "et appelle <font name='Consolas'>ServiceAuditImpl</font>. Elle est produite par le runtime, nous n'écrivons que l'implémentation.",
         "Le servlet Jersey : il reçoit la requête HTTP, choisit la méthode <font name='Consolas'>@GET</font>, "
         "<font name='Consolas'>@POST</font>... et convertit le JSON"],
        ["<b>Ressource REST</b>", "(sans objet)", "Une entité nommée par une URI (<font name='Consolas'>/projets/4</font>), "
                                                 "manipulée par les verbes HTTP, représentée en JSON"],
        ["<b>Localisation</b>", "Adresse du WSDL (propriété <font name='Consolas'>devtrack.soap.url</font>)", "Adresse de base de l'API (propriété <font name='Consolas'>devtrack.rest.url</font>)"],
    ], [2.8 * cm, 8.2 * cm, 6.0 * cm]))

    s.append(h2("9.3 Comparaison avec les middlewares RMI et CORBA"))
    s.extend(tableau([
        ["", "RMI", "CORBA", "SOAP (services web)", "REST"],
        ["Langages", "Java uniquement", "Multi-langages (via IDL)", "Tous (XML)", "Tous (HTTP + JSON)"],
        ["Contrat", "Interface Java <font name='Consolas'>Remote</font>", "<b>IDL</b>", "<b>WSDL</b>", "Aucun formel (URI + JSON)"],
        ["Proxy / skeleton", "Stub et skeleton", "Stub et skeleton générés depuis l'IDL", "Proxy généré depuis le WSDL ; skeleton par le runtime", "Pas de génération"],
        ["Annuaire", "<font name='Consolas'>rmiregistry</font>", "Service de nommage (Naming Service)", "URL du service / WSDL (UDDI en théorie)", "URI des ressources"],
        ["Protocole", "JRMP (binaire)", "IIOP (binaire)", "SOAP sur HTTP (XML)", "HTTP (verbes) + JSON"],
        ["Données", "Sérialisation Java", "Types IDL", "XML typé par XSD", "JSON"],
        ["Pare-feu", "Ports dynamiques, difficile", "Difficile", "Port HTTP, facile", "Port HTTP, facile"],
        ["Complexité", "Faible", "Élevée", "Moyenne (outillage)", "Faible"],
    ], [2.3 * cm, 2.9 * cm, 3.4 * cm, 4.2 * cm, 4.2 * cm]))
    s.append(h2("9.4 Pourquoi les services web plutôt que RMI ou CORBA pour DevTrack ?"))
    s.extend(puces(
        "<b>RMI</b> aurait lié le client et les services à Java et à une sérialisation commune : le client "
        "n'aurait pas pu être remplacé par un outil d'un autre langage, et les classes auraient dû être partagées.",
        "<b>CORBA</b> aurait apporté l'indépendance de langage, au prix d'un middleware lourd (ORB, IDL, service de "
        "nommage) disproportionné pour ce besoin.",
        "<b>SOAP et REST</b> passent par HTTP (port ouvert partout, y compris à travers un pare-feu), s'appuient sur "
        "XML et JSON lisibles et standardisés, et conservent l'idée essentielle des middlewares classiques : un "
        "<b>contrat</b> (WSDL) et un <b>proxy</b> qui cache le réseau.",
        "Le choix de <b>deux styles</b> illustre le compromis : SOAP, plus proche de RMI et CORBA par son contrat et "
        "son proxy générés, pour l'opération d'audit ; REST, plus léger et orienté ressources, pour les données."))
    s.append(note("<b>Le lien en une phrase.</b> Un service web joue pour les applications réparties le rôle que RMI "
                  "ou CORBA jouaient pour les objets distants (appeler à distance comme en local), mais en échangeant "
                  "des messages XML ou JSON sur HTTP : on gagne l'interopérabilité et la traversée des pare-feu, on "
                  "perd en performance brute (texte plutôt que binaire)."))

    # ===== 10. Limites =====
    s.extend(h1("10. Limites et perspectives"))
    s.extend(puces(
        "<b>Sécurité :</b> pas d'authentification ni de HTTPS. Perspective : WS-Security pour SOAP, jetons (JWT) et "
        "TLS pour REST.",
        "<b>Orchestration côté client :</b> chaque client doit rejouer l'enchaînement SOAP puis REST. Perspective : "
        "un service de composition ou une passerelle côté serveur.",
        "<b>Pool de connexions :</b> le pool d'Hibernate suffit pour un projet pédagogique ; en production, on "
        "utiliserait HikariCP ou une source de données Tomcat (JNDI).",
        "<b>Contrat REST :</b> une description OpenAPI formaliserait l'API.",
        "<b>Évolutivité du référentiel :</b> les règles sont modifiables en XML ; une interface d'édition du "
        "référentiel et un stockage de plusieurs versions seraient une extension naturelle."))

    # ===== Annexes =====
    s.extend(h1("Annexe A - Lancer l'application"))
    s.append(p("Prérequis : JDK 17 ou plus, XAMPP (module MySQL démarré), Tomcat 10. Maven est fourni par le Wrapper."))
    s.extend(tableau([
        ["Étape", "Commande (PowerShell, à la racine du dépôt)"],
        ["1. Créer la base et le jeu de test", "<font name='Consolas'>&amp; \"C:\\xampp\\mysql\\bin\\mysql.exe\" -u root --default-character-set=utf8mb4 -e \"source base-de-donnees/schema.sql\"</font>"],
        ["2. API REST (Tomcat 10)", "<font name='Consolas'>.\\serveur-rest.cmd</font>   (http://localhost:8080/devtrack/api)"],
        ["3. Service SOAP", "<font name='Consolas'>.\\serveur-soap.cmd</font>   (http://localhost:8081/audit?wsdl)"],
        ["4. Interface graphique", "<font name='Consolas'>.\\client.cmd</font>"],
        ["Tests", "<font name='Consolas'>.\\mvnw.cmd test</font>"],
    ], [5.0 * cm, 12.0 * cm]))
    s.extend(h1("Annexe B - Organisation du dépôt"))
    s.append(code("""
devtrack-soa/
├── base-de-donnees/schema.sql         script de création de la base + jeu de test
├── contrat/                           WSDL, XSD générés et requêtes / réponses SOAP d'exemple
├── devtrack-xml/                      référentiel XML + XSD, validation, XPath
│   └── src/main/resources/            referentiel-qualite.xml, referentiel-qualite.xsd
├── devtrack-soap/                     service SOAP (modele / metier / service)
├── devtrack-rest/                     API REST (modele / metier / ressource / erreur / persistance)
├── devtrack-client/                   interface JavaFX, proxy SOAP généré, client REST
├── docs/captures/                     captures de l'interface
├── docs/rapport/                      ce rapport et son générateur
├── serveur-rest.cmd  serveur-soap.cmd  client.cmd
└── README.md                          installation et lancement"""))
    return s


def construire():
    doc = Rapport(SORTIE, pagesize=A4, leftMargin=2 * cm, rightMargin=2 * cm, topMargin=2.0 * cm, bottomMargin=2.2 * cm,
                  title="DevTrack SOA - Rapport de mini-projet", author="Binôme LSI3",
                  subject="Architecture SOA et services web - XML, SOAP, REST")
    cadre = Frame(2 * cm, 2.2 * cm, A4[0] - 4 * cm, A4[1] - 4.2 * cm, id="normal")
    cadre_couv = Frame(2 * cm, 2 * cm, A4[0] - 4 * cm, A4[1] - 4 * cm, id="couv")
    doc.addPageTemplates([PageTemplate(id="couverture", frames=[cadre_couv], onPage=couverture),
                          PageTemplate(id="normal", frames=[cadre], onPage=pied)])
    doc.multiBuild(contenu())
    print("Rapport écrit :", SORTIE)


if __name__ == "__main__":
    construire()
