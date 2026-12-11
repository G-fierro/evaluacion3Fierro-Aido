package cl.ufro.isoft.rickmorty.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LostCharacterResponse(
        int id,
        String nombre,
        String genero,
        @JsonProperty("ubicacion_actual") String ubicacionActual,
        int episodios
) {
}
