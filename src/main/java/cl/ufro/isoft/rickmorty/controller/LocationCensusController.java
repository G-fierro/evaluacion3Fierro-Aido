package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.response.ErrorResponse;
import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.exception.LocationNotFoundException;
import cl.ufro.isoft.rickmorty.service.LocationCensusService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locations")
public class LocationCensusController {

    private final LocationCensusService service;

    public LocationCensusController(LocationCensusService service) {
        this.service = service;
    }

    @GetMapping(value = "/{id}/census", produces = MediaType.APPLICATION_JSON_VALUE)
    public LocationCensusResponse getLocationCensus(@PathVariable("id") int id) {
        return service.getLocationCensus(id);
    }

    @ExceptionHandler(LocationNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLocationNotFound(LocationNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(exception.getMessage()));
    }
}
