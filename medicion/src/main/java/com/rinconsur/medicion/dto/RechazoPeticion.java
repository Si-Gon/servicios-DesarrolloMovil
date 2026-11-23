package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.NotBlank;

public record RechazoPeticion(
    @NotBlank(message = "Escribe el motivo del rechazo.") String motivo,
    String detalle
) { }
