package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.CharacterPage;
import cl.ufro.isoft.rickmorty.dto.SpeciesDominanceResponse;
import cl.ufro.isoft.rickmorty.dto.SpeciesDominanceResponse.PersonajeFrecuente;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SpeciesDominanceService {

    private static final String FIRST_PAGE = "https://rickandmortyapi.com/api/character/?species={s}";

    private final RestClient client = RestClient.create();
    private final Map<String, SpeciesDominanceResponse> cache = new ConcurrentHashMap<>();

    public SpeciesDominanceResponse getDominance(String species) {
        SpeciesDominanceResponse cached = cache.get(species.toLowerCase());
        if (cached != null) return cached;

        SpeciesDominanceResponse result = compute(species);
        cache.put(species.toLowerCase(), result);  
        return result;
    }

    private SpeciesDominanceResponse compute(String species) {
        int total = 0;
        int bestId = -1, bestEpisodes = -1;
        String bestName = null;
        String realSpecies = species;

        CharacterPage page = fetch(client.get().uri(FIRST_PAGE, species), species);

        while (page != null) {
            for (CharacterPage.Character c : page.results()) {
                if (!c.species().equalsIgnoreCase(species)) continue;

                total++;
                realSpecies = c.species();
                int eps = c.episode().size();
                if (eps > bestEpisodes || (eps == bestEpisodes && c.id() < bestId)) {
                    bestId = c.id();
                    bestEpisodes = eps;
                    bestName = c.name();
                }
            }

            String next = page.info().next();
            page = (next == null) ? null : fetch(client.get().uri(URI.create(next)), species);
        }

        if (total == 0) throw notFound(species);

        return new SpeciesDominanceResponse(
                realSpecies, total, new PersonajeFrecuente(bestId, bestName, bestEpisodes));
    }

    private CharacterPage fetch(RestClient.RequestHeadersSpec<?> request, String species) {
        try {
            return request.retrieve().body(CharacterPage.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw notFound(species);  
        }
    }

    private ResponseStatusException notFound(String species) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Especie '" + species + "' no encontrada");
    }
}