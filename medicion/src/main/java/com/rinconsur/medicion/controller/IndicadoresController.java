package com.rinconsur.medicion.controller;

import com.rinconsur.medicion.dto.AccesoVista;
import com.rinconsur.medicion.dto.IndicadorDiaVista;
import com.rinconsur.medicion.dto.MedicionVista;
import com.rinconsur.medicion.repository.IndicadorRepositorio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/indicadores")
@Tag(name = "Indicadores", description = "Los números del día, leídos de las vistas")
public class IndicadoresController {

    private final IndicadorRepositorio indicadores;

    public IndicadoresController(IndicadorRepositorio indicadores) {
        this.indicadores = indicadores;
    }

    @GetMapping("/{fecha}")
    @Operation(summary = "Conversión y tránsito de un día; 204 si la tienda no cargó sus cifras")
    public ResponseEntity<IndicadorDiaVista> delDia(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        List<Object[]> filas = indicadores.filaDelDia(fecha);
        if (filas.isEmpty()) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(aVistaDelDia(filas.get(0), fecha));
    }

    @GetMapping
    @Operation(summary = "Agregado por tipo de día (Habil o Fin de semana), opcionalmente de una semana")
    public ResponseEntity<IndicadorDiaVista> delTipo(
        @RequestParam String tipoDia,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {

        LocalDate inicio = desde == null ? LocalDate.of(1900, 1, 1) : desde;
        LocalDate fin = hasta == null ? LocalDate.of(2999, 12, 31) : hasta;
        List<Object[]> filas = indicadores.filaDelTipo(tipoDia, inicio, fin);
        if (filas.isEmpty()) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(aVista(filas.get(0)));
    }

    @GetMapping("/medicion")
    @Operation(summary = "Personas y bloques medidos de un tipo de día, opcionalmente de una semana")
    public MedicionVista medicion(
        @RequestParam String tipoDia,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        LocalDate inicio = desde == null ? LocalDate.of(1900, 1, 1) : desde;
        LocalDate fin = hasta == null ? LocalDate.of(2999, 12, 31) : hasta;
        List<Object[]> filas = indicadores.medicionDelPeriodo(tipoDia, inicio, fin);
        if (filas.isEmpty()) return new MedicionVista(0, 0, 0, 0);
        Object[] f = filas.get(0);
        return new MedicionVista(
            f[0] == null ? 0 : ((Number) f[0]).longValue(),
            f[1] == null ? 0 : ((Number) f[1]).intValue(),
            f[2] == null ? 0 : ((Number) f[2]).intValue(),
            f[3] == null ? 0 : ((Number) f[3]).intValue()
        );
    }

    @GetMapping("/accesos")
    @Operation(summary = "El desglose por acceso de un tipo de día, opcionalmente de una semana")
    public List<AccesoVista> accesosDelTipo(
        @RequestParam String tipoDia,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        LocalDate inicio = desde == null ? LocalDate.of(1900, 1, 1) : desde;
        LocalDate fin = hasta == null ? LocalDate.of(2999, 12, 31) : hasta;
        return aAccesos(indicadores.accesosDelTipo(tipoDia, inicio, fin));
    }

    @GetMapping("/{fecha}/accesos")
    @Operation(summary = "El desglose por acceso de un día: cuánto entró y cuánto tránsito se midió en cada puerta")
    public List<AccesoVista> accesosDelDia(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return aAccesos(indicadores.accesosDelDia(fecha));
    }

    @GetMapping("/pendientes/{fecha}")
    @Operation(summary = "Bloques con ingresos cargados que todavía no tienen sesión validada")
    public List<Map<String, Object>> pendientes(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return indicadores.pendientesDeMedir(fecha).stream().map(f -> Map.of(
            "fecha", String.valueOf(f[1]),
            "idAcceso", f[0] == null ? 0 : f[0],
            "idBloque", f[2],
            "ultimaSesionValida", f[3] == null ? "" : String.valueOf(f[3]),
            "diasSinMedir", f[4] == null ? 0 : f[4],
            "semanasSinMedir", f[5] == null ? 0.0 : f[5]
        )).toList();
    }

    private List<AccesoVista> aAccesos(List<Object[]> filas) {
        return filas.stream().map(f -> new AccesoVista(
            f[0] == null ? 0 : ((Number) f[0]).intValue(),
            f[1] == null ? 0L : ((Number) f[1]).longValue(),
            f[2] == null ? null : ((Number) f[2]).longValue(),
            String.valueOf(f[3])
        )).toList();
    }

    private IndicadorDiaVista aVista(Object[] f) {
        return new IndicadorDiaVista(
            String.valueOf(f[0]), String.valueOf(f[1]), String.valueOf(f[2]),
            ((Number) f[3]).longValue(), ((Number) f[4]).longValue(),
            (BigDecimal) f[5], String.valueOf(f[6]), (BigDecimal) f[7], (BigDecimal) f[8],
            (BigDecimal) f[9], ((Number) f[10]).intValue(), ((Number) f[11]).intValue(),
            ((Number) f[12]).intValue()
        );
    }

    private IndicadorDiaVista aVistaDelDia(Object[] f, LocalDate fecha) {
        return new IndicadorDiaVista(
            fecha.toString(), fecha.toString(),

            String.valueOf(f[1]),
            ((Number) f[2]).longValue(), ((Number) f[3]).longValue(),
            (BigDecimal) f[4], String.valueOf(f[5]), (BigDecimal) f[6], (BigDecimal) f[7],
            (BigDecimal) f[8], ((Number) f[9]).intValue(), ((Number) f[10]).intValue(),
            ((Number) f[11]).intValue()
        );
    }
}
