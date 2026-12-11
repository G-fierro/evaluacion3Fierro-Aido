package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterDto;
import cl.ufro.isoft.rickmorty.dto.external.CharacterPageDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationReferenceDto;
import cl.ufro.isoft.rickmorty.dto.external.PaginationInfoDto;
import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class LostCharacterServiceTest {

    private final RickMortyApiClient apiClient = mock(RickMortyApiClient.class);
    private final LostCharacterService service = new LostCharacterService(apiClient);

    @Test
    void includesValidCharacterAndMapsResponseFields() {
        stubSinglePage(character(13, "unknown", "Alien"));

        assertEquals(List.of(new LostCharacterResponse(13, "Test Alien", "Male", "Test Planet", 1)),
                service.getLostCharacters());
    }

    @ParameterizedTest
    @CsvSource({"Alive, Alien", "Dead, Alien", "unknown, Human"})
    void excludesCharactersWithNonMatchingStatusOrSpecies(String status, String species) {
        stubSinglePage(character(13, status, species));

        assertEquals(List.of(), service.getLostCharacters());
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "101, 100"})
    void appliesInclusiveIdBoundaries(int excludedId, int includedId) {
        stubSinglePage(character(excludedId, "unknown", "Alien"),
                character(includedId, "unknown", "Alien"));

        assertEquals(List.of(includedId), resultIds());
    }

    @Test
    void countsFiveEpisodeReferencesWithoutAdditionalRequests() {
        stubSinglePage(new CharacterDto(23, "Test Alien", "unknown", "Alien", "Male",
                new LocationReferenceDto("Test Planet", ""),
                List.of("/episode/1", "/episode/2", "/episode/3", "/episode/4", "/episode/5")));

        assertEquals(5, service.getLostCharacters().getFirst().episodios());
        verify(apiClient).getCharacters(1, "unknown", "Alien");
        verifyNoMoreInteractions(apiClient);
    }

    @Test
    void preservesUnknownLocationAndCountsEmptyEpisodesAsZero() {
        stubSinglePage(new CharacterDto(13, "Test Alien", "unknown", "Alien", "Male",
                new LocationReferenceDto("unknown", ""), List.of()));

        assertEquals(List.of(new LostCharacterResponse(13, "Test Alien", "Male", "unknown", 0)),
                service.getLostCharacters());
    }

    @Test
    void requestsEachPageOnceWithTheSameFiltersAndSortsAllResults() {
        var firstPage = new CharacterPageDto(new PaginationInfoDto(4, 2, "/api/character/?page=2", null),
                List.of(character(94, "unknown", "Alien"), character(101, "unknown", "Alien")));
        var secondPage = new CharacterPageDto(new PaginationInfoDto(4, 2, null, "/api/character/?page=1"),
                List.of(character(23, "unknown", "Alien"), character(13, "unknown", "Alien")));
        when(apiClient.getCharacters(1, "unknown", "Alien")).thenReturn(firstPage);
        when(apiClient.getCharacters(2, "unknown", "Alien")).thenReturn(secondPage);

        assertEquals(List.of(13, 23, 94), resultIds());
        var requests = inOrder(apiClient);
        requests.verify(apiClient).getCharacters(1, "unknown", "Alien");
        requests.verify(apiClient).getCharacters(2, "unknown", "Alien");
        verifyNoMoreInteractions(apiClient);
    }

    @Test
    void stopsWhenNextIsNullAndReturnsAnEmptyListForEmptyResults() {
        stubSinglePage();

        assertEquals(List.of(), service.getLostCharacters());
        verify(apiClient).getCharacters(1, "unknown", "Alien");
        verifyNoMoreInteractions(apiClient);
    }

    @Test
    void reportsConnectionFailureAsBadGateway() {
        var failure = new ResourceAccessException("Connection failed");
        when(apiClient.getCharacters(1, "unknown", "Alien")).thenThrow(failure);

        assertBadGateway(failure);
    }

    @Test
    void reportsMissingSubsequentPageAsBadGatewayInsteadOfPartialResults() {
        var firstPage = new CharacterPageDto(new PaginationInfoDto(2, 2, "/api/character/?page=2", null),
                List.of(character(13, "unknown", "Alien")));
        var failure = new HttpClientErrorException(HttpStatus.NOT_FOUND);
        when(apiClient.getCharacters(1, "unknown", "Alien")).thenReturn(firstPage);
        when(apiClient.getCharacters(2, "unknown", "Alien")).thenThrow(failure);

        assertBadGateway(failure);
    }

    @Test
    void reportsUnexpectedInitialNotFoundAsBadGateway() {
        var failure = new HttpClientErrorException(HttpStatus.NOT_FOUND);
        when(apiClient.getCharacters(1, "unknown", "Alien")).thenThrow(failure);

        assertBadGateway(failure);
    }

    @Test
    void reportsMissingPageMetadataAsBadGateway() {
        when(apiClient.getCharacters(1, "unknown", "Alien"))
                .thenReturn(new CharacterPageDto(null, List.of()));

        assertBadGateway(null);
    }

    @Test
    void reportsMissingLocationAsBadGateway() {
        stubSinglePage(new CharacterDto(13, "Test Alien", "unknown", "Alien", "Male",
                null, List.of()));

        assertBadGateway(null);
    }

    @Test
    void reportsMissingEpisodeListAsBadGateway() {
        stubSinglePage(new CharacterDto(13, "Test Alien", "unknown", "Alien", "Male",
                new LocationReferenceDto("Test Planet", ""), null));

        assertBadGateway(null);
    }

    private void assertBadGateway(Throwable cause) {
        var error = assertThrows(ResponseStatusException.class, service::getLostCharacters);
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertSame(cause, error.getCause());
    }

    private List<Integer> resultIds() {
        return service.getLostCharacters().stream().map(LostCharacterResponse::id).toList();
    }

    private void stubSinglePage(CharacterDto... characters) {
        var page = new CharacterPageDto(new PaginationInfoDto(characters.length, 1, null, null),
                List.of(characters));
        when(apiClient.getCharacters(1, "unknown", "Alien")).thenReturn(page);
    }

    private static CharacterDto character(int id, String status, String species) {
        return new CharacterDto(id, "Test Alien", status, species, "Male",
                new LocationReferenceDto("Test Planet", ""), List.of("/episode/1"));
    }
}
