package com.proyecto.servicios.model.onboarding;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NotificacionResponse(
        Long transaccionId,
        String tipo,
        String titulo,
        String mensaje,
        String servicio,
        String producto,
        BigDecimal monto,
        LocalDateTime fecha) {
}