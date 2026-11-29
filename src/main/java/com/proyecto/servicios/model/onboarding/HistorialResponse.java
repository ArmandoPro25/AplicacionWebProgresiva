package com.proyecto.servicios.model.onboarding;

import java.util.List;

public record HistorialResponse(
        List<CompraResponse> compras,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas) {
}