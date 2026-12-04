package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MetaPeticion(
    @NotNull(message = "Falta el porcentaje de la meta.")
    @DecimalMin(value = "0.1", message = "La meta tiene que ser mayor que cero.")
    @DecimalMax(value = "100.0", message = "La meta no puede pasar de 100 por ciento.")
    BigDecimal porcentaje
) { }
