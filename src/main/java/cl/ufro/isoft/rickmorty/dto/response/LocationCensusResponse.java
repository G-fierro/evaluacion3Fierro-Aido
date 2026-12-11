package cl.ufro.isoft.rickmorty.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LocationCensusResponse(
        int id,
        String nombre,
        String tipo,
        String dimension,
        @JsonProperty("total_residentes") int totalResidentes,
        @JsonProperty("estado_residentes") ResidentStatusResponse estadoResidentes
) {
}
