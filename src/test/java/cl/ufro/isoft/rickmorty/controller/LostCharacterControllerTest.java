package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import cl.ufro.isoft.rickmorty.service.LostCharacterService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LostCharacterControllerTest {

    private static final String PATH = "/characters/lost";

    private final LostCharacterService service = mock(LostCharacterService.class);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new LostCharacterController(service))
            .build();

    @Test
    void returnsAnArrayWithExactlyTheFiveRequiredFieldsAndTypes() throws Exception {
        when(service.getLostCharacters()).thenReturn(List.of(
                new LostCharacterResponse(13, "Alien Googah", "unknown", "Earth (Replacement Dimension)", 1)));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(instanceOf(Integer.class)))
                .andExpect(jsonPath("$[0].nombre").isString())
                .andExpect(jsonPath("$[0].genero").isString())
                .andExpect(jsonPath("$[0].ubicacion_actual").isString())
                .andExpect(jsonPath("$[0].episodios").value(instanceOf(Integer.class)))
                .andExpect(content().json("""
                        [
                          {
                            "id": 13,
                            "nombre": "Alien Googah",
                            "genero": "unknown",
                            "ubicacion_actual": "Earth (Replacement Dimension)",
                            "episodios": 1
                          }
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void returnsOkWithAnEmptyArrayWhenThereAreNoMatches() throws Exception {
        when(service.getLostCharacters()).thenReturn(List.of());

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void rejectsPostWithoutCallingTheService() throws Exception {
        mockMvc.perform(post(PATH)).andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsTheRouteWithATrailingSlash() throws Exception {
        mockMvc.perform(get(PATH + "/")).andExpect(status().isNotFound());

        verifyNoInteractions(service);
    }

    @Test
    void returnsBadGatewayWhenTheServiceReportsAnUpstreamFailure() throws Exception {
        when(service.getLostCharacters()).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        mockMvc.perform(get(PATH)).andExpect(status().isBadGateway());
    }
}
