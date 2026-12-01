package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.ClienteResponse;
import com.proyecto.servicios.service.PerfilService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PerfilController {

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @PostMapping("/perfil")
    public ResponseEntity<ApiResponse<ClienteResponse>> miPerfil(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Perfil consultado correctamente",
                perfilService.miPerfil(authentication.getName())));
    }
}