package com.proyecto.servicios.model.onboarding;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HistorialRequest {

    @Min(value = 0, message = "La página no puede ser negativa")
    private Integer pagina = 0;

    @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
    @Max(value = 50, message = "El tamaño de página no puede ser mayor a 50")
    private Integer tamano = 10;
}