package com.reservatic.service;

import com.reservatic.dto.AuthRespuesta;
import com.reservatic.dto.LoginSolicitud;
import com.reservatic.dto.RegistroSolicitud;
import com.reservatic.dto.UsuarioRespuesta;
import com.reservatic.exception.ApiException;
import com.reservatic.model.Rol;
import com.reservatic.model.Usuario;
import com.reservatic.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** Pruebas unitarias del registro y el inicio de sesión. Se usa BCrypt real y repositorios simulados. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioService usuarioService;
    @Mock
    private UsuarioRepository usuarioRepository;

    private final BCryptPasswordEncoder codificador = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void preparar() {
        authService = new AuthService(usuarioService, usuarioRepository, codificador);
    }

    /** Crea una cuenta "ana" cuya contraseña es Clave123 (guardada como hash BCrypt). */
    private Usuario cuentaAna() {
        Usuario cuenta = new Usuario();
        cuenta.setId(1L);
        cuenta.setNombre("Ana Gómez");
        cuenta.setUsuario("ana");
        cuenta.setContrasenaHash(codificador.encode("Clave123"));
        cuenta.setRol(Rol.INSTRUCTOR);
        return cuenta;
    }

    @Test
    void iniciarSesion_credencialesCorrectas_devuelveExito() {
        when(usuarioRepository.findByUsuario("ana")).thenReturn(Optional.of(cuentaAna()));

        AuthRespuesta respuesta = authService.iniciarSesion(new LoginSolicitud("ana", "Clave123"));

        assertEquals("Autenticación satisfactoria.", respuesta.mensaje());
        assertEquals("Ana Gómez", respuesta.usuario().nombre());
    }

    @Test
    void iniciarSesion_contrasenaIncorrecta_lanza401() {
        when(usuarioRepository.findByUsuario("ana")).thenReturn(Optional.of(cuentaAna()));

        ApiException error = assertThrows(ApiException.class,
                () -> authService.iniciarSesion(new LoginSolicitud("ana", "incorrecta")));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getEstado());
        assertEquals("Error en la autenticación.", error.getMessage());
    }

    @Test
    void iniciarSesion_usuarioInexistente_dalElMismoError() {
        when(usuarioRepository.findByUsuario("noexiste")).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class,
                () -> authService.iniciarSesion(new LoginSolicitud("noexiste", "Clave123")));

        // El mensaje es el mismo que con contraseña incorrecta: no revela si el usuario existe
        assertEquals(HttpStatus.UNAUTHORIZED, error.getEstado());
        assertEquals("Error en la autenticación.", error.getMessage());
    }

    @Test
    void iniciarSesion_sinContrasena_lanza401() {
        ApiException error = assertThrows(ApiException.class,
                () -> authService.iniciarSesion(new LoginSolicitud("ana", null)));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getEstado());
    }

    @Test
    void registrar_usuarioNuevo_devuelveMensajeDeExito() {
        when(usuarioService.crear("Ana Gómez", "ana", "Clave123", null))
                .thenReturn(new UsuarioRespuesta(1L, "Ana Gómez", "ana", Rol.INSTRUCTOR));

        AuthRespuesta respuesta = authService.registrar(new RegistroSolicitud("Ana Gómez", "ana", "Clave123", null));

        assertEquals("Usuario registrado correctamente.", respuesta.mensaje());
        assertEquals(Rol.INSTRUCTOR, respuesta.usuario().rol());
    }

    @Test
    void bcrypt_noGuardaLaContrasenaEnTextoPlano() {
        String hash = codificador.encode("Clave123");
        assertNotEquals("Clave123", hash);
    }
}
