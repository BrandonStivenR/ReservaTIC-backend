package com.reservatic.model;

/** Estado de una reserva: permite llevar la trazabilidad de cada solicitud. */
public enum EstadoReserva {
    PENDIENTE,
    CONFIRMADA,
    CANCELADA
}
