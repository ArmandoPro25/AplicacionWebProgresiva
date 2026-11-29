package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.model.onboarding.VentaRequest;

public interface TransaccionRegistroService {

    Reserva reservar(VentaRequest request, String correoUsuario);

    Transaccion marcarProcesada(Long transaccionId, String codigo, String numAutorizacion, Long idTxProveedor);

    Transaccion marcarFallidaYReembolsar(Long transaccionId, String codigo);

    Transaccion marcarIncierta(Long transaccionId, String codigo);

    Transaccion registrarIntentoConciliacion(Long transaccionId);

    record Reserva(Transaccion transaccion, boolean nueva) {}
}