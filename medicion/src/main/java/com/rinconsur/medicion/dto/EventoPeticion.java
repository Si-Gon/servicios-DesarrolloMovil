package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EventoPeticion(
    @NotNull(message = "Falta la fecha del evento.") LocalDate fechaInicio,
    @NotNull(message = "Falta la fecha de término del evento.") LocalDate fechaFin,
    @NotNull(message = "Falta el tipo de evento.") Integer idTipoEvento,
    Integer idAcceso,
    @NotBlank(message = "Cuenta qué pasó en el evento.")
    @Size(min = 10, max = 200, message = "La descripción tiene que explicar qué pasó.")
    String descripcion
) { }
