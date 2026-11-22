package com.rinconsur.medicion.dto;

import java.math.BigDecimal;

public record IndicadorDiaVista(
    String desde,
    String hasta,
    String tipoDia,
    long ingresos,
    long transacciones,
    BigDecimal conversionBruta,
    String dia,
    BigDecimal transito,
    BigDecimal flujoSinTransito,
    BigDecimal conversionSinTransito,
    int medidos,
    int estimados,
    int sinInformacion
) { }
