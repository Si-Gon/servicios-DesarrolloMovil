package com.rinconsur.medicion.dto;

import java.time.LocalDate;

public record PersonalVista(
    Integer idObservador,
    String observador,
    long sesiones,
    long cerradas,
    long validadas,
    long rechazadas,
    long registros,
    long transito,
    LocalDate ultimaFecha
) {
    public static PersonalVista de(Object[] fila) {
        return new PersonalVista(
            ((Number) fila[0]).intValue(),
            (String) fila[1],
            ((Number) fila[2]).longValue(),
            ((Number) fila[3]).longValue(),
            ((Number) fila[4]).longValue(),
            ((Number) fila[5]).longValue(),
            ((Number) fila[6]).longValue(),
            ((Number) fila[7]).longValue(),
            fila[8] == null ? null : switch (fila[8]) {
                case java.time.LocalDate fecha -> fecha;
                case java.sql.Date fecha -> fecha.toLocalDate();
                default -> java.time.LocalDate.parse(fila[8].toString());
            }
        );
    }
}
