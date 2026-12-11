package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.SpeciesDominanceResponse;
import cl.ufro.isoft.rickmorty.service.SpeciesDominanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/characters")
public class SpeciesController {

    private final SpeciesDominanceService service;

    public SpeciesController(SpeciesDominanceService service) {
        this.service = service;
    }

    @GetMapping("/species-dominance/{species}")
    public SpeciesDominanceResponse speciesDominance(@PathVariable String species) {
        return service.getDominance(species);
    }
}