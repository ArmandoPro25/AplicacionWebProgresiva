package com.proyecto.servicios.model.onboarding;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificacionRequest {

    @Min(value = 0, message = "La página no puede ser negativa")
    private int pagina = 0;

    @Min(value = 1, message = "El tamaño mínimo es 1")
    @Max(value = 50, message = "El tamaño máximo es 50")
    private int tamano = 20;
}