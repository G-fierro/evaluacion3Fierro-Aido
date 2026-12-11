package cl.ufro.isoft.rickmorty.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EpisodeResponse(
        String codigo,
        String nombre,
        @JsonProperty("fecha_emision") String fechaEmision,
        @JsonProperty("total_personajes") int totalPersonajes) {}