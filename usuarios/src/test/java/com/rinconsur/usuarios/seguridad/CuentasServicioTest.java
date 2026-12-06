package com.rinconsur.usuarios.seguridad;

import com.rinconsur.usuarios.dto.CrearUsuarioPeticion;
import com.rinconsur.usuarios.dto.EditarUsuarioPeticion;
import com.rinconsur.usuarios.dto.PreguntasUsuarioPeticion;
import com.rinconsur.usuarios.dto.RecuperarPeticion;
import com.rinconsur.usuarios.dto.UsuarioCreado;
import com.rinconsur.usuarios.dto.UsuarioVista;
import com.rinconsur.usuarios.excepcion.ErrorDeNegocio;
import com.rinconsur.usuarios.model.RespuestaSeguridad;
import com.rinconsur.usuarios.model.Rol;
import com.rinconsur.usuarios.model.Usuario;
import com.rinconsur.usuarios.repository.RespuestaSeguridadRepositorio;
import com.rinconsur.usuarios.repository.RolRepositorio;
import com.rinconsur.usuarios.repository.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Cuentas de la tienda")
class CuentasServicioTest {

    private UsuarioRepositorio usuarios;
    private RolRepositorio roles;
    private CuentasServicio servicio;
    private ClavesServicio claves;
    private RutServicio ruts;
    private RespuestaSeguridadRepositorio respuestas;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepositorio.class);
        roles = mock(RolRepositorio.class);
        claves = new ClavesServicio();
        ruts = new RutServicio();
        respuestas = mock(RespuestaSeguridadRepositorio.class);
        servicio = new CuentasServicio(usuarios, roles, claves, ruts, respuestas);
    }

    private Usuario cuenta(String rol, boolean activo, String clave) {
        Rol r = new Rol();
        r.setId(1);
        r.setCodigo(rol);
        r.setNombre("Jefa de tienda");
        Usuario u = new Usuario();
        u.setId(1);
        u.setRut("15.234.871-1");
        u.setNombres("Carolina");
        u.setApellidoPaterno("Soto");
        u.setGenero("F");
        u.setCargo("Jefa de tienda");
        u.setCorreo("carolina@rinconsur.cl");
        u.setRol(r);
        u.setActivo(activo);
        u.setPasswordHash(claves.hashear("15.234.871-1", clave));
        return u;
    }

    @Test
    void autenticar_conRutYClaveCorrectos_devuelveLaCuenta() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-01", true, "rincon2026")));

        Usuario u = servicio.autenticar("15234871-1", "rincon2026");

        assertThat(u.getId()).isEqualTo(1);
        assertThat(u.getRut()).isEqualTo("15.234.871-1");
    }

    @Test
    void autenticar_conUnRutQueNoExiste_noDiceQueElRutExiste() {
        when(usuarios.findByRut(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.autenticar("15.234.871-1", "rincon2026"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("El RUT o la clave no coinciden.");
    }

    @Test
    void autenticar_conLaClaveDeOtraPersona_noDejaEntrar() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-01", true, "rincon2026")));

        assertThatThrownBy(() -> servicio.autenticar("15.234.871-1", "claveQueNoEs"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("no coinciden");
    }

    @Test
    void autenticar_conLaCuentaDesactivada_loDiceSinPedirLaClaveDeNuevo() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-01", false, "rincon2026")));

        assertThatThrownBy(() -> servicio.autenticar("15.234.871-1", "rincon2026"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("La cuenta está desactivada.");
    }

    @Test
    void autenticar_conUnRutInventado_loRechazaAntesDeConsultarLaBase() {
        assertThatThrownBy(() -> servicio.autenticar("15.234.871-2", "rincon2026"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("El RUT no es válido.");

        verify(usuarios, never()).findByRut(anyString());
    }

    @Test
    void buscar_unaCuentaQueNoExiste_da404ConMotivo() {
        when(usuarios.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.buscar(99))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("No existe una cuenta");
    }

    @Test
    void listar_devuelveLasCuentasComoVistaSinElHashDeLaClave() {
        when(usuarios.findAllByOrderByRolIdAscNombresAsc())
            .thenReturn(List.of(cuenta("P-01", true, "rincon2026")));

        List<UsuarioVista> lista = servicio.listar();

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).nombre()).isEqualTo("Carolina Soto");
        assertThat(lista.get(0).rol()).isEqualTo("P-01");
        assertThat(lista.get(0).correo()).isEqualTo("carolina@rinconsur.cl");
    }

    @Test
    void cambiarClave_conUnaClaveValida_guardaElHashNuevoYQuitaElCambioPendiente() {
        Usuario u = cuenta("P-04", true, "CODIGO24");
        u.setDebeCambiarClave(Boolean.TRUE);
        u.setCodigoVence(LocalDateTime.now().plusDays(3));
        when(usuarios.findByRut("15.234.871-1")).thenReturn(Optional.of(u));

        servicio.cambiarClave("15.234.871-1", "Lucas2026");

        assertThat(claves.verificar("15.234.871-1", "Lucas2026", u.getPasswordHash())).isTrue();
        assertThat(claves.verificar("15.234.871-1", "CODIGO24", u.getPasswordHash())).isFalse();
        assertThat(u.getDebeCambiarClave()).isFalse();
        assertThat(u.getCodigoVence()).isNull();
        verify(usuarios).save(u);
    }

    @Test
    void cambiarClave_conUnaClaveCorta_laRechazaSinGuardar() {
        Usuario u = cuenta("P-04", true, "CODIGO24");
        when(usuarios.findByRut("15.234.871-1")).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> servicio.cambiarClave("15.234.871-1", "Ab1"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("al menos 8 caracteres");

        verify(usuarios, never()).save(any());
    }

    @Test
    void cambiarClave_sinMayuscula_loDiceConSuMotivo() {
        Usuario u = cuenta("P-04", true, "CODIGO24");
        when(usuarios.findByRut("15.234.871-1")).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> servicio.cambiarClave("15.234.871-1", "lucas2026"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("una mayúscula");

        verify(usuarios, never()).save(any());
    }

    @Test
    void cambiarClave_conLaCuentaDesactivada_laRechaza() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-04", false, "CODIGO24")));

        assertThatThrownBy(() -> servicio.cambiarClave("15.234.871-1", "Lucas2026"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("La cuenta está desactivada.");

        verify(usuarios, never()).save(any());
    }

    private CrearUsuarioPeticion peticion(String genero, String rol) {
        return new CrearUsuarioPeticion("17.654.320-5", "Daniela", "Rojas", "Pérez",
            "daniela@rinconsur.cl", "+56912345678", genero, rol);
    }

    @Test
    void crear_unaPersonaNueva_guardaElCargoDelPerfilYDevuelveCodigoTemporal() {
        Rol supervisor = new Rol();
        supervisor.setId(3);
        supervisor.setCodigo("P-03");
        supervisor.setNombre("Supervisora de piso");
        when(usuarios.existsByRut(anyString())).thenReturn(false);
        when(usuarios.existsByCorreo(anyString())).thenReturn(false);
        when(roles.findByCodigo("P-03")).thenReturn(Optional.of(supervisor));
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioCreado creado = servicio.crear(peticion("F", "P-03"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        Usuario u = guardado.getValue();

        assertThat(u.getCargo()).isEqualTo("Supervisora de piso");
        assertThat(u.getActivo()).isTrue();
        assertThat(u.getDebeCambiarClave()).as("entra con un código, no con una clave elegida").isTrue();
        assertThat(u.getCodigoVence()).isNotNull();
        assertThat(u.getPasswordHash()).startsWith("pbkdf2$");
        assertThat(creado.codigoTemporal()).hasSize(8);
        assertThat(creado.usuario().rut()).isEqualTo("17.654.320-5");
    }

    @Test
    void crear_unHombre_enElMismoPerfil_guardaElCargoEnMasculino() {
        Rol supervisor = new Rol();
        supervisor.setCodigo("P-03");
        supervisor.setNombre("Supervisor de piso");
        when(usuarios.existsByRut(anyString())).thenReturn(false);
        when(usuarios.existsByCorreo(anyString())).thenReturn(false);
        when(roles.findByCodigo("P-03")).thenReturn(Optional.of(supervisor));
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        servicio.crear(peticion("M", "P-03"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertThat(guardado.getValue().getCargo()).isEqualTo("Supervisor de piso");
    }

    @Test
    void crear_conUnRutQueYaExiste_noGuardaNada() {
        when(usuarios.existsByRut("17.654.320-5")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(peticion("F", "P-03")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("Ya existe una cuenta con el RUT");

        verify(usuarios, never()).save(any(Usuario.class));
    }

    @Test
    void crear_conUnCorreoQueYaExiste_noGuardaNada() {
        when(usuarios.existsByRut(anyString())).thenReturn(false);
        when(usuarios.existsByCorreo("daniela@rinconsur.cl")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(peticion("F", "P-03")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("Ya existe una cuenta con ese correo.");

        verify(usuarios, never()).save(any(Usuario.class));
    }

    @Test
    void crear_conUnPerfilQueNoExiste_noGuardaNada() {
        when(usuarios.existsByRut(anyString())).thenReturn(false);
        when(usuarios.existsByCorreo(anyString())).thenReturn(false);
        when(roles.findByCodigo("P-09")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(peticion("F", "P-09")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("El perfil indicado no existe.");
    }

    @Test
    void crear_conUnRutInventado_loRechazaAntesDeMirarSiExiste() {
        CrearUsuarioPeticion mala = new CrearUsuarioPeticion("17.654.320-9", "Daniela", "Rojas", null,
            "daniela@rinconsur.cl", null, "F", "P-03");

        assertThatThrownBy(() -> servicio.crear(mala))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("El RUT no es válido.");
    }

    @Test
    void cargoDe_cadaPerfil_tieneSuFormaFemeninaYMasculina() {
        assertThat(CuentasServicio.cargoDe("P-01", "F", "Ana")).isEqualTo("Jefa de tienda");
        assertThat(CuentasServicio.cargoDe("P-01", "M", "Ana")).isEqualTo("Jefe de tienda");
        assertThat(CuentasServicio.cargoDe("P-02", "F", "Ana")).isEqualTo("Subgerenta comercial");
        assertThat(CuentasServicio.cargoDe("P-02", "M", "Ana")).isEqualTo("Subgerente comercial");
        assertThat(CuentasServicio.cargoDe("P-04", "F", "Ana")).isEqualTo("Colaboradora observadora");
        assertThat(CuentasServicio.cargoDe("P-04", "M", "Ana")).isEqualTo("Colaborador observador");
        assertThat(CuentasServicio.cargoDe("P-05", "F", "Ana")).isEqualTo("Administradora");
        assertThat(CuentasServicio.cargoDe("P-05", "M", "Ana")).isEqualTo("Administrador");
    }

    @Test
    void cargoDe_sinGeneroDeclarado_caeEnLaFormaFemenina() {

        assertThat(CuentasServicio.cargoDe("P-03", null, "Ana")).isEqualTo("Supervisora de piso");
    }

    @Test
    void cargoDe_conUnCodigoQueNoExiste_loRechaza() {
        assertThatThrownBy(() -> CuentasServicio.cargoDe("P-09", "F", "Ana"))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("El perfil indicado no existe.");
    }

    private Usuario cuenta(int id, String correo) {
        Rol rol = new Rol();
        rol.setId(4);
        rol.setCodigo("P-04");
        rol.setNombre("Observador");
        Usuario u = new Usuario();
        u.setId(id);
        u.setRut("20.145.678-9");
        u.setNombres("Felipe");
        u.setApellidoPaterno("Ibarra");
        u.setGenero("M");
        u.setCargo("Colaborador observador");
        u.setCorreo(correo);
        u.setRol(rol);
        u.setActivo(Boolean.TRUE);
        return u;
    }

    @Test
    @DisplayName("editar cambia los datos y recalcula el cargo")
    void editar_actualizaLosDatosYElCargo() {
        Usuario u = cuenta(6, "felipe@rinconsur.cl");
        Rol nuevo = new Rol();
        nuevo.setId(3);
        nuevo.setCodigo("P-03");
        nuevo.setNombre("Supervisor");
        when(usuarios.findById(6)).thenReturn(Optional.of(u));
        when(roles.findByCodigo("P-03")).thenReturn(Optional.of(nuevo));
        when(usuarios.existsByCorreo("felipe@rinconsur.cl")).thenReturn(true);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioVista vista = servicio.editar(6, new EditarUsuarioPeticion(
            "Felipe Andrés", "Ibarra", "Soto", "felipe@rinconsur.cl", "+56911112222", "M", "P-03", true));

        assertThat(vista.nombres()).isEqualTo("Felipe Andrés");
        assertThat(u.getCargo()).isEqualTo("Supervisor de piso");
        assertThat(u.getApellidoMaterno()).isEqualTo("Soto");
    }

    @Test
    @DisplayName("editar puede desactivar la cuenta")
    void editar_desactivaLaCuenta() {
        Usuario u = cuenta(6, "felipe@rinconsur.cl");
        Rol mismo = u.getRol();
        when(usuarios.findById(6)).thenReturn(Optional.of(u));
        when(roles.findByCodigo("P-04")).thenReturn(Optional.of(mismo));
        when(usuarios.existsByCorreo("felipe@rinconsur.cl")).thenReturn(true);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        servicio.editar(6, new EditarUsuarioPeticion(
            "Felipe", "Ibarra", null, "felipe@rinconsur.cl", null, "M", "P-04", false));

        assertThat(u.getActivo()).isFalse();
    }

    @Test
    @DisplayName("editar no acepta el correo de otra cuenta")
    void editar_rechazaElCorreoDeOtraCuenta() {
        Usuario u = cuenta(6, "felipe@rinconsur.cl");
        when(usuarios.findById(6)).thenReturn(Optional.of(u));
        when(usuarios.existsByCorreo("otra@rinconsur.cl")).thenReturn(true);

        assertThatThrownBy(() -> servicio.editar(6, new EditarUsuarioPeticion(
            "Felipe", "Ibarra", null, "otra@rinconsur.cl", null, "M", "P-04", true)))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("Ya existe una cuenta con ese correo.");
    }

    @Test
    @DisplayName("editar una cuenta que no existe avisa")
    void editar_cuentaInexistente() {
        when(usuarios.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.editar(99, new EditarUsuarioPeticion(
            "Nadie", "Nada", null, "nadie@rinconsur.cl", null, "F", "P-04", true)))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("No existe la cuenta 99.");
    }

    private RespuestaSeguridad respuesta(int idPregunta) {
        RespuestaSeguridad r = new RespuestaSeguridad();
        r.setIdUsuario(1);
        r.setIdPregunta(idPregunta);
        r.setRespuestaHash("hash");
        return r;
    }

    @Test
    void guardarRespuestas_guardaUnaFilaPorPreguntaConLaRespuestaHasheada() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-05", true, "rincon2026")));

        servicio.guardarRespuestas("15234871-1", List.of(
            new PreguntasUsuarioPeticion.Respuesta(2, " Thor "),
            new PreguntasUsuarioPeticion.Respuesta(5, "Azul")
        ));

        verify(respuestas).deleteByIdUsuario(1);
        ArgumentCaptor<RespuestaSeguridad> captor = ArgumentCaptor.forClass(RespuestaSeguridad.class);
        verify(respuestas, times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(RespuestaSeguridad::getIdPregunta)
            .containsExactlyInAnyOrder(2, 5);
        assertThat(captor.getAllValues().get(0).getRespuestaHash()).isNotEqualTo("thor");
        assertThat(claves.verificar("15.234.871-1", "thor",
            captor.getAllValues().get(0).getRespuestaHash())).isTrue();
    }

    @Test
    void guardarRespuestasPorId_conUnaCuentaQueNoExiste_avisaCualEs() {
        when(usuarios.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.guardarRespuestasPorId(99,
            List.of(new PreguntasUsuarioPeticion.Respuesta(1, "Thor"))))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("No existe la cuenta 99");
    }

    @Test
    void guardarRespuestasPorId_reemplazaLasQueHabia() {
        when(usuarios.findById(1)).thenReturn(Optional.of(cuenta("P-04", true, "rincon2026")));

        servicio.guardarRespuestasPorId(1,
            List.of(new PreguntasUsuarioPeticion.Respuesta(3, "Thor")));

        verify(respuestas).deleteByIdUsuario(1);
        verify(respuestas).save(any(RespuestaSeguridad.class));
    }

    @Test
    void preguntasDe_devuelveLosIdsEnOrden() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-04", true, "rincon2026")));
        when(respuestas.findByIdUsuario(1)).thenReturn(List.of(respuesta(5), respuesta(2)));

        assertThat(servicio.preguntasDe("15234871-1")).containsExactly(2, 5);
    }

    @Test
    void preguntasDe_conUnRutQueNoExiste_devuelveVacio() {
        when(usuarios.findByRut(anyString())).thenReturn(Optional.empty());

        assertThat(servicio.preguntasDe("15.234.871-1")).isEmpty();
    }

    @Test
    void recuperar_conLasRespuestasCorrectas_dejaLaClaveNueva() {
        Usuario u = cuenta("P-04", true, "viejaClave1");
        when(usuarios.findByRut("15.234.871-1")).thenReturn(Optional.of(u));
        RespuestaSeguridad guardada = new RespuestaSeguridad();
        guardada.setIdPregunta(3);
        guardada.setRespuestaHash(claves.hashear("15.234.871-1", "thor"));
        when(respuestas.findByIdUsuario(1)).thenReturn(List.of(guardada));

        servicio.recuperar(new RecuperarPeticion("15234871-1",
            List.of(new RecuperarPeticion.Respuesta(3, " THOR ")), "NuevaClave1"));

        assertThat(u.getDebeCambiarClave()).isFalse();
        assertThat(claves.verificar("15.234.871-1", "NuevaClave1", u.getPasswordHash())).isTrue();
    }

    @Test
    void recuperar_conUnaRespuestaEquivocada_noAutoriza() {
        Usuario u = cuenta("P-04", true, "viejaClave1");
        when(usuarios.findByRut("15.234.871-1")).thenReturn(Optional.of(u));
        RespuestaSeguridad guardada = new RespuestaSeguridad();
        guardada.setIdPregunta(3);
        guardada.setRespuestaHash(claves.hashear("15.234.871-1", "thor"));
        when(respuestas.findByIdUsuario(1)).thenReturn(List.of(guardada));

        assertThatThrownBy(() -> servicio.recuperar(new RecuperarPeticion("15234871-1",
            List.of(new RecuperarPeticion.Respuesta(3, "Loki")), "NuevaClave1")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("Las respuestas no coinciden");
    }

    @Test
    void recuperar_sinPreguntasGuardadas_avisaQueFaltan() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-04", true, "rincon2026")));
        when(respuestas.findByIdUsuario(1)).thenReturn(List.of());

        assertThatThrownBy(() -> servicio.recuperar(new RecuperarPeticion("15234871-1",
            List.of(new RecuperarPeticion.Respuesta(3, "Thor")), "NuevaClave1")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("todavía no tiene preguntas");
    }

    @Test
    void recuperar_conLaCuentaDesactivada_noDejaSeguir() {
        when(usuarios.findByRut("15.234.871-1"))
            .thenReturn(Optional.of(cuenta("P-04", false, "rincon2026")));

        assertThatThrownBy(() -> servicio.recuperar(new RecuperarPeticion("15234871-1",
            List.of(new RecuperarPeticion.Respuesta(3, "Thor")), "NuevaClave1")))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("desactivada");
    }

    @Test
    void padron_traeSoloLasCuentasActivas() {
        when(usuarios.findByActivoTrueOrderByNombresAsc())
            .thenReturn(List.of(cuenta("P-02", true, "rincon2026")));

        assertThat(servicio.padron()).hasSize(1);
    }

    @Test
    void observadores_traeSoloElPerfilObservador() {
        when(usuarios.findByRolCodigoAndActivoTrueOrderByNombresAsc("P-04"))
            .thenReturn(List.of(cuenta("P-04", true, "rincon2026")));

        assertThat(servicio.observadores()).hasSize(1);
    }

    @Test
    void buscar_conUnIdQueNoExiste_responde404() {
        when(usuarios.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.buscar(99))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("No existe una cuenta");
    }
}
