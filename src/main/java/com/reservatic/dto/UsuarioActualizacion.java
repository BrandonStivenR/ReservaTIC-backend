package com.reservatic.dto;

import com.reservatic.model.Rol;

/** Datos que se pueden modificar de un usuario. Los campos que no se envíen (null) no se cambian. */
public record UsuarioActualizacion(String nombre, String contrasena, Rol rol) {}
