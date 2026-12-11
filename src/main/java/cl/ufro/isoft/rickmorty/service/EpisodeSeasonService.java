package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.EpisodePage;
import cl.ufro.isoft.rickmorty.dto.EpisodeResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EpisodeSeasonService {

    private static final String FIRST_PAGE = "https://rickandmortyapi.com/api/episode/?episode={s}";
    private static final int MIN_SEASON = 1;
    private static final int MAX_SEASON = 5;

    private final RestClient client = RestClient.create();
    private final Map<Integer, List<EpisodeResponse>> cache = new ConcurrentHashMap<>();

    public List<EpisodeResponse> getBySeason(String season) {
        int number = parseSeason(season);

        List<EpisodeResponse> cached = cache.get(number);
        if (cached != null) return cached;

        List<EpisodeResponse> result = compute(number, season);
        cache.put(number, result);
        return result;
    }

    private List<EpisodeResponse> compute(int number, String rawSeason) {
        String prefix = String.format("S%02d", number);   // S01, S02, ...
        List<EpisodeResponse> episodes = new ArrayList<>();

        EpisodePage page = fetch(client.get().uri(FIRST_PAGE, prefix), rawSeason);

        while (page != null) {
            for (EpisodePage.Episode e : page.results()) {
                if (!e.episode().startsWith(prefix)) continue;
                episodes.add(new EpisodeResponse(
                        e.episode(), e.name(), e.airDate(), e.characters().size()));
            }

            String next = page.info().next();
            page = (next == null) ? null : fetch(client.get().uri(URI.create(next)), rawSeason);
        }

        if (episodes.isEmpty()) throw notFound(rawSeason);
        return episodes;
    }

    private int parseSeason(String season) {
        try {
            int n = Integer.parseInt(season);
            if (n < MIN_SEASON || n > MAX_SEASON) throw notFound(season);
            return n;
        } catch (NumberFormatException e) {
            throw notFound(season);
        }
    }

    private EpisodePage fetch(RestClient.RequestHeadersSpec<?> request, String season) {
        try {
            return request.retrieve().body(EpisodePage.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw notFound(season);
        }
    }

    private ResponseStatusException notFound(String season) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Temporada '" + season + "' no encontrada. Temporadas válidas: 1, 2, 3, 4, 5");
    }
}
