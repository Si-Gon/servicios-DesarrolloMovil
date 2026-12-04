package com.rinconsur.medicion.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record CargaPeticion(
    @NotEmpty(message = "Falta la carga del día.")
    @Valid List<BloquePeticion> bloques
) {
    public record BloquePeticion(
        @NotNull(message = "Falta el bloque.")
        Integer idBloque,
        @Min(value = 0, message = "Los ingresos no pueden ser negativos.")
        Integer ingresos,
        @Min(value = 0, message = "Las boletas no pueden ser negativas.")
        Integer boletas,
        Map<Integer, Integer> detalle
    ) { }
}
