package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.NotificacionRequest;
import com.proyecto.servicios.model.onboarding.NotificacionesResponse;
import com.proyecto.servicios.service.NotificacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping("/notificaciones")
    public ResponseEntity<ApiResponse<NotificacionesResponse>> consultar(
            @Valid @RequestBody NotificacionRequest request, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Notificaciones consultadas correctamente",
                notificacionService.consultar(authentication.getName(), request)));
    }
}