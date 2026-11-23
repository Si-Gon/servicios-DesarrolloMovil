package com.rinconsur.medicion.dto;

public record SupervisorVista(
    Integer idSupervisor,
    long programadas,
    long pendientes,
    long validadas,
    long rechazadas
) {
    public static SupervisorVista de(Object[] fila) {
        return new SupervisorVista(
            ((Number) fila[0]).intValue(),
            ((Number) fila[1]).longValue(),
            ((Number) fila[2]).longValue(),
            ((Number) fila[3]).longValue(),
            ((Number) fila[4]).longValue()
        );
    }
}
