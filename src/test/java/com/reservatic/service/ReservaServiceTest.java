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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de las reglas de negocio de las reservas (sin base de datos: se simulan los repositorios). */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private AmbienteService ambienteService;
    @Mock
    private UsuarioService usuarioService;
    @InjectMocks
    private ReservaService reservaService;

    // ---- Datos de apoyo ----

    private ReservaSolicitud solicitud(String ficha, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return new ReservaSolicitud(1L, 2L, ficha, fecha, inicio, fin, null);
    }

    private LocalDate futuro() {
        return LocalDate.now().plusDays(5);
    }

    /** Simula que existen el ambiente 1 y el usuario 2. */
    private Ambiente prepararAmbienteYUsuario(EstadoAmbiente estadoAmbiente) {
        Ambiente ambiente = new Ambiente();
        ambiente.setId(1L);
        ambiente.setNombre("Sala de Sistemas 1");
        ambiente.setEstado(estadoAmbiente);
        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setNombre("Ana Gómez");
        when(ambienteService.buscar(1L)).thenReturn(ambiente);
        when(usuarioService.buscar(2L)).thenReturn(usuario);
        return ambiente;
    }

    private Reserva reservaConEstado(EstadoReserva estado) {
        Ambiente ambiente = new Ambiente();
        ambiente.setId(1L);
        ambiente.setNombre("Sala de Sistemas 1");
        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setNombre("Ana Gómez");
        Reserva reserva = new Reserva();
        reserva.setId(5L);
        reserva.setAmbiente(ambiente);
        reserva.setResponsable(usuario);
        reserva.setFicha("3336092");
        reserva.setFecha(futuro());
        reserva.setHoraInicio(LocalTime.of(8, 0));
        reserva.setHoraFin(LocalTime.of(10, 0));
        reserva.setEstado(estado);
        return reserva;
    }

    // ---- Crear: casos correctos ----

    @Test
    void crear_conDatosValidos_quedaPendiente() {
        prepararAmbienteYUsuario(EstadoAmbiente.DISPONIBLE);
        when(reservaRepository.contarCruces(eq(1L), any(LocalDate.class), any(), any(LocalTime.class), any(LocalTime.class), eq(-1L)))
                .thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        ReservaRespuesta respuesta = reservaService.crear(
                solicitud("3336092", futuro(), LocalTime.of(8, 0), LocalTime.of(10, 0)));

        assertEquals(EstadoReserva.PENDIENTE, respuesta.estado());
        assertEquals(10L, respuesta.id());
        assertEquals("Sala de Sistemas 1", respuesta.ambienteNombre());
    }

    // ---- Crear: validaciones (400) ----

    @Test
    void crear_horaFinAnteriorAlInicio_lanza400() {
        ApiException error = assertThrows(ApiException.class, () ->
                reservaService.crear(solicitud("3336092", futuro(), LocalTime.of(15, 0), LocalTime.of(14, 0))));
        assertEquals(HttpStatus.BAD_REQUEST, error.getEstado());
        assertEquals("La hora de fin debe ser posterior a la hora de inicio.", error.getMessage());
    }

    @Test
    void crear_fichaConSimbolos_lanza400() {
        ApiException error = assertThrows(ApiException.class, () ->
                reservaService.crear(solicitud("33@#", futuro(), LocalTime.of(8, 0), LocalTime.of(10, 0))));
        assertEquals(HttpStatus.BAD_REQUEST, error.getEstado());
    }

    @Test
    void crear_fechaPasada_lanza400() {
        ApiException error = assertThrows(ApiException.class, () ->
                reservaService.crear(solicitud("3336092", LocalDate.now().minusDays(1), LocalTime.of(8, 0), LocalTime.of(10, 0))));
        assertEquals(HttpStatus.BAD_REQUEST, error.getEstado());
    }

    // ---- Crear: conflictos (409) ----

    @Test
    void crear_conCruceDeHorario_lanza409_yNoGuarda() {
        prepararAmbienteYUsuario(EstadoAmbiente.DISPONIBLE);
        when(reservaRepository.contarCruces(eq(1L), any(LocalDate.class), any(), any(LocalTime.class), any(LocalTime.class), eq(-1L)))
                .thenReturn(1L);

        ApiException error = assertThrows(ApiException.class, () ->
                reservaService.crear(solicitud("3336092", futuro(), LocalTime.of(9, 0), LocalTime.of(11, 0))));

        assertEquals(HttpStatus.CONFLICT, error.getEstado());
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void crear_enAmbienteEnMantenimiento_lanza409() {
        prepararAmbienteYUsuario(EstadoAmbiente.MANTENIMIENTO);

        ApiException error = assertThrows(ApiException.class, () ->
                reservaService.crear(solicitud("3336092", futuro(), LocalTime.of(8, 0), LocalTime.of(10, 0))));

        assertEquals(HttpStatus.CONFLICT, error.getEstado());
    }

    // ---- Confirmar, cancelar y eliminar ----

    @Test
    void confirmar_reservaPendiente_pasaAConfirmada() {
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reservaConEstado(EstadoReserva.PENDIENTE)));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoReserva.CONFIRMADA, reservaService.confirmar(5L).estado());
    }

    @Test
    void confirmar_reservaYaConfirmada_lanza409() {
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reservaConEstado(EstadoReserva.CONFIRMADA)));

        ApiException error = assertThrows(ApiException.class, () -> reservaService.confirmar(5L));
        assertEquals(HttpStatus.CONFLICT, error.getEstado());
    }

    @Test
    void cancelar_reservaPendiente_pasaACancelada() {
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reservaConEstado(EstadoReserva.PENDIENTE)));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoReserva.CANCELADA, reservaService.cancelar(5L).estado());
    }

    @Test
    void cancelar_reservaYaCancelada_lanza409() {
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reservaConEstado(EstadoReserva.CANCELADA)));

        ApiException error = assertThrows(ApiException.class, () -> reservaService.cancelar(5L));
        assertEquals(HttpStatus.CONFLICT, error.getEstado());
    }

    @Test
    void eliminar_reservaInexistente_lanza404() {
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class, () -> reservaService.eliminar(99L));
        assertEquals(HttpStatus.NOT_FOUND, error.getEstado());
        assertEquals("Reserva no encontrada.", error.getMessage());
    }
}
