package com.rinconsur.medicion.evento;

import com.rinconsur.medicion.dto.EventoPeticion;
import com.rinconsur.medicion.dto.EventoVista;
import com.rinconsur.medicion.excepcion.ErrorDeNegocio;
import com.rinconsur.medicion.model.EventoDia;
import com.rinconsur.medicion.repository.EventoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventoServicio {

    private final EventoRepositorio eventos;

    public EventoServicio(EventoRepositorio eventos) {
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<EventoVista> deFecha(LocalDate fecha) {
        return eventos
            .findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdAsc(fecha, fecha)
            .stream().map(this::vista).toList();
    }

    @Transactional
    public EventoVista registrar(EventoPeticion peticion, Integer idUsuario) {
        if (idUsuario == null) {
            throw ErrorDeNegocio.invalido("Falta saber quién registra el evento.");
        }
        if (peticion.fechaFin().isBefore(peticion.fechaInicio())) {
            throw ErrorDeNegocio.invalido("El evento no puede terminar antes de empezar.");
        }
        EventoDia evento = new EventoDia();
        evento.setCodigo("T" + System.nanoTime() % 100000);
        evento.setFechaInicio(peticion.fechaInicio());
        evento.setFechaFin(peticion.fechaFin());
        evento.setIdTipoEvento(peticion.idTipoEvento());
        evento.setIdAcceso(peticion.idAcceso());
        evento.setDescripcion(peticion.descripcion().trim());
        evento.setIdUsuarioRegistra(idUsuario);
        evento.setAnulado(Boolean.FALSE);
        eventos.saveAndFlush(evento);
        evento.setCodigo(String.format("E-%04d", evento.getId()));
        eventos.save(evento);
        return vista(evento);
    }

    @Transactional
    public EventoVista anular(String codigo, String motivo, Integer idUsuario) {
        EventoDia evento = eventos.findByCodigo(codigo)
            .orElseThrow(() -> ErrorDeNegocio.noEncontrado("No existe el evento " + codigo + "."));
        if (Boolean.TRUE.equals(evento.getAnulado())) {
            return vista(evento);
        }
        if (idUsuario == null) {
            throw ErrorDeNegocio.invalido("Falta saber quién anula el evento.");
        }
        evento.setAnulado(Boolean.TRUE);
        evento.setMotivoAnulacion(motivo.trim());
        evento.setIdUsuarioAnula(idUsuario);
        evento.setFechaAnulacion(LocalDateTime.now());
        eventos.save(evento);
        return vista(evento);
    }

    private EventoVista vista(EventoDia e) {
        return new EventoVista(
            e.getId(), e.getCodigo(), e.getFechaInicio(), e.getFechaFin(), e.getIdTipoEvento(),
            e.getIdAcceso(), e.getDescripcion(), e.getIdUsuarioRegistra(),
            e.getFechaRegistro() == null ? null : e.getFechaRegistro().toLocalTime(),
            Boolean.TRUE.equals(e.getAnulado()), e.getMotivoAnulacion()
        );
    }
}
