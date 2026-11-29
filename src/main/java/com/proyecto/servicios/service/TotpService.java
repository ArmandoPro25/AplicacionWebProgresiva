package com.proyecto.servicios.service;

public interface TotpService {

    String generarSecreto();

    String construirUriOtpAuth(String correo, String secreto);

    boolean verificarCodigo(String secreto, String codigo);
}