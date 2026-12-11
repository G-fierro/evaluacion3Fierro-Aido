package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.EpisodeResponse;
import cl.ufro.isoft.rickmorty.service.EpisodeSeasonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/episodes")
public class EpisodeController {

    private final EpisodeSeasonService service;

    public EpisodeController(EpisodeSeasonService service) {
        this.service = service;
    }

    @GetMapping("/season/{season}")
    public List<EpisodeResponse> bySeason(@PathVariable String season) {
        return service.getBySeason(season);
    }
}