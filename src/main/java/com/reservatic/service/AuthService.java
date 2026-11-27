package com.reservatic.service;

import com.reservatic.dto.AuthRespuesta;
import com.reservatic.dto.LoginSolicitud;
import com.reservatic.dto.RegistroSolicitud;
import com.reservatic.dto.UsuarioRespuesta;
import com.reservatic.exception.ApiException;
import com.reservatic.model.Usuario;
import com.reservatic.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/** Lógica del registro y el inicio de sesión. */
@Service
public class AuthService {

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder codificador;

    public AuthService(UsuarioService usuarioService,
                       UsuarioRepository usuarioRepository,
                       BCryptPasswordEncoder codificador) {
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
        this.codificador = codificador;
    }

    /** Registra un usuario nuevo (la contraseña se guarda cifrada). */
    public AuthRespuesta registrar(RegistroSolicitud datos) {
        UsuarioRespuesta creado = usuarioService.crear(datos.nombre(), datos.usuario(), datos.contrasena(), datos.rol());
        return new AuthRespuesta("Usuario registrado correctamente.", creado);
    }

    /**
     * Comprueba usuario y contraseña. Si fallan, el mensaje es el mismo
     * para no revelar si el error fue del usuario o de la contraseña.
     */
    public AuthRespuesta iniciarSesion(LoginSolicitud datos) {
        String usuario = UsuarioService.normalizar(datos.usuario());
        String contrasena = datos.contrasena();

        Usuario cuenta = contrasena == null ? null : usuarioRepository.findByUsuario(usuario).orElse(null);
        if (cuenta == null || !codificador.matches(contrasena, cuenta.getContrasenaHash())) {
            throw ApiException.noAutorizado("Error en la autenticación.");
        }
        return new AuthRespuesta("Autenticación satisfactoria.", UsuarioService.aRespuesta(cuenta));
    }
}
