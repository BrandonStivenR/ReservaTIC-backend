package com.reservatic.dto;

import com.reservatic.model.Rol;

/** Datos para registrar un usuario. El rol es opcional: si no se envía, será INSTRUCTOR. */
public record RegistroSolicitud(String nombre, String usuario, String contrasena, Rol rol) {}
