package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.ContrasenaInvalidaException;
import com.proyecto.servicios.exception.OperacionNoAutorizadaException;
import com.proyecto.servicios.exception.UsuarioInactivoException;
import com.proyecto.servicios.exception.UsuarioNoEncontradoException;
import com.proyecto.servicios.model.onboarding.UsuarioPasswordRequest;
import com.proyecto.servicios.model.onboarding.UsuarioResponse;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.UsuarioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse consultarPorId(Integer id, String correoAutenticado) {
        Usuario usuario = obtenerPorId(id);
        // Un usuario solo puede consultar su propia información
        if (!usuario.getCorreo().equalsIgnoreCase(correoAutenticado)) {
            throw new OperacionNoAutorizadaException("No tienes permiso para consultar a otro usuario");
        }
        return aResponse(usuario);
    }

    @Override
    @Transactional
    public void cambiarPassword(String correoAutenticado, UsuarioPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(correoAutenticado)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("El usuario se encuentra inactivo");
        }
        if (!passwordEncoder.matches(request.getPasswordActual(), usuario.getPassword())) {
            throw new ContrasenaInvalidaException("La contraseña actual es incorrecta");
        }
        if (request.getPasswordActual().equals(request.getPasswordNueva())) {
            throw new ContrasenaInvalidaException("La contraseña nueva debe ser diferente a la actual");
        }

        usuario.setPassword(passwordEncoder.encode(request.getPasswordNueva()));
        usuarioRepository.save(usuario);
        log.info("Contraseña actualizada para el usuario id={}", usuario.getId());
    }

    private Usuario obtenerPorId(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new UsuarioNoEncontradoException(
                        "No existe un usuario con el id " + id));
    }

    private UsuarioResponse aResponse(Usuario usuario) {
        UsuarioResponse response = new UsuarioResponse();
        response.setId(usuario.getId());
        response.setClienteId(usuario.getCliente().getId());
        response.setCorreo(usuario.getCorreo());
        response.setActivo(usuario.getActivo());
        response.setFechaCreacion(usuario.getFechaCreacion());
        response.setFechaActualizacion(usuario.getFechaActualizacion());
        return response;
    }
}