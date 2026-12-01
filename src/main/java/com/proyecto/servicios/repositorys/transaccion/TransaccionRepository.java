package com.proyecto.servicios.repositorys.transaccion;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {

    Optional<Transaccion> findByCuentaIdAndClaveIdempotencia(Integer cuentaId, String claveIdempotencia);

    List<Transaccion> findByEstadoInAndFechaEnvioBetween(
        Collection<EstadoTransaccion> estados, LocalDateTime desde, LocalDateTime hasta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaccion t where t.id = :id")
    Optional<Transaccion> findByIdParaActualizar(@Param("id") Long id);

    @EntityGraph(attributePaths = "cuenta")
    Page<Transaccion> findByCuenta_Cliente_IdAndEstado(Integer clienteId, EstadoTransaccion estado, Pageable pageable);

    @EntityGraph(attributePaths = "cuenta")
    Optional<Transaccion> findByIdAndCuenta_Cliente_IdAndEstado(Long id, Integer clienteId, EstadoTransaccion estado);

    @EntityGraph(attributePaths = "cuenta")
    Page<Transaccion> findByCuenta_Cliente_Id(Integer clienteId, Pageable pageable);

    long countByCuenta_Cliente_IdAndEstadoIn(Integer clienteId, Collection<EstadoTransaccion> estados);
}