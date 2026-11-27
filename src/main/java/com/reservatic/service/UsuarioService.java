package com.reservatic.service;

import com.reservatic.dto.UsuarioActualizacion;
import com.reservatic.dto.UsuarioRespuesta;
import com.reservatic.exception.ApiException;
import com.reservatic.model.Rol;
import com.reservatic.model.Usuario;
import com.reservatic.repository.ReservaRepository;
import com.reservatic.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/** Lógica de negocio de los usuarios: creación, consulta, actualización y eliminación. */
@Service
public class UsuarioService {

    // Usuario: 3 a 30 caracteres entre letras, números, punto, guion y guion bajo
    private static final Pattern PATRON_USUARIO = Pattern.compile("^[A-Za-z0-9._-]{3,30}$");
    private static final int LONGITUD_MINIMA_CONTRASENA = 6;

    private final UsuarioRepository usuarioRepository;
    private final ReservaRepository reservaRepository;
    private final BCryptPasswordEncoder codificador;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          ReservaRepository reservaRepository,
                          BCryptPasswordEncoder codificador) {
        this.usuarioRepository = usuarioRepository;
        this.reservaRepository = reservaRepository;
        this.codificador = codificador;
    }

    /** Normaliza el usuario: sin espacios y en minúsculas, para que "Ana" y "ana" sean la misma cuenta. */
    public static String normalizar(String usuario) {
        return usuario == null ? "" : usuario.trim().toLowerCase();
    }

    /** Crea un usuario nuevo validando los datos. Si no se indica rol, será INSTRUCTOR. */
    public UsuarioRespuesta crear(String nombre, String usuario, String contrasena, Rol rol) {
        String nombreLimpio = validarNombre(nombre);
        String usuarioLimpio = normalizar(usuario);
        if (!PATRON_USUARIO.matcher(usuarioLimpio).matches()) {
            throw ApiException.invalida("El usuario debe tener de 3 a 30 caracteres: letras, números, punto, guion o guion bajo.");
        }
        validarContrasena(contrasena);
        if (usuarioRepository.existsByUsuario(usuarioLimpio)) {
            throw ApiException.conflicto("El usuario ya está registrado.");
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(nombreLimpio);
        nuevo.setUsuario(usuarioLimpio);
        nuevo.setContrasenaHash(codificador.encode(contrasena));
        nuevo.setRol(rol == null ? Rol.INSTRUCTOR : rol);
        return aRespuesta(usuarioRepository.save(nuevo));
    }

    public List<UsuarioRespuesta> listar() {
        return usuarioRepository.findAll(Sort.by("id")).stream().map(UsuarioService::aRespuesta).toList();
    }

    public UsuarioRespuesta obtener(Long id) {
        return aRespuesta(buscar(id));
    }

    public UsuarioRespuesta actualizar(Long id, UsuarioActualizacion datos) {
        Usuario usuario = buscar(id);
        if (datos.nombre() != null) {
            usuario.setNombre(validarNombre(datos.nombre()));
        }
        if (datos.contrasena() != null) {
            validarContrasena(datos.contrasena());
            usuario.setContrasenaHash(codificador.encode(datos.contrasena()));
        }
        if (datos.rol() != null) {
            usuario.setRol(datos.rol());
        }
        return aRespuesta(usuarioRepository.save(usuario));
    }

    public void eliminar(Long id) {
        Usuario usuario = buscar(id);
        if (reservaRepository.existsByResponsableId(id)) {
            throw ApiException.conflicto("No se puede eliminar el usuario porque tiene reservas asociadas.");
        }
        usuarioRepository.delete(usuario);
    }

    /** Busca un usuario o lanza 404. También lo usa el servicio de reservas. */
    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
    }

    private String validarNombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.length() < 3 || limpio.length() > 100) {
            throw ApiException.invalida("El nombre debe tener de 3 a 100 caracteres.");
        }
        return limpio;
    }

    private void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < LONGITUD_MINIMA_CONTRASENA) {
            throw ApiException.invalida("La contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres.");
        }
    }

    static UsuarioRespuesta aRespuesta(Usuario u) {
        return new UsuarioRespuesta(u.getId(), u.getNombre(), u.getUsuario(), u.getRol());
    }
}
