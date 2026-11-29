package com.proyecto.servicios.exception;

import com.proyecto.servicios.entity.sesion.PlataformaSesion;

public class SesionActivaException extends RuntimeException {

    private final PlataformaSesion plataformaActiva;

    public SesionActivaException(String message, PlataformaSesion plataformaActiva) {
        super(message);
        this.plataformaActiva = plataformaActiva;
    }

    public PlataformaSesion getPlataformaActiva() {
        return plataformaActiva;
    }
}