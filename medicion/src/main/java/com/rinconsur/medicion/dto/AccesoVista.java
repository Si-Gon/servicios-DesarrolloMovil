package com.rinconsur.medicion.dto;

// Una fila del desglose: la puerta y sus números. El código y el nombre del acceso (A1, "Acceso
// principal") viven en el servicio de catálogos y la app ya los tiene: mandarlos otra vez sería el
// mismo dato escrito en dos lugares.
public record AccesoVista(
    Integer idAcceso,
    long ingresos,
    Long transito,
    String origen
) { }
