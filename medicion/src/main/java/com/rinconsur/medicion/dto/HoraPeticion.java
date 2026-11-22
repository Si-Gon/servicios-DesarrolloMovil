package com.rinconsur.medicion.dto;

import java.time.LocalTime;

public record HoraPeticion(LocalTime hora) {

    public LocalTime oAhora() {
        return hora == null ? LocalTime.now().withSecond(0).withNano(0) : hora;
    }
}
