package com.rinconsur.medicion.controller;

import com.rinconsur.medicion.dto.EventoPeticion;
import com.rinconsur.medicion.dto.EventoVista;
import com.rinconsur.medicion.evento.EventoServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/eventos")
@Tag(name = "Eventos", description = "Lo que cortó la operación de un día")
public class EventoController {

    private final EventoServicio servicio;

    public EventoController(EventoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Los eventos que cubren una fecha")
    public List<EventoVista> deFecha(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.deFecha(fecha);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra un evento y devuelve el código que asigna el servicio")
    public EventoVista registrar(@Valid @RequestBody EventoPeticion peticion,
                                 @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return servicio.registrar(peticion, idUsuario);
    }

    @PatchMapping("/{codigo}/anular")
    @Operation(summary = "Anula un evento con su motivo; no lo borra")
    public EventoVista anular(@PathVariable String codigo,
                              @RequestBody MotivoPeticion peticion,
                              @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return servicio.anular(codigo, peticion.motivo(), idUsuario);
    }

    public record MotivoPeticion(String motivo) { }
}
