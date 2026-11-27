package com.reservatic.dto;

/** Respuesta de registro e inicio de sesión: un mensaje y los datos del usuario. */
public record AuthRespuesta(String mensaje, UsuarioRespuesta usuario) {}
