package com.rinconsur.medicion.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReporteDto(
    Meta meta,
    List<Mes> meses,
    List<Hora> horas,
    List<Grupo> porRango,
    List<Grupo> porCompania,
    List<Grupo> compras
) {
    public record Meta(int anio, int mes, BigDecimal objetivo, BigDecimal actual, int dias) { }

    public record Mes(String mes, long ingresos, long boletas, BigDecimal conversion, int dias) { }

    public record Hora(int idBloque, long ingresos, long transito, long medidos, long bloques) { }

    public record Grupo(String etiqueta, long cantidad, BigDecimal porcentaje) { }
}
