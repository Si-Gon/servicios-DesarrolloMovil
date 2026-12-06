package com.rinconsur.medicion.sesion;

import com.rinconsur.medicion.catalogo.CatalogoServicio;
import com.rinconsur.medicion.dto.EditarSesionPeticion;
import com.rinconsur.medicion.dto.ProgramarSesionPeticion;
import com.rinconsur.medicion.dto.SesionVista;
import com.rinconsur.medicion.excepcion.ErrorDeNegocio;
import com.rinconsur.medicion.model.SesionObservacion;
import com.rinconsur.medicion.repository.EstadoSesionRepositorio;
import com.rinconsur.medicion.repository.RegistroRepositorio;
import com.rinconsur.medicion.repository.SesionRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class SesionServicio {

    private static final int MINIMO_REGISTROS = 30;

    private final SesionRepositorio sesiones;
    private final RegistroRepositorio registros;
    private final EstadoSesionRepositorio estados;
    private final CatalogoServicio catalogo;
    private final java.time.Clock reloj;

    @org.springframework.beans.factory.annotation.Autowired
    public SesionServicio(SesionRepositorio sesiones, RegistroRepositorio registros,
                          EstadoSesionRepositorio estados, CatalogoServicio catalogo) {
        this(sesiones, registros, estados, catalogo, java.time.Clock.systemDefaultZone());
    }

    public SesionServicio(SesionRepositorio sesiones, RegistroRepositorio registros,
                          EstadoSesionRepositorio estados, CatalogoServicio catalogo,
                          java.time.Clock reloj) {
        this.sesiones = sesiones;
        this.registros = registros;
        this.estados = estados;
        this.catalogo = catalogo;
        this.reloj = reloj;
    }

    private void exigirFechaProgramable(java.time.LocalDate fecha) {
        java.time.LocalDate hoy = java.time.LocalDate.now(reloj);
        if (fecha.isBefore(hoy)) {
            throw ErrorDeNegocio.invalido(
                "No se puede programar una sesión para un día que ya pasó. Hoy es " + hoy + ".");
        }
        if (fecha.isAfter(hoy.plusDays(30))) {
            throw ErrorDeNegocio.invalido(
                "No se puede programar con más de treinta días de anticipación.");
        }
    }

    @Transactional
    public SesionVista programar(ProgramarSesionPeticion peticion, Integer idProgramador) {
        if (idProgramador == null) {
            throw ErrorDeNegocio.invalido("Falta la identidad de quien programa la sesión.");
        }
        if (!peticion.horaFin().isAfter(peticion.horaInicio())) {
            throw ErrorDeNegocio.invalido("La hora de término tiene que ser posterior a la de inicio.");
        }
        exigirFechaProgramable(peticion.fecha());
        catalogo.exigirAcceso(peticion.idAcceso());
        Integer idBloque = catalogo.bloqueDe(peticion.horaInicio());

        SesionObservacion s = new SesionObservacion();
        s.setCodigo(siguienteCodigo());
        s.setIdAcceso(peticion.idAcceso());
        s.setFecha(peticion.fecha());
        s.setHoraInicioProg(peticion.horaInicio());
        s.setHoraFinProg(peticion.horaFin());
        s.setIdBloque(idBloque);
        s.setIdObservador(peticion.idObservador());
        s.setObservadorNombre(peticion.observadorNombre());
        s.setIdProgramador(idProgramador);
        s.setEstado(estado("Programada"));
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, 0);
    }

    @Transactional
    public SesionVista editar(Integer id, EditarSesionPeticion peticion, Integer idUsuario) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "Programada", "Solo se edita una sesión programada.");
        if (idUsuario != null && !idUsuario.equals(s.getIdProgramador())) {
            throw ErrorDeNegocio.prohibido("Solo quien programó la sesión puede cambiarla.");
        }
        if (!peticion.horaFin().isAfter(peticion.horaInicio())) {
            throw ErrorDeNegocio.invalido("La hora de término tiene que ser posterior a la de inicio.");
        }
        long minutos = java.time.Duration.between(peticion.horaInicio(), peticion.horaFin()).toMinutes();
        if (minutos < 30 || minutos > 60) {
            throw ErrorDeNegocio.invalido("La sesión debe durar entre 30 y 60 minutos.");
        }
        catalogo.exigirAcceso(peticion.idAcceso());
        boolean cruza = sesiones.findByFechaOrderByHoraInicioProgAsc(s.getFecha()).stream()
            .filter(otra -> !otra.getId().equals(s.getId()))
            .anyMatch(otra -> (otra.getIdAcceso().equals(peticion.idAcceso())
                    || otra.getIdObservador().equals(peticion.idObservador()))
                && otra.getHoraInicioProg().isBefore(peticion.horaFin())
                && otra.getHoraFinProg().isAfter(peticion.horaInicio()));
        if (cruza) {
            throw ErrorDeNegocio.conflicto("Ese horario se cruza con otra sesión del mismo acceso u observador.");
        }
        s.setIdAcceso(peticion.idAcceso());
        s.setHoraInicioProg(peticion.horaInicio());
        s.setHoraFinProg(peticion.horaFin());
        s.setIdBloque(catalogo.bloqueDe(peticion.horaInicio()));
        s.setIdObservador(peticion.idObservador());
        s.setObservadorNombre(peticion.observadorNombre());
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, registros.countByIdSesionAndAnuladoFalse(id));
    }

    @Transactional
    public void borrar(Integer id) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "Programada",
            "Solo se elimina una sesión que no se ha iniciado. Si ya se ejecutó, recházala para dejar el motivo.");
        long cargados = registros.countByIdSesionAndAnuladoFalse(id);
        if (cargados > 0) {
            throw ErrorDeNegocio.conflicto(
                "La sesión ya tiene " + cargados + " registro(s) cargados; no se puede eliminar.");
        }
        sesiones.delete(s);
    }

    @Transactional
    public SesionVista iniciar(Integer id, Integer idObservador, LocalTime hora) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "Programada", "Solo se inicia una sesión programada.");
        if (idObservador != null && !idObservador.equals(s.getIdObservador())) {
            throw ErrorDeNegocio.prohibido("Esta sesión está asignada a otra persona.");
        }
        Integer idEstadoEnCurso = estado("En curso").getId();
        boolean yaTieneOtra = sesiones.findByEstadoIdOrderByFechaAscHoraInicioProgAsc(idEstadoEnCurso).stream()
            .anyMatch(otra -> !otra.getId().equals(id) && otra.getIdObservador().equals(s.getIdObservador()));
        if (yaTieneOtra) {
            throw ErrorDeNegocio.conflicto(
                "Esta persona ya tiene una sesión en curso. Ciérrala antes de iniciar otra.");
        }
        s.setEstado(estado("En curso"));
        s.setInicioReal(LocalDateTime.of(s.getFecha(), hora));
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, registros.countByIdSesionAndAnuladoFalse(id));
    }

    @Transactional
    public SesionVista cerrar(Integer id, Integer idObservador, LocalTime hora) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "En curso", "Solo se cierra una sesión en curso.");
        if (idObservador != null && !idObservador.equals(s.getIdObservador())) {
            throw ErrorDeNegocio.prohibido("Esta sesión está asignada a otra persona.");
        }
        long validos = registros.countByIdSesionAndAnuladoFalse(id);
        if (validos < MINIMO_REGISTROS) {
            throw ErrorDeNegocio.invalido("La sesión tiene " + validos + " registros y el mínimo es "
                + MINIMO_REGISTROS + ". Sigue midiendo o anula la sesión.");
        }
        s.setEstado(estado("Finalizada"));
        s.setFinReal(LocalDateTime.of(s.getFecha(), hora));
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, validos);
    }

    @Transactional
    public SesionVista validar(Integer id, Integer idRevisor) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "Finalizada", "Solo se valida una sesión cerrada por el observador.");
        if (idRevisor == null) {
            throw ErrorDeNegocio.invalido("Falta la identidad de quien valida la sesión.");
        }
        if (idRevisor.equals(s.getIdObservador())) {
            throw ErrorDeNegocio.prohibido("No puedes validar una sesión que observaste tú.");
        }
        s.setEstado(estado("Validada"));
        s.setIdRevisor(idRevisor);
        s.setFechaRevision(LocalDateTime.now());
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, registros.countByIdSesionAndAnuladoFalse(id));
    }

    @Transactional
    public SesionVista rechazar(Integer id, Integer idRevisor, String motivo) {
        SesionObservacion s = buscar(id);
        exigirEstado(s, "Finalizada", "Solo se rechaza una sesión cerrada por el observador.");
        if (idRevisor == null) {
            throw ErrorDeNegocio.invalido("Falta la identidad de quien rechaza la sesión.");
        }
        if (idRevisor.equals(s.getIdObservador())) {
            throw ErrorDeNegocio.prohibido("No puedes rechazar una sesión que observaste tú.");
        }
        s.setEstado(estado("Rechazada"));
        s.setIdRevisor(idRevisor);
        s.setFechaRevision(LocalDateTime.now());
        s.setMotivoRechazo(motivo);
        SesionObservacion guardada = sesiones.save(s);
        return SesionVista.de(guardada, registros.countByIdSesionAndAnuladoFalse(id));
    }

    @Transactional(readOnly = true)
    public SesionObservacion buscar(Integer id) {
        return sesiones.findById(id)
            .orElseThrow(() -> ErrorDeNegocio.noEncontrado("No existe una sesión con ese identificador."));
    }

    private void exigirEstado(SesionObservacion s, String esperado, String motivo) {
        if (!esperado.equalsIgnoreCase(s.getEstado().getNombre())) {
            throw ErrorDeNegocio.conflicto(motivo + " Ahora está en «" + s.getEstado().getNombre() + "».");
        }
    }

    private com.rinconsur.medicion.model.EstadoSesion estado(String nombre) {
        return estados.findByNombre(nombre)
            .orElseThrow(() -> ErrorDeNegocio.invalido("Falta el estado «" + nombre + "» en la base."));
    }

    private String siguienteCodigo() {
        long siguiente = sesiones.count() + 1;
        String codigo;
        do {
            codigo = String.format("S-%04d", siguiente++);
        } while (sesiones.existsByCodigo(codigo));
        return codigo;
    }
}
