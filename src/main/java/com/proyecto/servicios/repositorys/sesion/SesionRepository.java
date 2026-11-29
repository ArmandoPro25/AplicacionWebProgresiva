package com.proyecto.servicios.repositorys.sesion;

import com.proyecto.servicios.entity.sesion.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, Long> {

    Optional<Sesion> findByUsuarioIdAndActivaTrue(Integer usuarioId);

    Optional<Sesion> findByJtiAndActivaTrue(String jti);
}