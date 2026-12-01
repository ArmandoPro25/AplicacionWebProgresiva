package com.proyecto.servicios.model.onboarding;

import java.math.BigDecimal;

public record CuentaResumenResponse(String numeroCuenta, BigDecimal saldo, String estatus) {
}