package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.UsuarioPasswordRequest;
import com.proyecto.servicios.model.onboarding.UsuarioResponse;

public interface UsuarioService {

    UsuarioResponse consultarPorId(Integer id, String correoAutenticado);

    void cambiarPassword(String correoAutenticado, UsuarioPasswordRequest request);
}