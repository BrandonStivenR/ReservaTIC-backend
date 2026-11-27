package com.reservatic.controller;

import com.reservatic.dto.ReservaRespuesta;
import com.reservatic.dto.ReservaSolicitud;
import com.reservatic.model.EstadoReserva;
import com.reservatic.service.ReservaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Servicio de reservas (CRUD + confirmar y cancelar).
 *   GET    /api/reservas?estado=&ambienteId=  -> lista (filtros opcionales)
 *   GET    /api/reservas/{id}                 -> consulta una
 *   POST   /api/reservas                      -> crea (valida cruces de horario)
 *   PUT    /api/reservas/{id}                 -> actualiza (valida cruces de horario)
 *   PATCH  /api/reservas/{id}/confirmar       -> PENDIENTE -> CONFIRMADA
 *   PATCH  /api/reservas/{id}/cancelar        -> pasa a CANCELADA
 *   DELETE /api/reservas/{id}                 -> elimina definitivamente
 */
@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public List<ReservaRespuesta> listar(@RequestParam(name = "estado", required = false) EstadoReserva estado,
                                         @RequestParam(name = "ambienteId", required = false) Long ambienteId) {
        return reservaService.listar(estado, ambienteId);
    }

    @GetMapping("/{id}")
    public ReservaRespuesta obtener(@PathVariable("id") Long id) {
        return reservaService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<ReservaRespuesta> crear(@RequestBody ReservaSolicitud datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.crear(datos));
    }

    @PutMapping("/{id}")
    public ReservaRespuesta actualizar(@PathVariable("id") Long id, @RequestBody ReservaSolicitud datos) {
        return reservaService.actualizar(id, datos);
    }

    @PatchMapping("/{id}/confirmar")
    public ReservaRespuesta confirmar(@PathVariable("id") Long id) {
        return reservaService.confirmar(id);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaRespuesta cancelar(@PathVariable("id") Long id) {
        return reservaService.cancelar(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        reservaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
