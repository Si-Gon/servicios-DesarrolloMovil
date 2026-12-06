package com.rinconsur.medicion;

import com.rinconsur.medicion.carga.CargaServicio;
import com.rinconsur.medicion.dto.CargaPeticion;
import com.rinconsur.medicion.dto.MetaVista;
import com.rinconsur.medicion.dto.EventoPeticion;
import com.rinconsur.medicion.evento.EventoServicio;
import com.rinconsur.medicion.excepcion.ErrorDeNegocio;
import com.rinconsur.medicion.meta.MetaServicio;
import com.rinconsur.medicion.model.ConteoIngreso;
import com.rinconsur.medicion.model.EventoDia;
import com.rinconsur.medicion.model.MetaConversion;
import com.rinconsur.medicion.model.TransaccionBloque;
import com.rinconsur.medicion.repository.ConteoRepositorio;
import com.rinconsur.medicion.repository.EventoRepositorio;
import com.rinconsur.medicion.repository.MetaRepositorio;
import com.rinconsur.medicion.repository.TransaccionRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Carga del día, meta mensual y eventos")
class CargaMetaEventoTest {

    private ConteoRepositorio conteos;
    private TransaccionRepositorio transacciones;
    private MetaRepositorio metas;
    private EventoRepositorio eventos;

    private CargaServicio carga;
    private MetaServicio meta;
    private EventoServicio evento;

    @BeforeEach
    void preparar() {
        conteos = mock(ConteoRepositorio.class);
        transacciones = mock(TransaccionRepositorio.class);
        metas = mock(MetaRepositorio.class);
        eventos = mock(EventoRepositorio.class);
        carga = new CargaServicio(conteos, transacciones);
        meta = new MetaServicio(metas);
        evento = new EventoServicio(eventos);
    }

    private ConteoIngreso conteo(int bloque, Integer acceso, int cantidad) {
        ConteoIngreso c = new ConteoIngreso();
        c.setIdBloque(bloque);
        c.setIdAcceso(acceso);
        c.setCantidad(cantidad);
        return c;
    }

    private TransaccionBloque transaccion(int bloque, int cantidad) {
        TransaccionBloque t = new TransaccionBloque();
        t.setIdBloque(bloque);
        t.setCantidad(cantidad);
        return t;
    }

    @Test
    @DisplayName("la carga de un día suma lo repartido por acceso y trae las boletas")
    void leer_agrupaLosIngresosPorBloqueYTraeLasBoletas() {
        LocalDate fecha = LocalDate.of(2026, 12, 4);
        when(conteos.findByFechaOrderByIdBloqueAsc(fecha))
            .thenReturn(List.of(conteo(1, 1, 70), conteo(1, 2, 50), conteo(2, null, 90)));
        when(transacciones.findByFechaOrderByIdBloqueAsc(fecha))
            .thenReturn(List.of(transaccion(1, 11)));

        var vista = carga.leer(fecha);

        assertThat(vista.bloques()).hasSize(2);
        assertThat(vista.bloques().get(0).ingresos()).isEqualTo(120);
        assertThat(vista.bloques().get(0).boletas()).isEqualTo(11);
        assertThat(vista.bloques().get(0).detalle()).containsEntry(1, 70).containsEntry(2, 50);
        assertThat(vista.bloques().get(1).ingresos()).isEqualTo(90);
        assertThat(vista.bloques().get(1).boletas()).isZero();
    }

    @Test
    @DisplayName("un bloque que solo tiene boletas igual aparece en la carga")
    void leer_incluyeElBloqueQueSoloTieneBoletas() {
        LocalDate fecha = LocalDate.of(2026, 12, 4);
        when(conteos.findByFechaOrderByIdBloqueAsc(fecha)).thenReturn(List.of());
        when(transacciones.findByFechaOrderByIdBloqueAsc(fecha))
            .thenReturn(List.of(transaccion(3, 4)));

        var vista = carga.leer(fecha);

        assertThat(vista.bloques()).hasSize(1);
        assertThat(vista.bloques().get(0).ingresos()).isZero();
        assertThat(vista.bloques().get(0).boletas()).isEqualTo(4);
    }

    @Test
    @DisplayName("guardar la carga reemplaza el día completo")
    void guardar_reemplazaElDiaCompleto() {
        LocalDate fecha = LocalDate.of(2026, 12, 4);
        when(conteos.findByFechaOrderByIdBloqueAsc(fecha)).thenReturn(List.of());
        when(transacciones.findByFechaOrderByIdBloqueAsc(fecha)).thenReturn(List.of());

        CargaPeticion peticion = new CargaPeticion(List.of(
            new CargaPeticion.BloquePeticion(1, 120, 11, Map.of(1, 70, 2, 50)),
            new CargaPeticion.BloquePeticion(2, 90, 8, null)
        ));

        carga.guardar(fecha, peticion, 2);

        verify(conteos).deleteByFecha(fecha);
        verify(transacciones).deleteByFecha(fecha);
        ArgumentCaptor<ConteoIngreso> guardados = ArgumentCaptor.forClass(ConteoIngreso.class);
        verify(conteos, org.mockito.Mockito.times(3)).save(guardados.capture());
        assertThat(guardados.getAllValues()).extracting(ConteoIngreso::getCantidad)
            .containsExactlyInAnyOrder(70, 50, 90);
        verify(transacciones, org.mockito.Mockito.times(2)).save(any(TransaccionBloque.class));
    }

