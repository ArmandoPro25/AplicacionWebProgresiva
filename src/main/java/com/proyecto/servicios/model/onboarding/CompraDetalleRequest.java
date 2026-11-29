package com.proyecto.servicios.model.onboarding;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompraDetalleRequest {

    @NotNull(message = "El id de la transacción es obligatorio")
    @Positive(message = "El id de la transacción debe ser mayor a cero")
    private Long transaccionId;
}