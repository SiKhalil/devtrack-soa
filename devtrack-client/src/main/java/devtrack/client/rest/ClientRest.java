package devtrack.client.rest;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import devtrack.client.modele.AuditHistorique;
import devtrack.client.modele.Incident;
import devtrack.client.modele.Livrable;
import devtrack.client.modele.Projet;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Client de l'API REST : une méthode par opération, qui cache le HTTP et le JSON au reste de l'application.
 * Toutes les méthodes sont BLOQUANTES : l'interface les appelle depuis un thread de fond.
 */
public class ClientRest {

    private final String base;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param base adresse de l'API, par exemple http://localhost:8080/devtrack/api */
    public ClientRest(String base) {
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    public String getBase() {
        return base;
    }

    // ---------------- Projets ----------------

    public List<Projet> projets() {
        return appeler("GET", "/projets", null, new TypeReference<>() { });
    }

    public Projet creerProjet(Projet p) {
        return appeler("POST", "/projets", p, new TypeReference<>() { });
    }

    public Projet modifierProjet(long id, Projet p) {
        return appeler("PUT", "/projets/" + id, p, new TypeReference<>() { });
    }

    public void supprimerProjet(long id) {
        appeler("DELETE", "/projets/" + id, null, new TypeReference<Void>() { });
    }

    // ---------------- Livrables ----------------

    public List<Livrable> livrables(long projetId) {
        return appeler("GET", "/projets/" + projetId + "/livrables", null, new TypeReference<>() { });
    }

    public Livrable creerLivrable(long projetId, Livrable l) {
        return appeler("POST", "/projets/" + projetId + "/livrables", l, new TypeReference<>() { });
    }

    public Livrable modifierLivrable(long id, Livrable l) {
        return appeler("PUT", "/livrables/" + id, l, new TypeReference<>() { });
    }

    public void supprimerLivrable(long id) {
        appeler("DELETE", "/livrables/" + id, null, new TypeReference<Void>() { });
    }

    // ---------------- Incidents ----------------

    /** Chaque filtre à null est ignoré. */
    public List<Incident> incidents(String statut, String severite, Long projetId) {
        List<String> parametres = new ArrayList<>();
        if (statut != null) {
            parametres.add("statut=" + encoder(statut));
        }
        if (severite != null) {
            parametres.add("severite=" + encoder(severite));
        }
        if (projetId != null) {
            parametres.add("projetId=" + projetId);
        }
        String requete = parametres.isEmpty() ? "" : "?" + String.join("&", parametres);
        return appeler("GET", "/incidents" + requete, null, new TypeReference<>() { });
    }

    public Incident creerIncident(Incident i) {
        return appeler("POST", "/incidents", i, new TypeReference<>() { });
    }

    public Incident modifierIncident(long id, Incident i) {
        return appeler("PUT", "/incidents/" + id, i, new TypeReference<>() { });
    }

    /** PATCH : ne change que le statut. */
    public Incident changerStatut(long id, String statut) {
        return appeler("PATCH", "/incidents/" + id, Map.of("statut", statut), new TypeReference<>() { });
    }

    public void supprimerIncident(long id) {
        appeler("DELETE", "/incidents/" + id, null, new TypeReference<Void>() { });
    }

    // ---------------- Audits ----------------

    public List<AuditHistorique> audits(long livrableId) {
        return appeler("GET", "/livrables/" + livrableId + "/audits", null, new TypeReference<>() { });
    }

    public AuditHistorique enregistrerAudit(long livrableId, AuditHistorique a) {
        return appeler("POST", "/livrables/" + livrableId + "/audits", a, new TypeReference<>() { });
    }

    // ---------------- Mécanique HTTP ----------------

    private <T> T appeler(String methode, String chemin, Object corps, TypeReference<T> type) {
        try {
            HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create(base + chemin))
                    .timeout(Duration.ofSeconds(10)).header("Accept", "application/json");
            if (corps != null) {
                requete.header("Content-Type", "application/json");
                requete.method(methode, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corps),
                        StandardCharsets.UTF_8));
            } else {
                requete.method(methode, HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<String> reponse = http.send(requete.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (reponse.statusCode() >= 400) {
                throw erreurDepuis(reponse);
            }
            if (reponse.statusCode() == 204 || reponse.body().isBlank()) {
                return null;
            }
            return json.readValue(reponse.body(), type);
        } catch (java.net.ConnectException | java.net.http.HttpTimeoutException e) {
            throw new ErreurRest(0, "Le serveur REST est injoignable (" + base + ").", List.of(
                    "Vérifiez que Tomcat est démarré (serveur-rest.cmd) et que MySQL tourne."));
        } catch (IOException e) {
            throw new ErreurRest(0, "Échange avec le serveur REST impossible.", List.of(String.valueOf(e.getMessage())));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErreurRest(0, "Opération interrompue.", List.of());
        }
    }

    /** Transforme le JSON d'erreur de l'API ({message, details}) en exception exploitable par l'interface. */
    private ErreurRest erreurDepuis(HttpResponse<String> reponse) {
        String message = "Erreur HTTP " + reponse.statusCode();
        List<String> details = new ArrayList<>();
        try {
            JsonNode noeud = json.readTree(reponse.body());
            if (noeud.hasNonNull("message")) {
                message = noeud.get("message").asText();
            }
            if (noeud.has("details")) {
                noeud.get("details").forEach(d -> details.add(d.asText()));
            }
        } catch (IOException e) {
            // Corps non JSON : on garde le message générique
        }
        return new ErreurRest(reponse.statusCode(), message, details);
    }

    private static String encoder(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }
}
