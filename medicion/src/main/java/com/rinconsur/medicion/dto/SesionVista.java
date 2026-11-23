package com.rinconsur.medicion.dto;

import com.rinconsur.medicion.model.SesionObservacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record SesionVista(
    Integer id,
    String codigo,
    Integer idAcceso,
    Integer idBloque,
    LocalDate fecha,
    LocalTime horaInicio,
    LocalTime horaFin,
    String estado,
    String observador,
    Integer idObservador,
    LocalDateTime inicioReal,
    LocalDateTime finReal,
    long registros
) {
    public static SesionVista de(SesionObservacion s, long registros) {
        return new SesionVista(
            s.getId(), s.getCodigo(), s.getIdAcceso(), s.getIdBloque(), s.getFecha(),
            s.getHoraInicioProg(), s.getHoraFinProg(), s.getEstado().getNombre(),
            s.getObservadorNombre(), s.getIdObservador(), s.getInicioReal(), s.getFinReal(), registros
        );
    }
}
