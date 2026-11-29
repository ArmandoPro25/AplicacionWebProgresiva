package com.proyecto.servicios.model.onboarding;

import com.proyecto.servicios.entity.sesion.PlataformaSesion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerificacionRequest {

    @NotBlank(message = "El código de verificación es obligatorio")
    @Pattern(regexp = "\\d{6}", message = "El código de verificación debe contener exactamente 6 dígitos")
    private String codigo;

    @NotNull(message = "La plataforma es obligatoria (WEB o MOVIL)")
    private PlataformaSesion plataforma;

    private Boolean cerrarSesionAnterior = false;
}