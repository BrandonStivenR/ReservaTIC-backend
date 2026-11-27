package com.reservatic.repository;

import com.reservatic.model.EstadoReserva;
import com.reservatic.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

/** Acceso a datos de las reservas. */
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByEstado(EstadoReserva estado);

    List<Reserva> findByAmbienteId(Long ambienteId);

    List<Reserva> findByEstadoAndAmbienteId(EstadoReserva estado, Long ambienteId);

    boolean existsByAmbienteId(Long ambienteId);

    boolean existsByResponsableId(Long responsableId);

    /**
     * Cuenta las reservas que se cruzan con la franja pedida: mismo ambiente, misma fecha,
     * estado activo y horarios que se traslapan (inicio existente < fin nuevo Y fin existente > inicio nuevo).
     * Una reserva que termina a las 10:00 NO se cruza con otra que empieza a las 10:00.
     * excluirId permite ignorar la propia reserva cuando se está actualizando (-1 si es nueva).
     */
    @Query("select count(r) from Reserva r "
         + "where r.ambiente.id = :ambienteId and r.fecha = :fecha "
         + "and r.estado in :estados "
         + "and r.horaInicio < :fin and r.horaFin > :inicio "
         + "and r.id <> :excluirId")
    long contarCruces(@Param("ambienteId") Long ambienteId,
                      @Param("fecha") LocalDate fecha,
                      @Param("estados") Collection<EstadoReserva> estados,
                      @Param("inicio") LocalTime inicio,
                      @Param("fin") LocalTime fin,
                      @Param("excluirId") Long excluirId);
}
