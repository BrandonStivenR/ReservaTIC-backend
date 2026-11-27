package com.reservatic.dto;

import com.reservatic.model.EstadoReserva;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos para crear o actualizar una reserva.
 * fecha en formato AAAA-MM-DD y horas en formato HH:mm. El estado es opcional: al crear será PENDIENTE.
 */
public record ReservaSolicitud(Long ambienteId, Long responsableId, String ficha,
                               LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                               EstadoReserva estado) {}
