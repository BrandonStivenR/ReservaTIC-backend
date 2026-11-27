package com.reservatic.dto;

import com.reservatic.model.Rol;

/** Usuario tal como se devuelve al cliente: nunca incluye la contraseña ni su hash. */
public record UsuarioRespuesta(Long id, String nombre, String usuario, Rol rol) {}
