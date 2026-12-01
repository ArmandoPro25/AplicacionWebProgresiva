package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.usuario.Usuario;

public interface BloqueoService {

    record ResultadoFallo(boolean bloqueada, int restantes, long minutosBloqueo) {
    }
    
    void verificarNoBloqueada(Usuario usuario);

    ResultadoFallo registrarFallo(Integer usuarioId);

    void registrarExito(Integer usuarioId);
}