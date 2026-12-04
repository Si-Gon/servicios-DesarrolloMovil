package com.rinconsur.usuarios.seguridad;

import com.rinconsur.usuarios.dto.CrearUsuarioPeticion;
import com.rinconsur.usuarios.dto.EditarUsuarioPeticion;
import com.rinconsur.usuarios.dto.UsuarioCreado;
import com.rinconsur.usuarios.dto.UsuarioVista;
import com.rinconsur.usuarios.excepcion.ErrorDeNegocio;
import com.rinconsur.usuarios.model.Rol;
import com.rinconsur.usuarios.model.Usuario;
import com.rinconsur.usuarios.repository.RolRepositorio;
import com.rinconsur.usuarios.repository.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CuentasServicio {

    private final UsuarioRepositorio usuarios;
    private final RolRepositorio roles;
    private final ClavesServicio claves;
    private final RutServicio ruts;

    public CuentasServicio(UsuarioRepositorio usuarios, RolRepositorio roles,
                           ClavesServicio claves, RutServicio ruts) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.claves = claves;
        this.ruts = ruts;
    }

    @Transactional(readOnly = true)
    public Usuario autenticar(String rut, String clave) {
        String normalizado = ruts.normalizar(rutValido(rut));
        Usuario u = usuarios.findByRut(normalizado)
            .orElseThrow(() -> ErrorDeNegocio.noAutorizado("El RUT o la clave no coinciden."));
        if (!claves.verificar(u.getRut(), clave, u.getPasswordHash())) {
            throw ErrorDeNegocio.noAutorizado("El RUT o la clave no coinciden.");
        }
        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw ErrorDeNegocio.prohibido("La cuenta está desactivada.");
        }
        return u;
    }

    @Transactional
    public void cambiarClave(String rut, String claveNueva) {
        Usuario u = usuarios.findByRut(rut)
            .orElseThrow(() -> ErrorDeNegocio.noAutorizado("La sesión no corresponde a una cuenta válida."));
        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw ErrorDeNegocio.prohibido("La cuenta está desactivada.");
        }
        String falta = problemaDeClave(claveNueva);
        if (falta != null) {
            throw ErrorDeNegocio.invalido(falta);
        }
        u.setPasswordHash(claves.hashear(u.getRut(), claveNueva));
        u.setDebeCambiarClave(Boolean.FALSE);
        u.setCodigoVence(null);
        usuarios.save(u);
    }

    public static String problemaDeClave(String clave) {
        if (clave == null || clave.length() < 8) {
            return "La clave necesita al menos 8 caracteres.";
        }
        if (clave.chars().noneMatch(Character::isUpperCase)) {
            return "La clave necesita una mayúscula.";
        }
        if (clave.chars().noneMatch(Character::isLowerCase)) {
            return "La clave necesita una minúscula.";
        }
        if (clave.chars().noneMatch(Character::isDigit)) {
            return "La clave necesita un número.";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<UsuarioVista> listar() {
        return usuarios.findAllByOrderByRolIdAscNombresAsc().stream().map(UsuarioVista::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioVista> observadores() {
        return usuarios.findByRolCodigoAndActivoTrueOrderByNombresAsc("P-04")
            .stream().map(UsuarioVista::de).toList();
    }

    public UsuarioVista buscar(Integer id) {
        return usuarios.findById(id).map(UsuarioVista::de)
            .orElseThrow(() -> ErrorDeNegocio.noEncontrado("No existe una cuenta con ese identificador."));
    }

    @Transactional
    public UsuarioCreado crear(CrearUsuarioPeticion p) {
        String rut = ruts.normalizar(rutValido(p.rut()));
        if (usuarios.existsByRut(rut)) {
            throw ErrorDeNegocio.conflicto("Ya existe una cuenta con el RUT " + rut + ".");
        }
        if (usuarios.existsByCorreo(p.correo().trim())) {
            throw ErrorDeNegocio.conflicto("Ya existe una cuenta con ese correo.");
        }
        Rol rol = roles.findByCodigo(p.rol())
            .orElseThrow(() -> ErrorDeNegocio.invalido("El perfil indicado no existe."));

        Usuario u = new Usuario();
        u.setRut(rut);
        u.setNombres(p.nombres().trim());
        u.setApellidoPaterno(p.apellidoPaterno().trim());
        u.setApellidoMaterno(p.apellidoMaterno() == null ? null : p.apellidoMaterno().trim());
        u.setGenero(p.genero());
        u.setCargo(cargoDe(rol.getCodigo(), p.genero(), p.nombres().trim()));
        u.setCorreo(p.correo().trim());
        u.setTelefono(p.telefono());
        u.setRol(rol);
        u.setActivo(Boolean.TRUE);
        u.setDebeCambiarClave(Boolean.TRUE);

        String codigo = claves.codigoTemporal();
        u.setPasswordHash(claves.hashear(rut, codigo));
        u.setCodigoVence(LocalDateTime.now().plusDays(7));

        Usuario guardado = usuarios.save(u);
        return new UsuarioCreado(UsuarioVista.de(guardado), codigo);
    }

    public UsuarioVista editar(Integer id, EditarUsuarioPeticion p) {
        Usuario u = usuarios.findById(id)
            .orElseThrow(() -> ErrorDeNegocio.noEncontrado("No existe la cuenta " + id + "."));
        if (usuarios.existsByCorreo(p.correo().trim()) && !p.correo().trim().equalsIgnoreCase(u.getCorreo())) {
            throw ErrorDeNegocio.conflicto("Ya existe una cuenta con ese correo.");
        }
        Rol rol = roles.findByCodigo(p.rol())
            .orElseThrow(() -> ErrorDeNegocio.invalido("El perfil indicado no existe."));
        String genero = p.genero() == null ? u.getGenero() : p.genero();
        u.setNombres(p.nombres().trim());
        u.setApellidoPaterno(p.apellidoPaterno().trim());
        u.setApellidoMaterno(p.apellidoMaterno() == null ? null : p.apellidoMaterno().trim());
        u.setGenero(genero);
        u.setCargo(cargoDe(rol.getCodigo(), genero, p.nombres().trim()));
        u.setCorreo(p.correo().trim());
        u.setTelefono(p.telefono());
        u.setRol(rol);
        if (p.activo() != null) {
            u.setActivo(p.activo());
        }
        return UsuarioVista.de(usuarios.save(u));
    }

    public static String cargoDe(String codigoRol, String genero, String nombres) {
        boolean femenino = !"M".equals(genero);
        return switch (codigoRol) {
            case "P-01" -> femenino ? "Jefa de tienda" : "Jefe de tienda";
            case "P-02" -> femenino ? "Subgerenta comercial" : "Subgerente comercial";
            case "P-03" -> femenino ? "Supervisora de piso" : "Supervisor de piso";
            case "P-04" -> femenino ? "Colaboradora observadora" : "Colaborador observador";
            case "P-05" -> femenino ? "Administradora" : "Administrador";
            default -> throw ErrorDeNegocio.invalido("El perfil indicado no existe.");
        };
    }

    private String rutValido(String rut) {
        if (!ruts.esValido(rut)) {
            throw ErrorDeNegocio.invalido("El RUT no es válido.");
        }
        return rut;
    }
}
