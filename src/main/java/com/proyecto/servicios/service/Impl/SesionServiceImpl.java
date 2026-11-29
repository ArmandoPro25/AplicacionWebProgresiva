package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.sesion.PlataformaSesion;
import com.proyecto.servicios.entity.sesion.Sesion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.SesionActivaException;
import com.proyecto.servicios.repositorys.sesion.SesionRepository;
import com.proyecto.servicios.security.JwtService;
import com.proyecto.servicios.service.SesionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class SesionServiceImpl implements SesionService {

    private final SesionRepository sesionRepository;
    private final JwtService jwtService;

    public SesionServiceImpl(SesionRepository sesionRepository, JwtService jwtService) {
        this.sesionRepository = sesionRepository;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public SesionCreada crearSesion(Usuario usuario, PlataformaSesion plataforma, boolean cerrarAnterior) {
        LocalDateTime ahora = LocalDateTime.now();

        Optional<Sesion> existente = sesionRepository.findByUsuarioIdAndActivaTrue(usuario.getId());
        if (existente.isPresent()) {
            Sesion previa = existente.get();
            boolean vigente = previa.getFechaExpiracion().isAfter(ahora);
            if (vigente && !cerrarAnterior) {
                throw new SesionActivaException(
                        "Ya existe una sesión activa en la plataforma " + previa.getPlataforma()
                                + "; debes cerrarla para continuar",
                        previa.getPlataforma());
            }
            previa.setActiva(false);
            previa.setFechaCierre(ahora);
            // flush: libera el índice único antes de insertar la sesión nueva
            sesionRepository.saveAndFlush(previa);
            log.info("Sesión anterior cerrada (usuarioId={}, plataforma={})", usuario.getId(), previa.getPlataforma());
        }

        String jti = UUID.randomUUID().toString();
        LocalDateTime expiracion = ahora.plusNanos(jwtService.getExpirationMs() * 1_000_000L);

        Sesion nueva = new Sesion();
        nueva.setUsuario(usuario);
        nueva.setJti(jti);
        nueva.setPlataforma(plataforma);
        nueva.setActiva(true);
        nueva.setFechaExpiracion(expiracion);

        try {
            sesionRepository.saveAndFlush(nueva);
        } catch (DataIntegrityViolationException e) {
            // Otro inicio de sesión del mismo usuario ganó la carrera: el índice único lo impide
            throw new SesionActivaException("Ya existe una sesión activa para este usuario", null);
        }

        String token = jwtService.generarTokenAcceso(usuario.getCorreo(), jti,
                Date.from(expiracion.atZone(ZoneId.systemDefault()).toInstant()));
        log.info("Sesión creada (usuarioId={}, plataforma={})", usuario.getId(), plataforma);
        return new SesionCreada(token, expiracion);
    }

    @Override
    @Transactional
    public void cerrarSesion(String jti) {
        sesionRepository.findByJtiAndActivaTrue(jti).ifPresent(sesion -> {
            sesion.setActiva(false);
            sesion.setFechaCierre(LocalDateTime.now());
            sesionRepository.save(sesion);
            log.info("Sesión cerrada (usuarioId={})", sesion.getUsuario().getId());
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean esSesionActiva(String jti) {
        return sesionRepository.findByJtiAndActivaTrue(jti)
                .map(sesion -> sesion.getFechaExpiracion().isAfter(LocalDateTime.now()))
                .orElse(false);
    }
}