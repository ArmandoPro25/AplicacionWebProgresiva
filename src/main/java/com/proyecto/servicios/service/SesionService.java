package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sesion.PlataformaSesion;
import com.proyecto.servicios.entity.usuario.Usuario;

import java.time.LocalDateTime;

public interface SesionService {

    SesionCreada crearSesion(Usuario usuario, PlataformaSesion plataforma, boolean cerrarAnterior);

    void cerrarSesion(String jti);

    boolean esSesionActiva(String jti);

    record SesionCreada(String token, LocalDateTime expiracion) {}
}