package com.reservatic.config;

import com.reservatic.model.Ambiente;
import com.reservatic.model.EstadoAmbiente;
import com.reservatic.model.Rol;
import com.reservatic.model.Usuario;
import com.reservatic.repository.AmbienteRepository;
import com.reservatic.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Datos de arranque para poder probar el sistema desde el primer momento.
 * Solo se cargan si las tablas están vacías.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final AmbienteRepository ambienteRepository;
    private final BCryptPasswordEncoder codificador;

    public DatosIniciales(UsuarioRepository usuarioRepository,
                          AmbienteRepository ambienteRepository,
                          BCryptPasswordEncoder codificador) {
        this.usuarioRepository = usuarioRepository;
        this.ambienteRepository = ambienteRepository;
        this.codificador = codificador;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador ReservaTIC");
            admin.setUsuario("admin");
            admin.setContrasenaHash(codificador.encode("Admin123"));
            admin.setRol(Rol.ADMINISTRADOR);
            usuarioRepository.save(admin);
        }
        if (ambienteRepository.count() == 0) {
            ambienteRepository.save(crearAmbiente("SIS-01", "Sala de Sistemas 1", 30, "Bloque A - Piso 2"));
            ambienteRepository.save(crearAmbiente("RED-01", "Laboratorio de Redes", 20, "Bloque B - Piso 1"));
            ambienteRepository.save(crearAmbiente("AUL-01", "Aula Especializada TIC", 25, "Bloque A - Piso 3"));
        }
    }

    private Ambiente crearAmbiente(String codigo, String nombre, int capacidad, String ubicacion) {
        Ambiente a = new Ambiente();
        a.setCodigo(codigo);
        a.setNombre(nombre);
        a.setCapacidad(capacidad);
        a.setUbicacion(ubicacion);
        a.setEstado(EstadoAmbiente.DISPONIBLE);
        return a;
    }
}
