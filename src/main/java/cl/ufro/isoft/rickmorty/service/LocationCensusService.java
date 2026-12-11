package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationDto;
import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.dto.response.ResidentStatusResponse;
import cl.ufro.isoft.rickmorty.exception.LocationNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class LocationCensusService {

    private static final int RESIDENT_BATCH_SIZE = 20;
    private static final Pattern CHARACTER_PATH = Pattern.compile("/api/character/([0-9]+)");

    private final RickMortyApiClient apiClient;

    public LocationCensusService(RickMortyApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public LocationCensusResponse getLocationCensus(int id) {
        if (id <= 0) {
            throw new LocationNotFoundException(id);
        }
        LocationDto location = fetchLocation(id);
        List<Integer> residentIds = location.residents().stream()
                .map(LocationCensusService::extractCharacterId)
                .toList();
        if (new HashSet<>(residentIds).size() != residentIds.size()) {
            throw badGateway("La ubicacion contiene referencias de residentes duplicadas", null);
        }

        List<CharacterDto> residents = new ArrayList<>();
        for (int start = 0; start < residentIds.size(); start += RESIDENT_BATCH_SIZE) {
            int end = Math.min(start + RESIDENT_BATCH_SIZE, residentIds.size());
            residents.addAll(fetchResidents(residentIds.subList(start, end)));
        }
        ResidentStatusResponse counts = countStatuses(residents);
        return new LocationCensusResponse(
                location.id(), location.name(), location.type(), location.dimension(),
                location.residents().size(), counts
        );
    }

    private LocationDto fetchLocation(int id) {
        LocationDto location;
        try {
            location = apiClient.getLocationById(id);
        } catch (RestClientException exception) {
            if (exception instanceof RestClientResponseException response
                    && response.getStatusCode().value() == 404) {
                throw new LocationNotFoundException(id);
            }
            throw badGateway("Fallo la consulta de ubicacion", exception);
        }
        if (location == null || location.id() != id || location.name() == null
                || location.type() == null || location.dimension() == null || location.residents() == null) {
            throw badGateway("La API devolvio una ubicacion incompleta o incorrecta", null);
        }
        return location;
    }

    private static int extractCharacterId(String reference) {
        try {
            if (reference != null) {
                URI uri = URI.create(reference);
                if (uri.getRawPath() != null) {
                    var match = CHARACTER_PATH.matcher(uri.getRawPath());
                    if (match.matches()) {
                        int id = Integer.parseInt(match.group(1));
                        if (id > 0) {
                            return id;
                        }
                    }
                }
            }
        } catch (IllegalArgumentException exception) {
            throw badGateway("Referencia de residente invalida", exception);
        }
        throw badGateway("Referencia de residente invalida", null);
    }

    private List<CharacterDto> fetchResidents(List<Integer> ids) {
        List<CharacterDto> characters;
        try {
            characters = apiClient.getCharactersByIds(ids);
        } catch (RestClientException exception) {
            throw badGateway("Fallo la consulta de residentes", exception);
        }
        Set<Integer> missing = new HashSet<>(ids);
        if (characters == null) {
            throw badGateway("La API devolvio un grupo de residentes incompleto", null);
        }
        for (CharacterDto character : characters) {
            if (character == null || !missing.remove(character.id())) {
                throw badGateway("La API devolvio un residente duplicado o no solicitado", null);
            }
        }
        if (!missing.isEmpty()) {
            throw badGateway("La API devolvio un grupo de residentes incompleto", null);
        }
        return characters;
    }

    private static ResidentStatusResponse countStatuses(List<CharacterDto> residents) {
        int alive = 0;
        int dead = 0;
        int unknown = 0;
        for (CharacterDto resident : residents) {
            switch (resident.status()) {
                case "Alive" -> alive++;
                case "Dead" -> dead++;
                case "unknown" -> unknown++;
                case null, default -> throw badGateway("La API devolvio un estado de residente invalido", null);
            }
        }
        return new ResidentStatusResponse(alive, dead, unknown);
    }

    private static ResponseStatusException badGateway(String reason, Throwable cause) {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, reason, cause);
    }
}
