package com.proyecto.servicios.model.catalogo;

import java.util.List;

public record CatalogoResponse(
        List<ProductoCatalogoResponse> productos,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas) {
}