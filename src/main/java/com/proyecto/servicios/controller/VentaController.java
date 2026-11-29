package com.proyecto.servicios.controller;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.model.onboarding.VentaResponse;
import com.proyecto.servicios.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @PostMapping("/ventas")
    public ResponseEntity<ApiResponse<VentaResponse>> vender(
            @Valid @RequestBody VentaRequest request, Authentication authentication) {
        VentaResponse datos = ventaService.procesar(request, authentication.getName());

        if (datos.getEstado() == EstadoTransaccion.PROCESADA) {
            return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Operación realizada correctamente", datos));
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.exito(HttpStatus.ACCEPTED,
                "La operación está en proceso de verificación; no la repitas con otra clave", datos));
    }
}