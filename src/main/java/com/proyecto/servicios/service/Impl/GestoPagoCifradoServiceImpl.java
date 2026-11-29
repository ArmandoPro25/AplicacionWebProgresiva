package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.exception.GestoPagoCifradoException;
import com.proyecto.servicios.service.GestoPagoCifradoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

@Service
public class GestoPagoCifradoServiceImpl implements GestoPagoCifradoService {

    private static final String TRANSFORMACION = "AES/CBC/PKCS5Padding";

    private final SecretKeySpec clave;
    private final IvParameterSpec iv;

    public GestoPagoCifradoServiceImpl(
            @Value("${gestopago.crypto.secret-key:}") String secretKeyBase64,
            @Value("${gestopago.crypto.iv:}") String ivBase64) {
        if (secretKeyBase64.isBlank() || ivBase64.isBlank()) {
            this.clave = null;
            this.iv = null;
            return;
        }
        byte[] claveBytes = Base64.getDecoder().decode(secretKeyBase64);
        byte[] ivBytes = Base64.getDecoder().decode(ivBase64);
        if (claveBytes.length != 32 || ivBytes.length != 16) {
            throw new IllegalStateException("La clave AES debe medir 32 bytes y el IV 16 bytes");
        }
        this.clave = new SecretKeySpec(claveBytes, "AES");
        this.iv = new IvParameterSpec(ivBytes);
    }

    @Override
    public String cifrar(String textoPlano) {
        if (clave == null) {
            throw new GestoPagoCifradoException("El cifrado de GestoPago no está configurado");
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMACION);
            cipher.init(Cipher.ENCRYPT_MODE, clave, iv);
            byte[] cifrado = cipher.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(cifrado);
        } catch (GeneralSecurityException e) {
            throw new GestoPagoCifradoException("No fue posible cifrar el payload", e);
        }
    }
}