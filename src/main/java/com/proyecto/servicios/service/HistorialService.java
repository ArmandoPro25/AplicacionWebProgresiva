package com.proyecto.servicios.service;

import com.proyecto.servicios.model.onboarding.CompraResponse;
import com.proyecto.servicios.model.onboarding.HistorialRequest;
import com.proyecto.servicios.model.onboarding.HistorialResponse;

public interface HistorialService {

    HistorialResponse consultar(String correoUsuario, HistorialRequest request);

    CompraResponse detalle(String correoUsuario, Long transaccionId);
}