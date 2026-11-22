package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record ProgramarSesionPeticion(
    @NotNull(message = "Indica el acceso de la sesión.") Integer idAcceso,
    @NotNull(message = "Indica la fecha de la sesión.") LocalDate fecha,
    @NotNull(message = "Indica la hora de inicio.") LocalTime horaInicio,
    @NotNull(message = "Indica la hora de término.") LocalTime horaFin,
    @NotNull(message = "Indica quién va a observar.") Integer idObservador,

    String observadorNombre
) { }
