package com.reservatic.dto;

import com.reservatic.model.EstadoAmbiente;

/** Ambiente tal como se devuelve al cliente. */
public record AmbienteRespuesta(Long id, String codigo, String nombre, Integer capacidad, String ubicacion, EstadoAmbiente estado) {}
