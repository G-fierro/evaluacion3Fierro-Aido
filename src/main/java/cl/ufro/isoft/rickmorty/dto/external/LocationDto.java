package cl.ufro.isoft.rickmorty.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LocationDto(
        int id,
        String name,
        String type,
        String dimension,
        List<String> residents
) {
}
