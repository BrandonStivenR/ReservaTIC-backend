package com.reservatic.repository;

import com.reservatic.model.Ambiente;
import com.reservatic.model.EstadoAmbiente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Acceso a datos de los ambientes TIC. */
public interface AmbienteRepository extends JpaRepository<Ambiente, Long> {

    boolean existsByCodigo(String codigo);

    // Para actualizar: el código puede repetirse solo si pertenece al mismo ambiente
    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Ambiente> findByEstado(EstadoAmbiente estado);
}
