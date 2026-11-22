package com.rinconsur.medicion.dto;

public record AccesoVista(
    Integer idAcceso,
    long ingresos,
    Long transito,
    String origen
) { }
