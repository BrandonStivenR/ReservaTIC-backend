package com.reservatic.dto;

import com.reservatic.model.EstadoAmbiente;

/** Datos para crear o actualizar un ambiente. El estado es opcional: por defecto DISPONIBLE. */
public record AmbienteSolicitud(String codigo, String nombre, Integer capacidad, String ubicacion, EstadoAmbiente estado) {}
