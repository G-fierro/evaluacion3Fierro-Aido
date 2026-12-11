package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.dto.response.ResidentStatusResponse;
import cl.ufro.isoft.rickmorty.exception.LocationNotFoundException;
import cl.ufro.isoft.rickmorty.service.LocationCensusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LocationCensusControllerTest {

    private static final String PATH = "/locations/{id}/census";
    private final LocationCensusService service = mock(LocationCensusService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new LocationCensusController(service)).build();

    @Test
    void returnsTheExactCensusObjectAndPassesThePathIdToTheService() throws Exception {
        when(service.getLocationCensus(1)).thenReturn(new LocationCensusResponse(
                1, "Test Planet", "Planet", "Test Dimension", 6, new ResidentStatusResponse(1, 2, 3)));

        mvc.perform(get(PATH, 1))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "id": 1,
                          "nombre": "Test Planet",
                          "tipo": "Planet",
                          "dimension": "Test Dimension",
                          "total_residentes": 6,
                          "estado_residentes": {"Alive": 1, "Dead": 2, "unknown": 3}
                        }
                        """, JsonCompareMode.STRICT));
        verify(service).getLocationCensus(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {999, 1024, 0})
    void returnsOnlyTheAccentedErrorWithTheRequestedId(int id) throws Exception {
        when(service.getLocationCensus(id)).thenThrow(new LocationNotFoundException(id));

        mvc.perform(get(PATH, id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"error":"Ubicaci\u00F3n '%d' no encontrada"}
                        """.formatted(id), JsonCompareMode.STRICT));
    }

    @Test
    void includesAllZeroCountersForAnEmptyLocation() throws Exception {
        when(service.getLocationCensus(35)).thenReturn(new LocationCensusResponse(
                35, "Test Planet", "Planet", "Test Dimension", 0, new ResidentStatusResponse(0, 0, 0)));

        mvc.perform(get(PATH, 35))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "id": 35,
                          "nombre": "Test Planet",
                          "tipo": "Planet",
                          "dimension": "Test Dimension",
                          "total_residentes": 0,
                          "estado_residentes": {"Alive": 0, "Dead": 0, "unknown": 0}
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void rejectsNonNumericIdsAndPostRequests() throws Exception {
        mvc.perform(get(PATH, "invalid")).andExpect(status().isBadRequest());
        mvc.perform(post(PATH, 1)).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    @Test
    void returnsBadGatewayForUpstreamFailure() throws Exception {
        when(service.getLocationCensus(1)).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        mvc.perform(get(PATH, 1)).andExpect(status().isBadGateway());
    }
}
