package com.reservatic.controller;

import com.reservatic.dto.AuthRespuesta;
import com.reservatic.dto.LoginSolicitud;
import com.reservatic.dto.RegistroSolicitud;
import com.reservatic.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Servicio de autenticación.
 *   POST /api/auth/registro  -> crea una cuenta (201, 400, 409)
 *   POST /api/auth/login     -> inicia sesión (200, 401)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    public ResponseEntity<AuthRespuesta> registro(@RequestBody RegistroSolicitud datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(datos));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthRespuesta> login(@RequestBody LoginSolicitud datos) {
        return ResponseEntity.ok(authService.iniciarSesion(datos));
    }
}
