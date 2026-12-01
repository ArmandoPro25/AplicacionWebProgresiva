package com.proyecto.servicios.model.onboarding;

import java.util.List;

public record NotificacionesResponse(
        List<NotificacionResponse> notificaciones,
        long pendientes,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas) {
}