package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.model.onboarding.VentaResponse;

public interface VentaService {
    VentaResponse procesar(VentaRequest request, String correoUsuario);
}