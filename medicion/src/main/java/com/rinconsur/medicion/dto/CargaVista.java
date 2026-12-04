package com.rinconsur.medicion.dto;

import java.util.List;
import java.util.Map;

public record CargaVista(
    String fecha,
    List<BloqueCargado> bloques
) {
    public record BloqueCargado(
        Integer idBloque,
        Integer ingresos,
        Integer boletas,
        Map<Integer, Integer> detalle
    ) { }
}
