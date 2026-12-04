package com.rinconsur.usuarios.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record PreguntasUsuarioPeticion(
    @NotEmpty(message = "Elige al menos una pregunta de seguridad.")
    @Valid List<Respuesta> respuestas
) {
    public record Respuesta(
        @NotNull(message = "Falta la pregunta.") Integer idPregunta,
        @NotBlank(message = "Escribe la respuesta.") String respuesta
    ) { }
}
