package com.rinconsur.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RecuperarPeticion(
    @NotBlank(message = "Falta el RUT.") String rut,
    @NotNull(message = "Faltan las respuestas de seguridad.") List<Respuesta> respuestas,
    @NotBlank(message = "Escribe la clave nueva.") String claveNueva
) {
    public record Respuesta(
        @NotNull(message = "Falta la pregunta.") Integer idPregunta,
        @NotBlank(message = "Escribe la respuesta.") String respuesta
    ) { }
}
