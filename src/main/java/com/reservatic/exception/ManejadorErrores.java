package com.reservatic.exception;

import com.reservatic.dto.Mensaje;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Convierte las excepciones en respuestas JSON con el código HTTP correcto: {"mensaje":"..."}. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Mensaje> manejarApi(ApiException e) {
        return ResponseEntity.status(e.getEstado()).body(new Mensaje(e.getMessage()));
    }

    // JSON mal formado, fecha u hora con formato incorrecto, valor de enum inexistente, etc.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Mensaje> manejarCuerpoInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new Mensaje(
                "El cuerpo de la petición es inválido. Revise el JSON, las fechas (AAAA-MM-DD), las horas (HH:mm) y los valores de estado o rol."));
    }

    // Parámetro de la URL con un valor no permitido, por ejemplo ?estado=XYZ o un id que no es número
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Mensaje> manejarParametroInvalido(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(new Mensaje("El valor del parámetro '" + e.getName() + "' no es válido."));
    }

    // Última defensa de la base de datos (por ejemplo, una restricción de unicidad)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Mensaje> manejarIntegridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new Mensaje("La operación viola una restricción de datos (registro duplicado o en uso)."));
    }
}
