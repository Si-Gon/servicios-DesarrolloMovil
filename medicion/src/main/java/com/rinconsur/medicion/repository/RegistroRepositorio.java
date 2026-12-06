package com.rinconsur.medicion.repository;

import com.rinconsur.medicion.model.RegistroObservacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistroRepositorio extends JpaRepository<RegistroObservacion, Integer> {

    long countByIdSesionAndAnuladoFalse(Integer idSesion);

    List<RegistroObservacion> findTop10ByIdSesionAndAnuladoFalseOrderByFechaHoraDesc(Integer idSesion);

    long countByIdSesion(Integer idSesion);

    Optional<RegistroObservacion> findByIdSesionAndUuidCliente(Integer idSesion, String uuidCliente);
}
