package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.CredencialesInvalidasException;
import com.proyecto.servicios.exception.OperacionInvalidaException;
import com.proyecto.servicios.exception.UsuarioInactivoException;
import com.proyecto.servicios.model.onboarding.AccesoResponse;
import com.proyecto.servicios.model.onboarding.Configuracion2faResponse;
import com.proyecto.servicios.model.onboarding.EstadoLogin;
import com.proyecto.servicios.model.onboarding.LoginRequest;
import com.proyecto.servicios.model.onboarding.LoginResponse;
import com.proyecto.servicios.model.onboarding.VerificacionRequest;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.security.JwtService;
import com.proyecto.servicios.service.AuthService;
import com.proyecto.servicios.service.SesionService;
import com.proyecto.servicios.service.SesionService.SesionCreada;
import com.proyecto.servicios.service.TotpService;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final String PREFIJO_BEARER = "Bearer ";
    private static final String MENSAJE_TOKEN_INVALIDO = "El token temporal falta, expiró o es inválido";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TotpService totpService;
    private final SesionService sesionService;

    public AuthServiceImpl(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                           JwtService jwtService, TotpService totpService, SesionService sesionService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.totpService = totpService;
        this.sesionService = sesionService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o contraseña incorrectos"));

        if (!usuario.getActivo()) {
            throw new UsuarioInactivoException("El usuario se encuentra inactivo");
        }
        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }

        EstadoLogin estado = Boolean.TRUE.equals(usuario.getTotpActivo())
                ? EstadoLogin.REQUIERE_2FA
                : EstadoLogin.REQUIERE_CONFIGURACION_2FA;
        return new LoginResponse(estado, jwtService.generarTokenTemporal(usuario.getCorreo()));
    }

    @Override
    public Configuracion2faResponse configurarSegundoFactor(String authorization) {
        Usuario usuario = usuarioDeTokenTemporal(authorization);
        if (Boolean.TRUE.equals(usuario.getTotpActivo())) {
            throw new OperacionInvalidaException("El segundo factor ya está configurado");
        }
        String secreto = totpService.generarSecreto();
        usuario.setTotpSecreto(secreto);
        usuarioRepository.save(usuario);
        log.info("Segundo factor en configuración (usuarioId={})", usuario.getId());
        return new Configuracion2faResponse(secreto, totpService.construirUriOtpAuth(usuario.getCorreo(), secreto));
    }

    // Sin @Transactional a propósito: si hay una sesión activa (409), la activación del 2FA no debe deshacerse
    @Override
    public AccesoResponse verificarSegundoFactor(String authorization, VerificacionRequest request) {
        Usuario usuario = usuarioDeTokenTemporal(authorization);
        if (usuario.getTotpSecreto() == null) {
            throw new OperacionInvalidaException("Primero debes configurar el segundo factor");
        }
        if (!totpService.verificarCodigo(usuario.getTotpSecreto(), request.getCodigo())) {
            log.warn("Código de segundo factor incorrecto (usuarioId={})", usuario.getId());
            throw new CredencialesInvalidasException("El código de verificación es incorrecto");
        }
        if (!Boolean.TRUE.equals(usuario.getTotpActivo())) {
            usuario.setTotpActivo(true);
            usuarioRepository.save(usuario);
            log.info("Segundo factor activado (usuarioId={})", usuario.getId());
        }

        SesionCreada sesion = sesionService.crearSesion(
                usuario, request.getPlataforma(), Boolean.TRUE.equals(request.getCerrarSesionAnterior()));
        return new AccesoResponse(sesion.token(), sesion.expiracion(), request.getPlataforma());
    }

    @Override
    public void logout(String authorization) {
        String token = extraerToken(authorization);
        try {
            sesionService.cerrarSesion(jwtService.extraerJti(token));
        } catch (JwtException | IllegalArgumentException e) {
            throw new CredencialesInvalidasException("El token es inválido");
        }
    }

    private Usuario usuarioDeTokenTemporal(String authorization) {
        String token = extraerToken(authorization);
        String correo;
        try {
            if (!JwtService.TIPO_PRE_2FA.equals(jwtService.extraerTipo(token))) {
                throw new CredencialesInvalidasException(MENSAJE_TOKEN_INVALIDO);
            }
            correo = jwtService.extraerCorreo(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw new CredencialesInvalidasException(MENSAJE_TOKEN_INVALIDO);
        }
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_TOKEN_INVALIDO));
        if (!usuario.getActivo()) {
            throw new UsuarioInactivoException("El usuario se encuentra inactivo");
        }
        return usuario;
    }

    private String extraerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(PREFIJO_BEARER)) {
            throw new CredencialesInvalidasException(MENSAJE_TOKEN_INVALIDO);
        }
        return authorization.substring(PREFIJO_BEARER.length());
    }
}