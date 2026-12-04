package com.rinconsur.medicion.controller;

import com.rinconsur.medicion.dto.MetaPeticion;
import com.rinconsur.medicion.dto.MetaVista;
import com.rinconsur.medicion.meta.MetaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metas")
@Tag(name = "Meta de conversión", description = "La meta mensual que fija la jefatura")
public class MetaController {

    private final MetaServicio servicio;

    public MetaController(MetaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/{anio}/{mes}")
    @Operation(summary = "La meta de un mes; si no hay, responde vacío")
    public MetaVista leer(@PathVariable int anio, @PathVariable int mes) {
        return servicio.leer(anio, mes);
    }

    @PutMapping("/{anio}/{mes}")
    @Operation(summary = "Fija o corrige la meta del mes")
    public MetaVista guardar(@PathVariable int anio,
                             @PathVariable int mes,
                             @Valid @RequestBody MetaPeticion peticion,
                             @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return servicio.guardar(anio, mes, peticion.porcentaje(), idUsuario);
    }
}
