package com.reservatic.controller;

import com.reservatic.dto.AmbienteRespuesta;
import com.reservatic.dto.AmbienteSolicitud;
import com.reservatic.model.EstadoAmbiente;
import com.reservatic.service.AmbienteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Servicio de ambientes TIC (CRUD).
 *   GET    /api/ambientes?estado=DISPONIBLE  -> lista (filtro opcional)
 *   GET    /api/ambientes/{id}               -> consulta uno
 *   POST   /api/ambientes                    -> crea
 *   PUT    /api/ambientes/{id}               -> actualiza
 *   DELETE /api/ambientes/{id}               -> elimina
 */
@RestController
@RequestMapping("/api/ambientes")
public class AmbienteController {

    private final AmbienteService ambienteService;

    public AmbienteController(AmbienteService ambienteService) {
        this.ambienteService = ambienteService;
    }

    @GetMapping
    public List<AmbienteRespuesta> listar(@RequestParam(name = "estado", required = false) EstadoAmbiente estado) {
        return ambienteService.listar(estado);
    }

    @GetMapping("/{id}")
    public AmbienteRespuesta obtener(@PathVariable("id") Long id) {
        return ambienteService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<AmbienteRespuesta> crear(@RequestBody AmbienteSolicitud datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ambienteService.crear(datos));
    }

    @PutMapping("/{id}")
    public AmbienteRespuesta actualizar(@PathVariable("id") Long id, @RequestBody AmbienteSolicitud datos) {
        return ambienteService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        ambienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
