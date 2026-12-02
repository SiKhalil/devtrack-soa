package devtrack.client.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Livrable(Long id, Long projetId, String nom, String type, String version, BigDecimal couvertureTests,
                       Integer bugsCritiques, Boolean documentationPresente, Integer nbTodo, LocalDateTime dateDepot) {

    @Override
    public String toString() {
        return nom + " " + version;
    }
}
