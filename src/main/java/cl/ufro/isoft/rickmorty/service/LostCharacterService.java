package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterDto;
import cl.ufro.isoft.rickmorty.dto.external.CharacterPageDto;
import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class LostCharacterService {

    private static final int MIN_CHARACTER_ID = 1;
    private static final int MAX_CHARACTER_ID = 100;
    private static final String LOST_STATUS = "unknown";
    private static final String LOST_SPECIES = "Alien";

    private final RickMortyApiClient apiClient;

    public LostCharacterService(RickMortyApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<LostCharacterResponse> getLostCharacters() {
        List<LostCharacterResponse> characters = new ArrayList<>();
        int pageNumber = 1;
        CharacterPageDto page;

        do {
            page = fetchPage(pageNumber);
            for (CharacterDto character : page.results()) {
                if (character == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "Rick and Morty API devolvió un personaje nulo");
                }
                if (isLostCharacter(character)) {
                    characters.add(toResponse(character));
                }
            }
            pageNumber++;
        } while (page.info().next() != null);

        characters.sort(Comparator.comparingInt(LostCharacterResponse::id));
        return characters;
    }

    private CharacterPageDto fetchPage(int pageNumber) {
        CharacterPageDto page;
        try {
            page = apiClient.getCharacters(pageNumber, LOST_STATUS, LOST_SPECIES);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Falló la consulta a Rick and Morty API", exception);
        }

        if (page == null || page.info() == null || page.results() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Rick and Morty API devolvió una página incompleta");
        }
        return page;
    }

    private boolean isLostCharacter(CharacterDto character) {
        return character.id() >= MIN_CHARACTER_ID
                && character.id() <= MAX_CHARACTER_ID
                && LOST_STATUS.equals(character.status())
                && LOST_SPECIES.equals(character.species());
    }

    private LostCharacterResponse toResponse(CharacterDto character) {
        if (character.name() == null || character.gender() == null
                || character.location() == null || character.location().name() == null
                || character.episode() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Rick and Morty API devolvió un personaje perdido incompleto");
        }
        return new LostCharacterResponse(
                character.id(),
                character.name(),
                character.gender(),
                character.location().name(),
                character.episode().size()
        );
    }
}
