package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.CuentaBloqueadaException;
import com.proyecto.servicios.exception.UsuarioNoEncontradoException;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.BloqueoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@Slf4j
public class BloqueoServiceImpl implements BloqueoService {

    private final UsuarioRepository usuarioRepository;

    @Value("${seguridad.bloqueo.max-intentos:5}")
    private int maxIntentos;

    @Value("${seguridad.bloqueo.minutos:15}")
    private int minutosBloqueo;

    public BloqueoServiceImpl(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void verificarNoBloqueada(Usuario usuario) {
        LocalDateTime hasta = usuario.getBloqueadoHasta();
        LocalDateTime ahora = LocalDateTime.now();
        if (hasta != null && hasta.isAfter(ahora)) {
            long minutos = minutosRestantes(ahora, hasta);
            throw new CuentaBloqueadaException(mensajeBloqueo(minutos), minutos);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ResultadoFallo registrarFallo(Integer usuarioId) {
        Usuario usuario = usuarioRepository.findByIdParaActualizar(usuarioId)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
        LocalDateTime ahora = LocalDateTime.now();

        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
            return new ResultadoFallo(true, 0, minutosRestantes(ahora, usuario.getBloqueadoHasta()));
        }

        int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
        if (intentos >= maxIntentos) {
            usuario.setBloqueadoHasta(ahora.plusMinutes(minutosBloqueo));
            usuario.setIntentosFallidos((short) 0);
            usuarioRepository.save(usuario);
            log.warn("Cuenta bloqueada temporalmente por intentos fallidos (usuarioId={}, minutos={})",
                    usuarioId, minutosBloqueo);
            return new ResultadoFallo(true, 0, minutosBloqueo);
        }

        usuario.setIntentosFallidos((short) intentos);
        usuarioRepository.save(usuario);
        return new ResultadoFallo(false, maxIntentos - intentos, 0);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarExito(Integer usuarioId) {
        usuarioRepository.reiniciarBloqueo(usuarioId);
    }

    private long minutosRestantes(LocalDateTime desde, LocalDateTime hasta) {
        long segundos = Math.max(1, Duration.between(desde, hasta).getSeconds());
        return (segundos + 59) / 60;
    }

    static String mensajeBloqueo(long minutos) {
        return "Cuenta bloqueada temporalmente por demasiados intentos fallidos. Intenta de nuevo en "
                + minutos + (minutos == 1 ? " minuto." : " minutos.");
    }
}