package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import cl.ufro.isoft.rickmorty.service.LostCharacterService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/characters")
public class LostCharacterController {

    private final LostCharacterService lostCharacterService;

    public LostCharacterController(LostCharacterService lostCharacterService) {
        this.lostCharacterService = lostCharacterService;
    }

    @GetMapping(value = "/lost", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<LostCharacterResponse> getLostCharacters() {
        return lostCharacterService.getLostCharacters();
    }
}
