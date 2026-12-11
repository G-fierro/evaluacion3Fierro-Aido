package cl.ufro.isoft.rickmorty.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CharacterPageDto(
        PaginationInfoDto info,
        List<CharacterDto> results
) {
}
