package com.proyecto.servicios.model.catalogo;

public record ProductoCatalogoResponse(
        Integer id,
        Integer idServicio,
        Integer idProducto,
        String servicio,
        String producto,
        String descripcion,
        Double precio,
        Integer idCategoria,
        String categoria,
        Integer tipoFront,
        boolean requiereReferencia,
        boolean disponible,
        String imagenReferenciaUrl,
        String logoUrl) {
}