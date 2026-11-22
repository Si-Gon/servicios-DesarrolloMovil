package com.rinconsur.medicion.catalogo;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "catalogos")
public interface CatalogosCliente {

    @GetMapping("/api/catalogos/accesos")
    List<AccesoDto> accesos();

    @GetMapping("/api/catalogos/bloques")
    List<BloqueDto> bloques();

    record AccesoDto(Integer id, String codigo, String nombre, String ubicacion, String observacion) { }

    record BloqueDto(Integer id, java.time.LocalTime horaInicio, java.time.LocalTime horaFin) { }
}
