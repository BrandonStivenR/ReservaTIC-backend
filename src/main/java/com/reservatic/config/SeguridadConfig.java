package com.reservatic.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Configuración compartida: el codificador BCrypt con el que se cifran las contraseñas. */
@Configuration
public class SeguridadConfig {

    @Bean
    public BCryptPasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }
}
