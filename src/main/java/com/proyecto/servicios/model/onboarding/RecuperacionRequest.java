package com.proyecto.servicios.model.onboarding;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Locale;

@Getter
@Setter
public class RecuperacionRequest {

    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 100, message = "El correo debe tener máximo 100 caracteres")
    private String correo;

    @NotBlank(message = "El código de verificación es obligatorio")
    @Pattern(regexp = "\\d{6}", message = "El código de verificación debe contener exactamente 6 dígitos")
    private String codigo;

    @NotBlank(message = "La contraseña nueva es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña nueva debe tener entre 8 y 72 caracteres")
    @Pattern(regexp = Reglas.PASSWORD,
             message = "La contraseña nueva debe incluir mayúscula, minúscula, número y carácter especial, sin espacios ni emojis")
    private String passwordNueva;

    public void setCorreo(String correo) { this.correo = correo == null ? null : correo.toLowerCase(Locale.ROOT); }
}