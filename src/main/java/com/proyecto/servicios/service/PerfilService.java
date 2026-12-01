package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.ClienteResponse;

public interface PerfilService {

    ClienteResponse miPerfil(String correoAutenticado);
}