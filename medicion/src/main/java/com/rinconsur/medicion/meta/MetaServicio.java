package com.rinconsur.medicion.meta;

import com.rinconsur.medicion.dto.MetaVista;
import com.rinconsur.medicion.excepcion.ErrorDeNegocio;
import com.rinconsur.medicion.model.MetaConversion;
import com.rinconsur.medicion.repository.MetaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class MetaServicio {

    private final MetaRepositorio metas;

    public MetaServicio(MetaRepositorio metas) {
        this.metas = metas;
    }

    @Transactional(readOnly = true)
    public MetaVista leer(int anio, int mes) {
        if (mes < 1 || mes > 12) {
            throw ErrorDeNegocio.invalido("El mes tiene que estar entre 1 y 12.");
        }
        return metas.findByAnioAndMes((short) anio, (byte) mes)
            .map(m -> new MetaVista(anio, mes, m.getPorcentaje()))
            .orElse(null);
    }

    @Transactional
    public MetaVista guardar(int anio, int mes, BigDecimal porcentaje, Integer idUsuario) {
        if (mes < 1 || mes > 12) {
            throw ErrorDeNegocio.invalido("El mes tiene que estar entre 1 y 12.");
        }
        if (idUsuario == null) {
            throw ErrorDeNegocio.invalido("Falta saber quién define la meta.");
        }
        LocalDate hoy = LocalDate.now();
        if (anio * 12 + mes < hoy.getYear() * 12 + hoy.getMonthValue()) {
            throw ErrorDeNegocio.invalido("No se puede cambiar la meta de un mes que ya pasó.");
        }
        MetaConversion meta = metas.findByAnioAndMes((short) anio, (byte) mes)
            .orElseGet(MetaConversion::new);
        meta.setAnio((short) anio);
        meta.setMes((byte) mes);
        meta.setPorcentaje(porcentaje);
        meta.setIdUsuarioRegistra(idUsuario);
        metas.save(meta);
        return new MetaVista(anio, mes, meta.getPorcentaje());
    }
}
