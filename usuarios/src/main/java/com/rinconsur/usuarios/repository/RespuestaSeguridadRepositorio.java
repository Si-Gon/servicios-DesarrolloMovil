package com.rinconsur.usuarios.repository;

import com.rinconsur.usuarios.model.RespuestaSeguridad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RespuestaSeguridadRepositorio extends JpaRepository<RespuestaSeguridad, RespuestaSeguridad.Clave> {

    List<RespuestaSeguridad> findByIdUsuario(Integer idUsuario);

    void deleteByIdUsuario(Integer idUsuario);
}
