package cl.ufro.isoft.rickmorty.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SpeciesDominanceResponse(
        String especie,
        @JsonProperty("total_personajes") int totalPersonajes,
        @JsonProperty("personaje_mas_frecuente") PersonajeFrecuente personajeMasFrecuente) {

    public record PersonajeFrecuente(int id, String nombre, int episodios) {}
}
