package com.reservatic.controller;

import com.reservatic.dto.UsuarioActualizacion;
import com.reservatic.dto.UsuarioRespuesta;
import com.reservatic.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Servicio de usuarios (el alta se hace con /api/auth/registro).
 *   GET    /api/usuarios        -> lista
 *   GET    /api/usuarios/{id}   -> consulta uno
 *   PUT    /api/usuarios/{id}   -> actualiza
 *   DELETE /api/usuarios/{id}   -> elimina
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioRespuesta> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    public UsuarioRespuesta obtener(@PathVariable("id") Long id) {
        return usuarioService.obtener(id);
    }

    @PutMapping("/{id}")
    public UsuarioRespuesta actualizar(@PathVariable("id") Long id, @RequestBody UsuarioActualizacion datos) {
        return usuarioService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
