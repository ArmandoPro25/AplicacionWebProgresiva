package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.CompraDetalleRequest;
import com.proyecto.servicios.model.onboarding.CompraResponse;
import com.proyecto.servicios.model.onboarding.HistorialRequest;
import com.proyecto.servicios.model.onboarding.HistorialResponse;
import com.proyecto.servicios.service.HistorialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HistorialController {

    private final HistorialService historialService;

    public HistorialController(HistorialService historialService) {
        this.historialService = historialService;
    }

    @PostMapping("/ventas/historial")
    public ResponseEntity<ApiResponse<HistorialResponse>> historial(
            @Valid @RequestBody HistorialRequest request, Authentication authentication) {
        HistorialResponse datos = historialService.consultar(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Historial consultado correctamente", datos));
    }

    @PostMapping("/ventas/historial/detalle")
    public ResponseEntity<ApiResponse<CompraResponse>> detalle(
            @Valid @RequestBody CompraDetalleRequest request, Authentication authentication) {
        CompraResponse datos = historialService.detalle(authentication.getName(), request.getTransaccionId());
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Compra consultada correctamente", datos));
    }
}