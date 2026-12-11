package cl.ufro.isoft.rickmorty.client;

import cl.ufro.isoft.rickmorty.dto.external.CharacterDto;
import cl.ufro.isoft.rickmorty.dto.external.CharacterPageDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationDto;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class RickMortyApiClient {

    private static final String BASE_URL =
            "https://rickandmortyapi.com";

    private final RestClient restClient;

    public RickMortyApiClient() {
        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .build();
    }

    public CharacterPageDto getCharacters(
            int page,
            String status,
            String species
    ) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path("/api/character/")
                            .queryParam("page", page);

                    if (status != null && !status.isBlank()) {
                        uriBuilder.queryParam("status", status);
                    }

                    if (species != null && !species.isBlank()) {
                        uriBuilder.queryParam("species", species);
                    }

                    return uriBuilder.build();
                })
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(CharacterPageDto.class);
    }

    public LocationDto getLocationById(int id) {
        return restClient.get()
                .uri("/api/location/{id}", id)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(LocationDto.class);
    }

    public CharacterDto getCharacterById(int id) {
        return restClient.get()
                .uri("/api/character/{id}", id)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(CharacterDto.class);
    }

    public List<CharacterDto> getCharactersByIds(List<Integer> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        if (ids.size() == 1) {
            CharacterDto character = getCharacterById(ids.getFirst());
            if (character == null) {
                throw new RestClientException("Empty character response");
            }
            return List.of(character);
        }

        String segment = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
        List<CharacterDto> characters = restClient.get()
                .uri(builder -> builder.path("/api/character/").pathSegment(segment).build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(new ParameterizedTypeReference<List<CharacterDto>>() {});
        if (characters == null || characters.stream().anyMatch(Objects::isNull)) {
            throw new RestClientException("Incomplete character response");
        }
        return characters;
    }
}