    @Test
    @DisplayName("el reparto por acceso tiene que cuadrar con el total del bloque")
    void guardar_rechazaElDetalleQueNoCuadra() {
        CargaPeticion peticion = new CargaPeticion(List.of(
            new CargaPeticion.BloquePeticion(1, 120, 0, Map.of(1, 70))
        ));

        assertThatThrownBy(() -> carga.guardar(LocalDate.of(2026, 12, 4), peticion, 2))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("suma 70 y el total es 120");
    }

    @Test
    @DisplayName("no se carga un día que todavía no pasa")
    void guardar_rechazaElDiaFuturo() {
        CargaPeticion peticion = new CargaPeticion(List.of(
            new CargaPeticion.BloquePeticion(1, 10, 1, null)
        ));

        assertThatThrownBy(() -> carga.guardar(LocalDate.now().plusDays(1), peticion, 2))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("todavía no pasa");
    }

    @Test
    @DisplayName("sin saber quién carga no se guarda")
    void guardar_exigeElUsuario() {
        CargaPeticion peticion = new CargaPeticion(List.of(
            new CargaPeticion.BloquePeticion(1, 10, 1, null)
        ));

        assertThatThrownBy(() -> carga.guardar(LocalDate.now(), peticion, null))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("quién carga");
    }

    @Test
    @DisplayName("la meta de un mes sin registrar viene vacía")
    void meta_sinRegistroDevuelveVacio() {
        when(metas.findByAnioAndMes((short) 2026, (byte) 12)).thenReturn(Optional.empty());

        assertThat(meta.leer(2026, 12)).isNull();
    }

    @Test
    @DisplayName("la meta guardada se puede volver a leer")
    void meta_guardaYDevuelveElPorcentaje() {
        when(metas.findByAnioAndMes((short) 2026, (byte) 12)).thenReturn(Optional.empty());

        MetaVista vista = meta.guardar(2026, 12, new BigDecimal("9.5"), 1);

        assertThat(vista.porcentaje()).isEqualByComparingTo("9.5");
        verify(metas).save(any(MetaConversion.class));
    }

    @Test
    @DisplayName("la meta de un mes que ya pasó no se cambia")
    void meta_rechazaElMesPasado() {
        assertThatThrownBy(() -> meta.guardar(2026, 1, new BigDecimal("9.5"), 1))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("mes que ya pasó");
    }

    @Test
    @DisplayName("un mes fuera de rango se rechaza")
    void meta_rechazaElMesInventado() {
        assertThatThrownBy(() -> meta.leer(2026, 13))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("entre 1 y 12");
    }

    @Test
    @DisplayName("el evento nuevo recibe el código que arma el servicio")
    void evento_registraYAsignaCodigo() {
        when(eventos.saveAndFlush(any(EventoDia.class))).thenAnswer(inv -> {
            EventoDia e = inv.getArgument(0);
            e.setId(9);
            return e;
        });
        EventoPeticion peticion = new EventoPeticion(
            LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 4), 1, 2,
            "Corte de luz en el patio de comidas");

        var vista = evento.registrar(peticion, 2);

        assertThat(vista.codigo()).isEqualTo("E-0009");
        assertThat(vista.descripcion()).contains("Corte de luz");
    }

    @Test
    @DisplayName("el evento no puede terminar antes de empezar")
    void evento_rechazaLasFechasInvertidas() {
        EventoPeticion peticion = new EventoPeticion(
            LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 4), 1, null,
            "Corte de luz en el patio de comidas");

        assertThatThrownBy(() -> evento.registrar(peticion, 2))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("terminar antes de empezar");
    }

    @Test
    @DisplayName("anular un evento deja el motivo y quién lo hizo")
    void evento_anulaConMotivo() {
        EventoDia guardado = new EventoDia();
        guardado.setId(7);
        guardado.setCodigo("E-0007");
        guardado.setAnulado(Boolean.FALSE);
        when(eventos.findByCodigo("E-0007")).thenReturn(Optional.of(guardado));

        var vista = evento.anular("E-0007", "Se registró por error", 2);

        assertThat(vista.anulado()).isTrue();
        assertThat(vista.motivoAnulacion()).isEqualTo("Se registró por error");
        verify(eventos).save(guardado);
    }

    @Test
    @DisplayName("anular un evento que no existe avisa")
    void evento_anularInexistenteFalla() {
        when(eventos.findByCodigo("E-9999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> evento.anular("E-9999", "No va", 2))
            .isInstanceOf(ErrorDeNegocio.class)
            .hasMessageContaining("No existe el evento");
    }

    @Test
    @DisplayName("los eventos de una fecha se listan con su código")
    void evento_listaLosDelDia() {
        EventoDia uno = new EventoDia();
        uno.setId(1);
        uno.setCodigo("E-0001");
        uno.setDescripcion("Falla del sistema");
        LocalDate fecha = LocalDate.of(2026, 12, 4);
        when(eventos.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdAsc(fecha, fecha))
            .thenReturn(List.of(uno));

        var lista = evento.deFecha(fecha);

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).codigo()).isEqualTo("E-0001");
    }
}
