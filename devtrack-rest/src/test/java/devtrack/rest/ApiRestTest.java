package devtrack.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import devtrack.rest.persistance.JpaUtil;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;
import org.glassfish.jersey.jdkhttp.JdkHttpServerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Tests d'intégration de l'API : vraie pile HTTP + Jersey + JPA/Hibernate, sur une base H2 en mémoire.
 * Chaque test appelle l'API comme le ferait un client réel (Postman, JavaFX...).
 */
class ApiRestTest {

    private static HttpServer serveur;
    private static String base;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicInteger COMPTEUR = new AtomicInteger();

    record Reponse(int statut, String corps, String location, String contentType) {
        JsonNode json() throws IOException {
            return JSON.readTree(corps);
        }
    }

    @BeforeAll
    static void demarrer() throws Exception {
        // Base de test : H2 en mémoire, schéma créé par Hibernate (la vraie base utilise schema.sql).
        System.setProperty("devtrack.db.url", "jdbc:h2:mem:devtrack;MODE=MySQL;DB_CLOSE_DELAY=-1");
        System.setProperty("devtrack.db.user", "sa");
        System.setProperty("devtrack.db.password", "");
        System.setProperty("devtrack.db.hbm2ddl", "create-drop");
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        // Le serveur est démarré sur « / » : le préfixe /api vient du @ApplicationPath de DevTrackApplication,
        // exactement comme sous Tomcat (où l'adresse devient /devtrack/api).
        serveur = JdkHttpServerFactory.createHttpServer(URI.create("http://localhost:" + port + "/"),
                new DevTrackApplication());
        base = "http://localhost:" + port + "/api";
    }

    @AfterAll
    static void arreter() {
        serveur.stop(0);
        JpaUtil.fermer();
    }

    // ---------- Aides ----------

