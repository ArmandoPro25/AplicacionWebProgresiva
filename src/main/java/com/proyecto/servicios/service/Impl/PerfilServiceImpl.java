package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.UsuarioNoEncontradoException;
import com.proyecto.servicios.mapper.ClienteMapper;
import com.proyecto.servicios.model.onboarding.ClienteResponse;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.PerfilService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerfilServiceImpl implements PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteMapper clienteMapper;

    public PerfilServiceImpl(UsuarioRepository usuarioRepository, ClienteMapper clienteMapper) {
        this.usuarioRepository = usuarioRepository;
        this.clienteMapper = clienteMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse miPerfil(String correoAutenticado) {
        Usuario usuario = usuarioRepository.findByCorreo(correoAutenticado)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
        // El mapeo se hace dentro de la transacción para poder leer domicilio y cuentas
        return clienteMapper.aResponse(usuario.getCliente());
    }
}