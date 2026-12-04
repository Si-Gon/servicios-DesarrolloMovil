package com.rinconsur.medicion.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record EventoVista(
    Integer id,
    String codigo,
    LocalDate fechaInicio,
    LocalDate fechaFin,
    Integer idTipoEvento,
    Integer idAcceso,
    String descripcion,
    Integer idUsuarioRegistra,
    LocalTime horaRegistro,
    boolean anulado,
    String motivoAnulacion
) { }
