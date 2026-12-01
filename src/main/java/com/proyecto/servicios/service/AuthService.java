package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.AccesoResponse;
import com.proyecto.servicios.model.onboarding.Configuracion2faResponse;
import com.proyecto.servicios.model.onboarding.LoginRequest;
import com.proyecto.servicios.model.onboarding.LoginResponse;
import com.proyecto.servicios.model.onboarding.VerificacionRequest;
import com.proyecto.servicios.model.onboarding.RecuperacionRequest;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    Configuracion2faResponse configurarSegundoFactor(String authorization);

    AccesoResponse verificarSegundoFactor(String authorization, VerificacionRequest request);

    void logout(String authorization);

    void recuperarPassword(RecuperacionRequest request);
}