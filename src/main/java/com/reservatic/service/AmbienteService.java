package com.reservatic.service;

import com.reservatic.dto.AmbienteRespuesta;
import com.reservatic.dto.AmbienteSolicitud;
import com.reservatic.exception.ApiException;
import com.reservatic.model.Ambiente;
import com.reservatic.model.EstadoAmbiente;
import com.reservatic.repository.AmbienteRepository;
import com.reservatic.repository.ReservaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/** Lógica de negocio de los ambientes TIC. */
@Service
public class AmbienteService {

    // Código: 2 a 20 caracteres entre letras, números y guion (se guarda en mayúsculas)
    private static final Pattern PATRON_CODIGO = Pattern.compile("^[A-Z0-9-]{2,20}$");
    private static final int CAPACIDAD_MAXIMA = 500;

    private final AmbienteRepository ambienteRepository;
    private final ReservaRepository reservaRepository;

    public AmbienteService(AmbienteRepository ambienteRepository, ReservaRepository reservaRepository) {
        this.ambienteRepository = ambienteRepository;
        this.reservaRepository = reservaRepository;
    }

    /** Lista todos los ambientes o solo los de un estado si se indica. */
    public List<AmbienteRespuesta> listar(EstadoAmbiente estado) {
        List<Ambiente> ambientes = estado == null
                ? ambienteRepository.findAll(Sort.by("id"))
                : ambienteRepository.findByEstado(estado);
        return ambientes.stream().map(AmbienteService::aRespuesta).toList();
    }

    public AmbienteRespuesta obtener(Long id) {
        return aRespuesta(buscar(id));
    }

    public AmbienteRespuesta crear(AmbienteSolicitud datos) {
        String codigo = validar(datos);
        if (ambienteRepository.existsByCodigo(codigo)) {
            throw ApiException.conflicto("Ya existe un ambiente con el código " + codigo + ".");
        }
        Ambiente ambiente = new Ambiente();
        copiar(ambiente, datos, codigo);
        return aRespuesta(ambienteRepository.save(ambiente));
    }

    public AmbienteRespuesta actualizar(Long id, AmbienteSolicitud datos) {
        Ambiente ambiente = buscar(id);
        String codigo = validar(datos);
        if (ambienteRepository.existsByCodigoAndIdNot(codigo, id)) {
            throw ApiException.conflicto("Ya existe otro ambiente con el código " + codigo + ".");
        }
        copiar(ambiente, datos, codigo);
        return aRespuesta(ambienteRepository.save(ambiente));
    }

    public void eliminar(Long id) {
        Ambiente ambiente = buscar(id);
        if (reservaRepository.existsByAmbienteId(id)) {
            throw ApiException.conflicto("No se puede eliminar el ambiente porque tiene reservas asociadas. Cámbielo a MANTENIMIENTO.");
        }
        ambienteRepository.delete(ambiente);
    }

    /** Busca un ambiente o lanza 404. También lo usa el servicio de reservas. */
    public Ambiente buscar(Long id) {
        return ambienteRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Ambiente no encontrado."));
    }

    /** Valida los datos y devuelve el código normalizado (sin espacios y en mayúsculas). */
    private String validar(AmbienteSolicitud datos) {
        String codigo = datos.codigo() == null ? "" : datos.codigo().trim().toUpperCase();
        if (!PATRON_CODIGO.matcher(codigo).matches()) {
            throw ApiException.invalida("El código debe tener de 2 a 20 caracteres: letras, números o guion.");
        }
        String nombre = datos.nombre() == null ? "" : datos.nombre().trim();
        if (nombre.length() < 3 || nombre.length() > 100) {
            throw ApiException.invalida("El nombre debe tener de 3 a 100 caracteres.");
        }
        if (datos.capacidad() == null || datos.capacidad() < 1 || datos.capacidad() > CAPACIDAD_MAXIMA) {
            throw ApiException.invalida("La capacidad debe ser un número entre 1 y " + CAPACIDAD_MAXIMA + ".");
        }
        String ubicacion = datos.ubicacion() == null ? "" : datos.ubicacion().trim();
        if (ubicacion.isEmpty() || ubicacion.length() > 100) {
            throw ApiException.invalida("La ubicación es obligatoria y debe tener máximo 100 caracteres.");
        }
        return codigo;
    }

    private void copiar(Ambiente ambiente, AmbienteSolicitud datos, String codigo) {
        ambiente.setCodigo(codigo);
        ambiente.setNombre(datos.nombre().trim());
        ambiente.setCapacidad(datos.capacidad());
        ambiente.setUbicacion(datos.ubicacion().trim());
        ambiente.setEstado(datos.estado() == null ? EstadoAmbiente.DISPONIBLE : datos.estado());
    }

    static AmbienteRespuesta aRespuesta(Ambiente a) {
        return new AmbienteRespuesta(a.getId(), a.getCodigo(), a.getNombre(), a.getCapacidad(), a.getUbicacion(), a.getEstado());
    }
}
