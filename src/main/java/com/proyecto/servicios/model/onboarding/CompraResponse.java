package com.proyecto.servicios.model.onboarding;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CompraResponse(
        Long transaccionId,
        LocalDateTime fecha,
        String numeroCuenta,
        Integer idServicio,
        Integer idProducto,
        String servicio,
        String producto,
        String telefono,
        String referencia,
        BigDecimal monto,
        String numAutorizacion,
        Long idTransaccionProveedor) {
}