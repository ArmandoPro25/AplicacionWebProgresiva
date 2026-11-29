package com.proyecto.servicios.model.onboarding;

import com.proyecto.servicios.entity.sesion.PlataformaSesion;

import java.time.LocalDateTime;

public record AccesoResponse(String token, LocalDateTime expiraEn, PlataformaSesion plataforma) {
}