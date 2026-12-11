package cl.ufro.isoft.rickmorty.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CharacterDto(
        int id,
        String name,
        String status,
        String species,
        String gender,
        LocationReferenceDto location,
        List<String> episode
) {
}
