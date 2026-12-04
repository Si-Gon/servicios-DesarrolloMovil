package com.rinconsur.medicion.controller;

import com.rinconsur.medicion.carga.CargaServicio;
import com.rinconsur.medicion.dto.CargaPeticion;
import com.rinconsur.medicion.dto.CargaVista;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/carga")
@Tag(name = "Carga del día", description = "Los ingresos por acceso y las boletas por bloque")
public class CargaController {

    private final CargaServicio servicio;

    public CargaController(CargaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/{fecha}")
    @Operation(summary = "La carga registrada de un día")
    public CargaVista leer(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.leer(fecha);
    }

    @PutMapping("/{fecha}")
    @Operation(summary = "Guarda la carga del día; si ya había, la corrige")
    public CargaVista guardar(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                              @Valid @RequestBody CargaPeticion peticion,
                              @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return servicio.guardar(fecha, peticion, idUsuario);
    }
}
