package com.reservatic.dto;

import com.reservatic.model.EstadoReserva;

import java.time.LocalDate;
import java.time.LocalTime;

/** Reserva tal como se devuelve al cliente, con el nombre del ambiente y del responsable. */
public record ReservaRespuesta(Long id, Long ambienteId, String ambienteNombre,
                               Long responsableId, String responsableNombre, String ficha,
                               LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                               EstadoReserva estado) {}
