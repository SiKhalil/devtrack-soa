package devtrack.client.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import devtrack.client.modele.Incident;
import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Teste le client REST contre un faux serveur HTTP : on contrôle exactement ce qu'il répond. */
class ClientRestTest {

    private static HttpServer serveur;
    private static ClientRest client;
    private static final AtomicReference<String> DERNIER_CORPS = new AtomicReference<>();
    private static final AtomicReference<String> DERNIERE_REQUETE = new AtomicReference<>();

    @BeforeAll
    static void demarrer() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        serveur.createContext("/api", echange -> {
            String chemin = echange.getRequestURI().toString();
            DERNIERE_REQUETE.set(echange.getRequestMethod() + " " + chemin);
            DERNIER_CORPS.set(new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String reponse;
            int statut;
            if (chemin.equals("/api/projets") && echange.getRequestMethod().equals("GET")) {
                statut = 200;
                reponse = "[{\"id\":1,\"nom\":\"Portail Scolarité\",\"description\":null,\"responsable\":\"Sami\","
                        + "\"dateCreation\":\"2026-12-02T02:18:12\",\"champInconnu\":true}]";
            } else if (chemin.equals("/api/projets") && echange.getRequestMethod().equals("POST")) {
                statut = 400;
                reponse = "{\"statut\":400,\"erreur\":\"Bad Request\",\"message\":\"Les données envoyées sont invalides.\","
                        + "\"details\":[\"Le nom est obligatoire.\",\"Le responsable est obligatoire.\"],\"chemin\":\"/projets\"}";
            } else if (chemin.equals("/api/projets/9") && echange.getRequestMethod().equals("DELETE")) {
                statut = 204;
                reponse = "";
            } else if (chemin.startsWith("/api/projets/7")) {
                statut = 500;
                reponse = "<html>pas du json</html>";
            } else if (chemin.equals("/api/incidents/1")) {
                statut = 200;
                reponse = "{\"id\":1,\"projetId\":1,\"titre\":\"Plantage\",\"severite\":\"CRITIQUE\",\"statut\":\"RESOLU\"}";
            } else if (chemin.startsWith("/api/incidents")) {
                statut = 200;
                reponse = "[]";
            } else if (chemin.equals("/api/projets/1/livrables")) {
                statut = 200;
                reponse = "[{\"id\":5,\"projetId\":1,\"nom\":\"Release\",\"type\":\"RELEASE\",\"version\":\"1.0\","
                        + "\"couvertureTests\":82.50,\"bugsCritiques\":0,\"documentationPresente\":true,\"nbTodo\":3}]";
            } else {
                statut = 404;
                reponse = "{\"statut\":404,\"message\":\"Projet 1 introuvable.\",\"details\":[]}";
            }
            byte[] octets = reponse.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().add("Content-Type", "application/json");
            echange.sendResponseHeaders(statut, statut == 204 ? -1 : octets.length);
            if (statut != 204) {
                echange.getResponseBody().write(octets);
            }
            echange.close();
        });
        serveur.start();
        client = new ClientRest("http://localhost:" + serveur.getAddress().getPort() + "/api/");
    }

    @AfterAll
    static void arreter() {
        serveur.stop(0);
    }

    @Test
    void lireLesProjetsConvertitLeJsonEnObjetsAvecAccentsEtDates() {
        List<Projet> projets = client.projets();
        assertEquals(1, projets.size());
        assertEquals("Portail Scolarité", projets.get(0).nom());
        assertNull(projets.get(0).description());
        assertEquals(2026, projets.get(0).dateCreation().getYear());
        assertEquals("GET /api/projets", DERNIERE_REQUETE.get(), "le « / » final de la base est neutralisé");
    }

    @Test
    void lesNombresDecimauxDesLivrablesSontLusSansPerte() {
        Livrable l = client.livrables(1).get(0);
        assertEquals(0, l.couvertureTests().compareTo(new java.math.BigDecimal("82.5")));
        assertTrue(l.documentationPresente());
    }

    @Test
    void uneErreur400DeLApiDevientUneErreurRestAvecSesDetails() {
        ErreurRest e = assertThrows(ErreurRest.class,
                () -> client.creerProjet(new Projet(null, "", null, "", null)));
        assertEquals(400, e.getStatut());
        assertEquals("Les données envoyées sont invalides.", e.getMessage());
        assertEquals(List.of("Le nom est obligatoire.", "Le responsable est obligatoire."), e.getDetails());
        assertTrue(DERNIER_CORPS.get().contains("\"nom\":\"\""), "le corps JSON envoyé contient les champs saisis");
    }

    @Test
    void uneReponseSansContenuEstAcceptee() {
        client.supprimerProjet(9); // 204 : ne doit pas lever d'exception
        assertEquals("DELETE /api/projets/9", DERNIERE_REQUETE.get());
    }

    @Test
    void uneErreurNonJsonDonneUnMessageGenerique() {
        ErreurRest e = assertThrows(ErreurRest.class, () -> client.modifierProjet(7, new Projet(null, "x", null, "y", null)));
        assertEquals(500, e.getStatut());
        assertEquals("Erreur HTTP 500", e.getMessage());
    }

    @Test
    void lesFiltresDIncidentsSontEncodesDansLUrl() {
        client.incidents("EN_COURS", null, 3L);
        assertEquals("GET /api/incidents?statut=EN_COURS&projetId=3", DERNIERE_REQUETE.get());
        client.incidents(null, null, null);
        assertEquals("GET /api/incidents", DERNIERE_REQUETE.get());
    }

    @Test
    void lePatchEnvoieSeulementLeStatut() {
        Incident modifie = client.changerStatut(1, "RESOLU");
        assertEquals("RESOLU", modifie.statut());
        assertEquals("PATCH /api/incidents/1", DERNIERE_REQUETE.get());
        assertEquals("{\"statut\":\"RESOLU\"}", DERNIER_CORPS.get());
    }

    @Test
    void unServeurInjoignableDonneUnStatutZeroEtUnMessageExplicite() {
        ClientRest sansServeur = new ClientRest("http://localhost:1/api");
        ErreurRest e = assertThrows(ErreurRest.class, sansServeur::projets);
        assertEquals(0, e.getStatut());
        assertTrue(e.getMessage().contains("injoignable"));
        assertTrue(e.getDetails().get(0).contains("Tomcat"));
    }
}
