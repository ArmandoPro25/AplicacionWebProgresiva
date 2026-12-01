package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.CuentaResumenResponse;
import com.proyecto.servicios.service.CuentaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @PostMapping("/cuentas/mis-cuentas")
    public ResponseEntity<ApiResponse<List<CuentaResumenResponse>>> misCuentas(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Cuentas consultadas correctamente",
                cuentaService.misCuentas(authentication.getName())));
    }
}