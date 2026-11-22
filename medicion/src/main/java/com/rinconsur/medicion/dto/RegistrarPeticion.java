package com.rinconsur.medicion.dto;

import jakarta.validation.constraints.NotNull;

public record RegistrarPeticion(
    @NotNull(message = "Indica la sesión.") Integer idSesion,
    @NotNull(message = "Indica la clasificación.") Integer idClasificacion,
    @NotNull(message = "Indica el rango etario.") Integer idRango,
    @NotNull(message = "Indica el tipo de compañía.") Integer idTipoCompania,
    Boolean comprasOtraTienda,
    Integer idAccesoDestino,

    java.time.LocalDateTime fechaHora
) { }
