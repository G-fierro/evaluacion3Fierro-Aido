package cl.ufro.isoft.rickmorty.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CharacterPage(Info info, List<Character> results) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Info(String next) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Character(int id, String name, String species, List<String> episode) {}
}
