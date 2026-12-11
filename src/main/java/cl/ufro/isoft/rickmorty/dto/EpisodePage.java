package cl.ufro.isoft.rickmorty.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EpisodePage(Info info, List<Episode> results) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Info(String next) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Episode(
            int id,
            String name,
            @JsonProperty("air_date") String airDate,
            String episode,
            List<String> characters) {}
}