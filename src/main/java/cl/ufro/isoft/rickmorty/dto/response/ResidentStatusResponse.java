package cl.ufro.isoft.rickmorty.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ResidentStatusResponse(
        @JsonProperty("Alive") int alive,
        @JsonProperty("Dead") int dead,
        @JsonProperty("unknown") int unknown
) {
}
