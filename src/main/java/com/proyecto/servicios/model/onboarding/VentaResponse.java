package com.proyecto.servicios.model.onboarding;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class VentaResponse {

    private Long transaccionId;
    private String claveIdempotencia;
    private EstadoTransaccion estado;
    private String numeroCuenta;
    private Integer idServicio;
    private Integer idProducto;
    private BigDecimal monto;
    private String numAutorizacion;
    private LocalDateTime fecha;
}