    private static Reponse envoyer(String methode, String chemin, String corps) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + chemin))
                .header("Content-Type", "application/json").header("Accept", "application/json");
        b.method(methode, corps == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(corps));
        HttpResponse<String> r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Reponse(r.statusCode(), r.body(), r.headers().firstValue("Location").orElse(null),
                r.headers().firstValue("Content-Type").orElse(""));
    }

    private static String nom(String prefixe) {
        return prefixe + "-" + COMPTEUR.incrementAndGet();
    }

    private static long creerProjet() throws Exception {
        Reponse r = envoyer("POST", "/projets",
                "{\"nom\":\"" + nom("Projet") + "\",\"responsable\":\"Sami\",\"description\":\"test\"}");
        assertEquals(201, r.statut(), r.corps());
        return r.json().get("id").asLong();
    }

    private static String livrableJson(String nom, String version, double couverture) {
        return "{\"nom\":\"" + nom + "\",\"type\":\"RELEASE\",\"version\":\"" + version + "\",\"couvertureTests\":"
                + couverture + ",\"bugsCritiques\":1,\"documentationPresente\":true,\"nbTodo\":4}";
    }

    private static long creerLivrable(long projetId, String version) throws Exception {
        Reponse r = envoyer("POST", "/projets/" + projetId + "/livrables", livrableJson("Release", version, 65.5));
        assertEquals(201, r.statut(), r.corps());
        return r.json().get("id").asLong();
    }

    private static String incidentJson(long projetId, Long livrableId, String severite) {
        return "{\"projetId\":" + projetId + (livrableId == null ? "" : ",\"livrableId\":" + livrableId)
                + ",\"titre\":\"Plantage\",\"severite\":\"" + severite + "\"}";
    }

    // ---------- Projets ----------

    @Test
    void cycleCompletCreerLireModifierSupprimerUnProjet() throws Exception {
        Reponse creation = envoyer("POST", "/projets",
                "{\"nom\":\"" + nom("Cycle") + "\",\"responsable\":\"Rania\",\"description\":\"v1\"}");
        assertEquals(201, creation.statut());
        assertNotNull(creation.location(), "l'en-tête Location doit être renvoyé");
        assertTrue(creation.contentType().startsWith("application/json"));
        long id = creation.json().get("id").asLong();
        assertTrue(creation.location().endsWith("/api/projets/" + id));
        assertNotNull(creation.json().get("dateCreation").asText());

        Reponse lecture = envoyer("GET", "/projets/" + id, null);
        assertEquals(200, lecture.statut());
        assertEquals("Rania", lecture.json().get("responsable").asText());

        Reponse modification = envoyer("PUT", "/projets/" + id,
                "{\"nom\":\"" + nom("Renomme") + "\",\"responsable\":\"Youssef\"}");
        assertEquals(200, modification.statut());
        assertEquals("Youssef", modification.json().get("responsable").asText());
        assertEquals("Youssef", envoyer("GET", "/projets/" + id, null).json().get("responsable").asText());

        assertEquals(204, envoyer("DELETE", "/projets/" + id, null).statut());
        assertEquals(404, envoyer("GET", "/projets/" + id, null).statut());
        assertEquals(404, envoyer("DELETE", "/projets/" + id, null).statut());
    }

    @Test
    void listerLesProjetsAvecFiltre() throws Exception {
        String responsable = nom("Resp");
        envoyer("POST", "/projets", "{\"nom\":\"" + nom("A") + "\",\"responsable\":\"" + responsable + "\"}");
        envoyer("POST", "/projets", "{\"nom\":\"" + nom("B") + "\",\"responsable\":\"" + responsable + "\"}");
        Reponse r = envoyer("GET", "/projets?responsable=" + responsable, null);
        assertEquals(200, r.statut());
        assertEquals(2, r.json().size());
        assertTrue(envoyer("GET", "/projets", null).json().size() >= 2);
    }

    @Test
    void uneValidationEchoueeRenvoie400AvecLaListeDesErreurs() throws Exception {
        Reponse r = envoyer("POST", "/projets", "{\"nom\":\"  \",\"responsable\":\"\"}");
        assertEquals(400, r.statut());
        JsonNode corps = r.json();
        assertEquals(400, corps.get("statut").asInt());
        assertEquals("Bad Request", corps.get("erreur").asText());
        assertEquals(2, corps.get("details").size());
        assertEquals("/projets", corps.get("chemin").asText());
    }

    @Test
    void unNomDeProjetDejaPrisRenvoie409() throws Exception {
        String nomPris = nom("Unique");
        assertEquals(201, envoyer("POST", "/projets", "{\"nom\":\"" + nomPris + "\",\"responsable\":\"X\"}").statut());
        assertEquals(409, envoyer("POST", "/projets", "{\"nom\":\"" + nomPris + "\",\"responsable\":\"Y\"}").statut());

        long autre = creerProjet();
        assertEquals(409, envoyer("PUT", "/projets/" + autre, "{\"nom\":\"" + nomPris + "\",\"responsable\":\"Z\"}").statut());
        // Garder son propre nom lors d'une modification reste autorisé
        Reponse soi = envoyer("GET", "/projets/" + autre, null);
        String nomActuel = soi.json().get("nom").asText();
        assertEquals(200, envoyer("PUT", "/projets/" + autre,
                "{\"nom\":\"" + nomActuel + "\",\"responsable\":\"Nouveau\"}").statut());
    }

    @Test
    void ondeSupprimePasUnProjetQuiPossedeDesLivrables() throws Exception {
        long projet = creerProjet();
        long livrable = creerLivrable(projet, "1.0");

        Reponse refus = envoyer("DELETE", "/projets/" + projet, null);
        assertEquals(409, refus.statut());
        assertTrue(refus.json().get("message").asText().contains("1 livrable"));

        assertEquals(204, envoyer("DELETE", "/livrables/" + livrable, null).statut());
        assertEquals(204, envoyer("DELETE", "/projets/" + projet, null).statut());
    }

    // ---------- Livrables ----------

    @Test
    void deposerEtConsulterUnLivrable() throws Exception {
        long projet = creerProjet();
        Reponse creation = envoyer("POST", "/projets/" + projet + "/livrables", livrableJson("Release", "1.0", 82.5));
        assertEquals(201, creation.statut(), creation.corps());
        long id = creation.json().get("id").asLong();
        assertTrue(creation.location().endsWith("/api/livrables/" + id));
        assertEquals(projet, creation.json().get("projetId").asLong());
        assertEquals(82.5, creation.json().get("couvertureTests").asDouble());

        assertEquals(200, envoyer("GET", "/livrables/" + id, null).statut());
        assertEquals(1, envoyer("GET", "/projets/" + projet + "/livrables", null).json().size());

        Reponse modif = envoyer("PUT", "/livrables/" + id, livrableJson("Release", "1.0", 90));
        assertEquals(200, modif.statut());
        assertEquals(90.0, modif.json().get("couvertureTests").asDouble());
    }

    @Test
    void lesDonneesInvalidesDUnLivrableSontRefusees() throws Exception {
        long projet = creerProjet();
        Reponse r = envoyer("POST", "/projets/" + projet + "/livrables",
                "{\"nom\":\"\",\"type\":\"RELEASE\",\"version\":\"1\",\"couvertureTests\":150,"
                        + "\"bugsCritiques\":-1,\"nbTodo\":0,\"documentationPresente\":true}");
        assertEquals(400, r.statut());
        assertEquals(3, r.json().get("details").size()); // nom vide, couverture > 100, bugs négatifs
    }

    @Test
    void uneValeurDEnumerationInconnueRenvoie400() throws Exception {
        long projet = creerProjet();
        Reponse r = envoyer("POST", "/projets/" + projet + "/livrables",
                "{\"nom\":\"x\",\"type\":\"PROTOTYPE\",\"version\":\"1\",\"couvertureTests\":50}");
        assertEquals(400, r.statut());
        assertTrue(r.json().get("details").get(0).asText().contains("type"), r.corps());
        assertEquals(400, envoyer("POST", "/projets", "{ ceci n'est pas du json").statut());
    }

    @Test
    void unLivrableSurUnProjetInconnuRenvoie404EtUnDoublonRenvoie409() throws Exception {
        assertEquals(404, envoyer("POST", "/projets/999999/livrables", livrableJson("R", "1", 50)).statut());
        assertEquals(404, envoyer("GET", "/projets/999999/livrables", null).statut());

        long projet = creerProjet();
        creerLivrable(projet, "2.0");
        assertEquals(409, envoyer("POST", "/projets/" + projet + "/livrables", livrableJson("Release", "2.0", 50)).statut());
        // Même nom, autre version : autorisé
        assertEquals(201, envoyer("POST", "/projets/" + projet + "/livrables", livrableJson("Release", "2.1", 50)).statut());
    }

    // ---------- Incidents ----------

    @Test
    void cycleDeVieDUnIncidentAvecPatch() throws Exception {
        long projet = creerProjet();
        long livrable = creerLivrable(projet, "1.0");

        Reponse creation = envoyer("POST", "/incidents", incidentJson(projet, livrable, "CRITIQUE"));
        assertEquals(201, creation.statut(), creation.corps());
        long id = creation.json().get("id").asLong();
        assertEquals("OUVERT", creation.json().get("statut").asText(), "statut par défaut");

        Reponse patch = envoyer("PATCH", "/incidents/" + id, "{\"statut\":\"EN_COURS\",\"assigne\":\"Sami\"}");
        assertEquals(200, patch.statut(), patch.corps());
        assertEquals("EN_COURS", patch.json().get("statut").asText());
        assertEquals("Sami", patch.json().get("assigne").asText());
        assertEquals("Plantage", patch.json().get("titre").asText(), "le PATCH ne touche pas au reste");

        assertEquals(400, envoyer("PATCH", "/incidents/" + id, "{}").statut());
        assertEquals(404, envoyer("PATCH", "/incidents/999999", "{\"statut\":\"RESOLU\"}").statut());

        Reponse put = envoyer("PUT", "/incidents/" + id,
                "{\"titre\":\"Plantage corrigé\",\"severite\":\"MAJEURE\",\"statut\":\"RESOLU\"}");
        assertEquals(200, put.statut(), put.corps());
        assertEquals("RESOLU", put.json().get("statut").asText());
        assertEquals(projet, put.json().get("projetId").asLong(), "le projet est immuable");

        assertEquals(204, envoyer("DELETE", "/incidents/" + id, null).statut());
        assertEquals(404, envoyer("GET", "/incidents/" + id, null).statut());
    }

    @Test
    void filtrerLesIncidents() throws Exception {
        long projet = creerProjet();
        envoyer("POST", "/incidents", incidentJson(projet, null, "CRITIQUE"));
        envoyer("POST", "/incidents", incidentJson(projet, null, "MINEURE"));

        assertEquals(2, envoyer("GET", "/incidents?projetId=" + projet, null).json().size());
        Reponse critiques = envoyer("GET", "/incidents?projetId=" + projet + "&severite=CRITIQUE&statut=OUVERT", null);
        assertEquals(1, critiques.json().size());
        assertEquals("CRITIQUE", critiques.json().get(0).get("severite").asText());
        assertEquals(400, envoyer("GET", "/incidents?statut=BIZARRE", null).statut());
    }

    @Test
    void lesReferencesIncoherentesDUnIncidentSontRefusees() throws Exception {
        long projetA = creerProjet();
        long projetB = creerProjet();
        long livrableDeB = creerLivrable(projetB, "1.0");

        assertEquals(400, envoyer("POST", "/incidents", incidentJson(999999, null, "MINEURE")).statut());
        assertEquals(400, envoyer("POST", "/incidents", incidentJson(projetA, 999999L, "MINEURE")).statut());
        Reponse autreProjet = envoyer("POST", "/incidents", incidentJson(projetA, livrableDeB, "MINEURE"));
        assertEquals(400, autreProjet.statut());
        assertTrue(autreProjet.json().get("details").get(0).asText().contains("n'appartient pas"));
        assertEquals(400, envoyer("POST", "/incidents", "{\"titre\":\"x\",\"severite\":\"MINEURE\"}").statut());
    }

    // ---------- Audits et cohérence à la suppression ----------

    @Test
    void enregistrerUnAuditEtConsulterLHistorique() throws Exception {
        long livrable = creerLivrable(creerProjet(), "1.0");
        Reponse creation = envoyer("POST", "/livrables/" + livrable + "/audits",
                "{\"score\":50,\"verdict\":\"NON_CONFORME\",\"violations\":\"R01, R02\"}");
        assertEquals(201, creation.statut(), creation.corps());
        assertNotNull(creation.json().get("dateAudit"));

        // Le Location renvoyé doit désigner une ressource qui existe vraiment
        long idAudit = creation.json().get("id").asLong();
        assertTrue(creation.location().endsWith("/api/audits/" + idAudit));
        Reponse parLocation = envoyer("GET", "/audits/" + idAudit, null);
        assertEquals(200, parLocation.statut());
        assertEquals(50, parLocation.json().get("score").asInt());
        assertEquals(404, envoyer("GET", "/audits/999999", null).statut());

        Reponse historique = envoyer("GET", "/livrables/" + livrable + "/audits", null);
        assertEquals(1, historique.json().size());
        assertEquals("NON_CONFORME", historique.json().get(0).get("verdict").asText());

        assertEquals(400, envoyer("POST", "/livrables/" + livrable + "/audits", "{\"score\":150,\"verdict\":\"CONFORME\"}").statut());
        assertEquals(404, envoyer("POST", "/livrables/999999/audits", "{\"score\":10,\"verdict\":\"CONFORME\"}").statut());
    }

    @Test
    void supprimerUnLivrableSupprimeSesAuditsEtDetacheSesIncidents() throws Exception {
        long projet = creerProjet();
        long livrable = creerLivrable(projet, "1.0");
        envoyer("POST", "/livrables/" + livrable + "/audits", "{\"score\":80,\"verdict\":\"CONFORME\"}");
        long incident = envoyer("POST", "/incidents", incidentJson(projet, livrable, "MAJEURE")).json().get("id").asLong();

        assertEquals(204, envoyer("DELETE", "/livrables/" + livrable, null).statut());

        assertEquals(404, envoyer("GET", "/livrables/" + livrable + "/audits", null).statut());
        Reponse survivant = envoyer("GET", "/incidents/" + incident, null);
        assertEquals(200, survivant.statut(), "l'incident est conservé");
        assertTrue(survivant.json().get("livrableId").isNull(), "mais détaché du livrable supprimé");
    }

    // ---------- Erreurs transverses ----------

    @Test
    void lesErreursDeProtocoleSontToujoursEnJson() throws Exception {
        Reponse inconnue = envoyer("GET", "/nimportequoi", null);
        assertEquals(404, inconnue.statut());
        assertTrue(inconnue.contentType().startsWith("application/json"));
        assertFalse(inconnue.json().get("message").asText().isBlank());

        assertEquals(405, envoyer("DELETE", "/projets", null).statut());
        assertEquals(404, envoyer("GET", "/projets/abc", null).statut());

        HttpRequest texte = HttpRequest.newBuilder(URI.create(base + "/projets"))
                .header("Content-Type", "text/plain").POST(HttpRequest.BodyPublishers.ofString("bonjour")).build();
        assertEquals(415, CLIENT.send(texte, HttpResponse.BodyHandlers.ofString()).statusCode());
    }
}
