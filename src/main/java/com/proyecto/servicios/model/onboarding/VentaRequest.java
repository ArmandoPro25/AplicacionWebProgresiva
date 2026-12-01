package com.proyecto.servicios.model.onboarding;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class VentaRequest {

    @NotBlank(message = "El número de cuenta es obligatorio")
    @Pattern(regexp = "\\d{16}", message = "El número de cuenta debe contener exactamente 16 dígitos")
    private String numeroCuenta;

    @NotBlank(message = "La clave de idempotencia es obligatoria")
    @Size(min = 8, max = 64, message = "La clave de idempotencia debe tener entre 8 y 64 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "La clave de idempotencia solo admite letras, números, guion y guion bajo")
    private String claveIdempotencia;

    @NotNull(message = "El id del servicio es obligatorio")
    @Positive(message = "El id del servicio debe ser mayor a cero")
    private Integer idServicio;

    @NotNull(message = "El id del producto es obligatorio")
    @Positive(message = "El id del producto debe ser mayor a cero")
    private Integer idProducto;

    // Recargas (tipoFront 1)
    @Pattern(regexp = Reglas.TELEFONO, message = "El teléfono debe contener exactamente 10 dígitos")
    private String telefono;

    // Pago de servicios (tipoFront 2)
    @Pattern(regexp = "^[A-Za-z0-9]{1,100}$", message = "La referencia solo admite letras y números (máximo 100)")
    private String referencia;

    @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    @Digits(integer = 10, fraction = 2, message = "El monto admite máximo 10 enteros y 2 decimales")
    private BigDecimal montoPago;

    @NotBlank(message = "El código de verificación 2FA es obligatorio")
    @Pattern(regexp = "\\d{6}", message = "El código de verificación 2FA debe contener exactamente 6 dígitos")
    private String codigo2fa;
}