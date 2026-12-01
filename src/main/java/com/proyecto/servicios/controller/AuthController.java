package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.onboarding.AccesoResponse;
import com.proyecto.servicios.model.onboarding.Configuracion2faResponse;
import com.proyecto.servicios.model.onboarding.LoginRequest;
import com.proyecto.servicios.model.onboarding.LoginResponse;
import com.proyecto.servicios.model.onboarding.VerificacionRequest;
import com.proyecto.servicios.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import com.proyecto.servicios.model.onboarding.RecuperacionRequest;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse datos = authService.login(request);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK,
                "Credenciales correctas; falta completar el segundo factor", datos));
    }

    @PostMapping("/auth/2fa/configurar")
    public ResponseEntity<ApiResponse<Configuracion2faResponse>> configurar(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Configuracion2faResponse datos = authService.configurarSegundoFactor(authorization);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK,
                "Escanea el código en tu aplicación autenticadora y confirma con un código de 6 dígitos", datos));
    }

    @PostMapping("/auth/2fa/verificar")
    public ResponseEntity<ApiResponse<AccesoResponse>> verificar(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody VerificacionRequest request) {
        AccesoResponse datos = authService.verificarSegundoFactor(authorization, request);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Inicio de sesión exitoso", datos));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Sesión cerrada correctamente", null));
    }

    @PostMapping("/auth/recuperar")
    public ResponseEntity<ApiResponse<Void>> recuperar(@Valid @RequestBody RecuperacionRequest request) {
        authService.recuperarPassword(request);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK,
                "Contraseña restablecida correctamente; ya puedes iniciar sesión", null));
    }
}