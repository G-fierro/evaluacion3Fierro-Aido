package cl.ufro.isoft.rickmorty.client;

import cl.ufro.isoft.rickmorty.dto.external.CharacterPageDto;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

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
}
