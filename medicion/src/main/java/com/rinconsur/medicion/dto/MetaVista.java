package com.rinconsur.medicion.dto;

import java.math.BigDecimal;

public record MetaVista(
    Integer anio,
    Integer mes,
    BigDecimal porcentaje
) { }
