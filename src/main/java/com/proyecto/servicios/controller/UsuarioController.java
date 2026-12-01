package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.UsuarioConsultaRequest;
import com.proyecto.servicios.model.onboarding.UsuarioPasswordRequest;
import com.proyecto.servicios.model.onboarding.UsuarioResponse;
import com.proyecto.servicios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/usuarios/consultar")
    public ResponseEntity<ApiResponse<UsuarioResponse>> consultar(
            @Valid @RequestBody UsuarioConsultaRequest request, Authentication authentication) {
        UsuarioResponse datos = usuarioService.consultarPorId(request.getId(), authentication.getName());
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Usuario consultado correctamente", datos));
    }

    @PutMapping("/usuarios/password")
    public ResponseEntity<ApiResponse<Void>> cambiarPassword(
            @Valid @RequestBody UsuarioPasswordRequest request, Authentication authentication) {
        usuarioService.cambiarPassword(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Contraseña actualizada correctamente", null));
    }
}