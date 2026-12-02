package devtrack.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.ws.rs.ext.ContextResolver;
import jakarta.ws.rs.ext.Provider;

/** Réglage de la conversion objet <-> JSON (Jackson) utilisée par toute l'API. */
@Provider
public class ConfigurationJson implements ContextResolver<ObjectMapper> {

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            // Les dates sortent en texte ISO 8601 (2026-12-02T10:30:00) et non en tableau de nombres.
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            // Un champ inconnu dans le JSON est ignoré au lieu de provoquer une erreur.
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // Le JSON suit les champs des classes, pas les getters.
            .setVisibility(PropertyAccessor.GETTER, Visibility.NONE)
            .setVisibility(PropertyAccessor.IS_GETTER, Visibility.NONE)
            .setVisibility(PropertyAccessor.SETTER, Visibility.NONE)
            .setVisibility(PropertyAccessor.FIELD, Visibility.ANY);

    @Override
    public ObjectMapper getContext(Class<?> type) {
        return mapper;
    }
}
