package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.service.TotpService;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;

@Service
public class TotpServiceImpl implements TotpService {

    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BYTES_SECRETO = 20;
    private static final int PERIODO_SEGUNDOS = 30;
    private static final int DIGITOS = 6;
    private static final int VENTANA = 1; // tolera un paso antes y uno después por desfase de reloj
    private static final String EMISOR = "Onboarding";

    private final SecureRandom aleatorio = new SecureRandom();

    @Override
    public String generarSecreto() {
        byte[] bytes = new byte[BYTES_SECRETO];
        aleatorio.nextBytes(bytes);
        return codificarBase32(bytes);
    }

    @Override
    public String construirUriOtpAuth(String correo, String secreto) {
        return "otpauth://totp/" + codificar(EMISOR + ":" + correo)
                + "?secret=" + secreto
                + "&issuer=" + codificar(EMISOR)
                + "&algorithm=SHA1&digits=" + DIGITOS
                + "&period=" + PERIODO_SEGUNDOS;
    }

    @Override
    public boolean verificarCodigo(String secreto, String codigo) {
        if (secreto == null || codigo == null || !codigo.matches("\\d{" + DIGITOS + "}")) {
            return false;
        }
        byte[] clave = decodificarBase32(secreto);
        long pasoActual = Instant.now().getEpochSecond() / PERIODO_SEGUNDOS;
        boolean valido = false;
        for (int desfase = -VENTANA; desfase <= VENTANA; desfase++) {
            String esperado = generarCodigo(clave, pasoActual + desfase);
            // comparación en tiempo constante, para no filtrar información por tiempos de respuesta
            valido |= MessageDigest.isEqual(
                    esperado.getBytes(StandardCharsets.UTF_8), codigo.getBytes(StandardCharsets.UTF_8));
        }
        return valido;
    }

    private String generarCodigo(byte[] clave, long contador) {
        try {
            byte[] datos = ByteBuffer.allocate(8).putLong(contador).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(clave, "HmacSHA1"));
            byte[] hash = mac.doFinal(datos);
            int offset = hash[hash.length - 1] & 0x0F;
            int binario = ((hash[offset] & 0x7F) << 24) | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8) | (hash[offset + 3] & 0xFF);
            return String.format("%0" + DIGITOS + "d", binario % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible generar el código TOTP", e);
        }
    }

    private String codificarBase32(byte[] datos) {
        StringBuilder resultado = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : datos) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                resultado.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
            buffer &= (1 << bits) - 1;
        }
        if (bits > 0) {
            resultado.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return resultado.toString();
    }

    private byte[] decodificarBase32(String texto) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;
        for (char c : texto.toCharArray()) {
            int valor = BASE32.indexOf(c);
            if (valor < 0) {
                throw new IllegalArgumentException("Secreto TOTP inválido");
            }
            buffer = (buffer << 5) | valor;
            bits += 5;
            if (bits >= 8) {
                salida.write((buffer >> (bits - 8)) & 0xFF);
                bits -= 8;
            }
            buffer &= (1 << bits) - 1;
        }
        return salida.toByteArray();
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }
}