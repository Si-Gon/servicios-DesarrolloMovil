package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.NotBlank;

public record AnularPeticion(
    @NotBlank(message = "Escribe el motivo de la anulación.") String motivo,
    String detalle
) { }
