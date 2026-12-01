package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.NotificacionRequest;
import com.proyecto.servicios.model.onboarding.NotificacionesResponse;

public interface NotificacionService {

    NotificacionesResponse consultar(String correoUsuario, NotificacionRequest request);
}