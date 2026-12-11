package cl.ufro.isoft.rickmorty.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LocationReferenceDto(
        String name,
        String url
) {
}