package com.reservatic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Clase principal: arranca Spring Boot con el servidor Tomcat embebido (puerto 8081). */
@SpringBootApplication
public class ReservaticApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservaticApplication.class, args);
    }
}
