package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.transaccion.Transaccion;

public interface GestoPagoVentaService {

    ResultadoEnvio enviarVenta(Transaccion transaccion);

    ResultadoConfirmacion confirmarVenta(Transaccion transaccion);

    enum Resultado { EXITO, RECHAZADA, INCIERTA }

    enum Confirmacion { APLICADA, NO_APLICADA, SIN_RESPUESTA }

    record ResultadoEnvio(Resultado resultado, String codigo, String numAutorizacion, Long idTx) {}

    record ResultadoConfirmacion(Confirmacion resultado, String codigo, String numAutorizacion, Long idTx) {}
}