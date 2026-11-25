package com.rinconsur.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record CambioClavePeticion(
    @NotBlank(message = "Escribe la clave nueva.") String claveNueva
) { }
