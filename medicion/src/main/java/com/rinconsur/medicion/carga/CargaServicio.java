package com.rinconsur.medicion.carga;

import com.rinconsur.medicion.dto.CargaPeticion;
import com.rinconsur.medicion.dto.CargaVista;
import com.rinconsur.medicion.excepcion.ErrorDeNegocio;
import com.rinconsur.medicion.model.ConteoIngreso;
import com.rinconsur.medicion.model.TransaccionBloque;
import com.rinconsur.medicion.repository.ConteoRepositorio;
import com.rinconsur.medicion.repository.TransaccionRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class CargaServicio {

    private final ConteoRepositorio conteos;
    private final TransaccionRepositorio transacciones;

    public CargaServicio(ConteoRepositorio conteos, TransaccionRepositorio transacciones) {
        this.conteos = conteos;
        this.transacciones = transacciones;
    }

    @Transactional(readOnly = true)
    public CargaVista leer(LocalDate fecha) {
        Map<Integer, Integer> ingresos = new TreeMap<>();
        Map<Integer, Map<Integer, Integer>> detalle = new TreeMap<>();
        for (ConteoIngreso c : conteos.findByFechaOrderByIdBloqueAsc(fecha)) {
            ingresos.merge(c.getIdBloque(), c.getCantidad(), Integer::sum);
            if (c.getIdAcceso() != null) {
                detalle.computeIfAbsent(c.getIdBloque(), k -> new LinkedHashMap<>())
                    .merge(c.getIdAcceso(), c.getCantidad(), Integer::sum);
            }
        }
        Map<Integer, Integer> boletas = new TreeMap<>();
        for (TransaccionBloque t : transacciones.findByFechaOrderByIdBloqueAsc(fecha)) {
            boletas.merge(t.getIdBloque(), t.getCantidad(), Integer::sum);
        }
        List<CargaVista.BloqueCargado> bloques = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : ingresos.entrySet()) {
            bloques.add(new CargaVista.BloqueCargado(
                e.getKey(), e.getValue(), boletas.getOrDefault(e.getKey(), 0),
                detalle.getOrDefault(e.getKey(), Map.of())
            ));
        }
        for (Map.Entry<Integer, Integer> e : boletas.entrySet()) {
            boolean yaEsta = bloques.stream().anyMatch(b -> b.idBloque().equals(e.getKey()));
            if (!yaEsta) {
                bloques.add(new CargaVista.BloqueCargado(e.getKey(), 0, e.getValue(), Map.of()));
            }
        }
        return new CargaVista(fecha.toString(), bloques);
    }

    @Transactional
    public CargaVista guardar(LocalDate fecha, CargaPeticion peticion, Integer idUsuario) {
        if (fecha.isAfter(LocalDate.now())) {
            throw ErrorDeNegocio.invalido("No se puede cargar un día que todavía no pasa.");
        }
        if (idUsuario == null) {
            throw ErrorDeNegocio.invalido("Falta saber quién carga el día.");
        }
        for (CargaPeticion.BloquePeticion b : peticion.bloques()) {
            if (b.detalle() != null && !b.detalle().isEmpty()) {
                int suma = b.detalle().values().stream().filter(v -> v != null).mapToInt(Integer::intValue).sum();
                int total = b.ingresos() == null ? 0 : b.ingresos();
                if (suma != total) {
                    throw ErrorDeNegocio.invalido(
                        "El detalle por acceso del bloque " + b.idBloque() + " suma " + suma + " y el total es " + total + ".");
                }
            }
        }

        conteos.deleteByFecha(fecha);
        transacciones.deleteByFecha(fecha);

        for (CargaPeticion.BloquePeticion b : peticion.bloques()) {
            if (b.detalle() != null && !b.detalle().isEmpty()) {
                for (Map.Entry<Integer, Integer> d : b.detalle().entrySet()) {
                    if (d.getValue() == null) {
                        continue;
                    }
                    conteos.save(conteo(fecha, b.idBloque(), d.getKey(), d.getValue(), idUsuario));
                }
            } else if (b.ingresos() != null) {
                conteos.save(conteo(fecha, b.idBloque(), null, b.ingresos(), idUsuario));
            }
            if (b.boletas() != null) {
                TransaccionBloque t = new TransaccionBloque();
                t.setFecha(fecha);
                t.setIdBloque(b.idBloque());
                t.setCantidad(b.boletas());
                t.setIdUsuarioCarga(idUsuario);
                transacciones.save(t);
            }
        }
        return leer(fecha);
    }

    private ConteoIngreso conteo(LocalDate fecha, Integer idBloque, Integer idAcceso, Integer cantidad, Integer idUsuario) {
        ConteoIngreso c = new ConteoIngreso();
        c.setFecha(fecha);
        c.setIdBloque(idBloque);
        c.setIdAcceso(idAcceso);
        c.setCantidad(cantidad);
        c.setIdUsuarioCarga(idUsuario);
        return c;
    }
}
