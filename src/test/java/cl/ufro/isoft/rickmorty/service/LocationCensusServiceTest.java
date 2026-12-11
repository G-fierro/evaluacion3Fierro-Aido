package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationDto;
import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.dto.response.ResidentStatusResponse;
import cl.ufro.isoft.rickmorty.exception.LocationNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class LocationCensusServiceTest {

    private static final int LOCATION_ID = 135;
    private final RickMortyApiClient client = mock(RickMortyApiClient.class);
    private final LocationCensusService service = new LocationCensusService(client);

    @Test
    void preservesLocationAndCountsAllStatesRegardlessOfResponseOrder() {
        stubLocation(38, 145, 282);
        when(client.getCharactersByIds(List.of(38, 145, 282))).thenReturn(List.of(
                character(282, "unknown"), character(145, "Dead"), character(38, "Alive")));

        assertEquals(new LocationCensusResponse(LOCATION_ID, "Test Planet", "Planet", "Test Dimension",
                3, new ResidentStatusResponse(1, 1, 1)), service.getLocationCensus(LOCATION_ID));
    }

    @ParameterizedTest
    @CsvSource({"0,0", "1,1", "20,1", "21,2", "27,2", "101,6"})
    void makesExactlyTheRequiredBatchQueries(int size, int expectedBatches) {
        var ids = IntStream.range(201, 201 + size).boxed().toList();
        when(client.getLocationById(LOCATION_ID)).thenReturn(location(ids.stream()
                .map(LocationCensusServiceTest::reference).toList()));

        var requests = inOrder(client);
        for (int batch = 0; batch < expectedBatches; batch++) {
            int start = batch * 20;
            var group = ids.subList(start, Math.min(start + 20, size));
            when(client.getCharactersByIds(group))
                    .thenReturn(group.stream().map(id -> character(id, "Alive")).toList());
        }

        var response = service.getLocationCensus(LOCATION_ID);
        assertEquals(size, response.totalResidentes());
        assertEquals(new ResidentStatusResponse(size, 0, 0), response.estadoResidentes());
        requests.verify(client).getLocationById(LOCATION_ID);
        for (int batch = 0; batch < expectedBatches; batch++) {
            int start = batch * 20;
            requests.verify(client).getCharactersByIds(ids.subList(start, Math.min(start + 20, size)));
        }
        verifyNoMoreInteractions(client);
    }

    @Test
    void reportsLocationNotFoundWithoutConsultingResidents() {
        when(client.getLocationById(LOCATION_ID)).thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        var error = assertThrows(LocationNotFoundException.class, () -> service.getLocationCensus(LOCATION_ID));
        assertEquals("Ubicaci\u00F3n '135' no encontrada", error.getMessage());
        verify(client).getLocationById(LOCATION_ID);
        verifyNoMoreInteractions(client);
    }

    @Test
    void rejectsNonPositiveIdWithoutCallingApi() {
        assertThrows(LocationNotFoundException.class, () -> service.getLocationCensus(0));
        verifyNoInteractions(client);
    }

    @Test
    void reportsResidentNotFoundAsBadGateway() {
        stubLocation(38);
        when(client.getCharactersByIds(List.of(38))).thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));
        assertBadGateway();
    }

    @Test
    void reportsUpstreamFailureAsBadGateway() {
        when(client.getLocationById(LOCATION_ID)).thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));
        assertBadGateway();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"/api/location/38", "/api/character/0", "/api/character/x",
            "/api/character/2147483648", "invalid uri"})
    void rejectsInvalidReferences(String reference) {
        when(client.getLocationById(LOCATION_ID)).thenReturn(location(Collections.singletonList(reference)));
        assertBadGateway();
        verify(client).getLocationById(LOCATION_ID);
        verifyNoMoreInteractions(client);
    }

    @Test
    void rejectsDuplicateReferencesBeforeConsultingCharacters() {
        stubLocation(38, 38);
        assertBadGateway();
        verify(client).getLocationById(LOCATION_ID);
        verifyNoMoreInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 38, 82})
    void rejectsMissingDuplicateOrUnexpectedCharacters(int secondId) {
        stubLocation(38, 45);
        var first = character(38, "Alive");
        when(client.getCharactersByIds(List.of(38, 45))).thenReturn(secondId == 0
                ? List.of(first) : List.of(first, character(secondId, "Dead")));
        assertBadGateway();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Unknown", "Sleeping"})
    void rejectsInvalidStatuses(String status) {
        stubLocation(38);
        when(client.getCharactersByIds(List.of(38))).thenReturn(List.of(character(38, status)));
        assertBadGateway();
    }

    @Test
    void rejectsMissingResidentsInsteadOfReturningZero() {
        when(client.getLocationById(LOCATION_ID)).thenReturn(location(null));
        assertBadGateway();
    }

    private void assertBadGateway() {
        var error = assertThrows(ResponseStatusException.class, () -> service.getLocationCensus(LOCATION_ID));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    private void stubLocation(int... ids) {
        when(client.getLocationById(LOCATION_ID)).thenReturn(location(
                IntStream.of(ids).mapToObj(LocationCensusServiceTest::reference).toList()));
    }

    private static LocationDto location(List<String> residents) {
        return new LocationDto(LOCATION_ID, "Test Planet", "Planet", "Test Dimension", residents);
    }

    private static String reference(int id) {
        return "https://rickandmortyapi.com/api/character/" + id;
    }

    private static CharacterDto character(int id, String status) {
        return new CharacterDto(id, "Test Character", status, "Human", "unknown", null, List.of());
    }
}
