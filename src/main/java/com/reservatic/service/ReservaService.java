package com.reservatic.service;

import com.reservatic.dto.ReservaRespuesta;
import com.reservatic.dto.ReservaSolicitud;
import com.reservatic.exception.ApiException;
import com.reservatic.model.Ambiente;
import com.reservatic.model.EstadoAmbiente;
import com.reservatic.model.EstadoReserva;
import com.reservatic.model.Reserva;
import com.reservatic.model.Usuario;
import com.reservatic.repository.ReservaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/** Lógica de negocio de las reservas, incluida la validación que evita cruces de horario. */
@Service
public class ReservaService {

    // Estados que ocupan el ambiente: una reserva CANCELADA libera la franja
    private static final List<EstadoReserva> ESTADOS_ACTIVOS = List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA);
    private static final Pattern PATRON_FICHA = Pattern.compile("^[A-Za-z0-9-]{3,20}$");

    private final ReservaRepository reservaRepository;
    private final AmbienteService ambienteService;
    private final UsuarioService usuarioService;

    public ReservaService(ReservaRepository reservaRepository,
                          AmbienteService ambienteService,
                          UsuarioService usuarioService) {
        this.reservaRepository = reservaRepository;
        this.ambienteService = ambienteService;
        this.usuarioService = usuarioService;
    }

    /** Lista las reservas, con filtros opcionales por estado y/o ambiente. */
    public List<ReservaRespuesta> listar(EstadoReserva estado, Long ambienteId) {
        List<Reserva> reservas;
        if (estado != null && ambienteId != null) {
            reservas = reservaRepository.findByEstadoAndAmbienteId(estado, ambienteId);
        } else if (estado != null) {
            reservas = reservaRepository.findByEstado(estado);
        } else if (ambienteId != null) {
            reservas = reservaRepository.findByAmbienteId(ambienteId);
        } else {
            reservas = reservaRepository.findAll(Sort.by("id"));
        }
        return reservas.stream().map(ReservaService::aRespuesta).toList();
    }

    public ReservaRespuesta obtener(Long id) {
        return aRespuesta(buscar(id));
    }

    /** Crea una reserva. Si no se indica estado, queda PENDIENTE. */
    public ReservaRespuesta crear(ReservaSolicitud datos) {
        Reserva reserva = new Reserva();
        EstadoReserva estado = datos.estado() == null ? EstadoReserva.PENDIENTE : datos.estado();
        aplicar(reserva, datos, estado, true);
        return aRespuesta(reservaRepository.save(reserva));
    }

    /** Actualiza una reserva. Si no se indica estado, conserva el actual. */
    public ReservaRespuesta actualizar(Long id, ReservaSolicitud datos) {
        Reserva reserva = buscar(id);
        EstadoReserva estado = datos.estado() == null ? reserva.getEstado() : datos.estado();
        aplicar(reserva, datos, estado, false);
        return aRespuesta(reservaRepository.save(reserva));
    }

    /** Pasa una reserva de PENDIENTE a CONFIRMADA. */
    public ReservaRespuesta confirmar(Long id) {
        Reserva reserva = buscar(id);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw ApiException.conflicto("Solo se puede confirmar una reserva en estado PENDIENTE.");
        }
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return aRespuesta(reservaRepository.save(reserva));
    }

    /** Cancela una reserva (queda en el historial y libera la franja horaria). */
    public ReservaRespuesta cancelar(Long id) {
        Reserva reserva = buscar(id);
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw ApiException.conflicto("La reserva ya está cancelada.");
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        return aRespuesta(reservaRepository.save(reserva));
    }

    /** Elimina definitivamente una reserva (para conservar el historial, use cancelar). */
    public void eliminar(Long id) {
        reservaRepository.delete(buscar(id));
    }

    private Reserva buscar(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Reserva no encontrada."));
    }

    /** Valida los datos, comprueba que no haya cruces y copia los valores a la reserva. */
    private void aplicar(Reserva reserva, ReservaSolicitud datos, EstadoReserva estado, boolean esNueva) {
        if (datos.ambienteId() == null) {
            throw ApiException.invalida("El ambiente es obligatorio.");
        }
        if (datos.responsableId() == null) {
            throw ApiException.invalida("El responsable es obligatorio.");
        }
        String ficha = datos.ficha() == null ? "" : datos.ficha().trim();
        if (!PATRON_FICHA.matcher(ficha).matches()) {
            throw ApiException.invalida("La ficha es obligatoria: de 3 a 20 caracteres entre letras, números o guion.");
        }
        if (datos.fecha() == null || datos.horaInicio() == null || datos.horaFin() == null) {
            throw ApiException.invalida("La fecha, la hora de inicio y la hora de fin son obligatorias.");
        }
        if (!datos.horaFin().isAfter(datos.horaInicio())) {
            throw ApiException.invalida("La hora de fin debe ser posterior a la hora de inicio.");
        }
        if (esNueva && datos.fecha().isBefore(LocalDate.now())) {
            throw ApiException.invalida("La fecha de la reserva no puede estar en el pasado.");
        }

        Ambiente ambiente = ambienteService.buscar(datos.ambienteId());
        Usuario responsable = usuarioService.buscar(datos.responsableId());

        // Una reserva cancelada no ocupa el ambiente, así que solo se valida si queda activa
        if (estado != EstadoReserva.CANCELADA) {
            if (ambiente.getEstado() != EstadoAmbiente.DISPONIBLE) {
                throw ApiException.conflicto("El ambiente está en mantenimiento y no se puede reservar.");
            }
            Long excluirId = reserva.getId() == null ? -1L : reserva.getId();
            long cruces = reservaRepository.contarCruces(
                    ambiente.getId(), datos.fecha(), ESTADOS_ACTIVOS, datos.horaInicio(), datos.horaFin(), excluirId);
            if (cruces > 0) {
                throw ApiException.conflicto("Ya existe una reserva pendiente o confirmada en ese ambiente, fecha y horario.");
            }
        }

        reserva.setAmbiente(ambiente);
        reserva.setResponsable(responsable);
        reserva.setFicha(ficha);
        reserva.setFecha(datos.fecha());
        reserva.setHoraInicio(datos.horaInicio());
        reserva.setHoraFin(datos.horaFin());
        reserva.setEstado(estado);
    }

    static ReservaRespuesta aRespuesta(Reserva r) {
        return new ReservaRespuesta(r.getId(),
                r.getAmbiente().getId(), r.getAmbiente().getNombre(),
                r.getResponsable().getId(), r.getResponsable().getNombre(),
                r.getFicha(), r.getFecha(), r.getHoraInicio(), r.getHoraFin(), r.getEstado());
    }
}
