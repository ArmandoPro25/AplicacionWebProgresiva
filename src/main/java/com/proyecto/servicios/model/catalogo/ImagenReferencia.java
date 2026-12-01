package com.proyecto.servicios.model.catalogo;

import org.springframework.http.MediaType;

public record ImagenReferencia(
        byte[] contenido,
        MediaType tipoContenido) {
}
