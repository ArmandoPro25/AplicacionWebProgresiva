package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.client.GestoPagoTransaccionClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.exception.ProductoServiceException;
import com.proyecto.servicios.model.gestopago.GestoPagoTxResponse;
import com.proyecto.servicios.service.GestoPagoCifradoService;
import com.proyecto.servicios.service.GestoPagoTokenService;
import com.proyecto.servicios.service.GestoPagoVentaService;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Slf4j
public class GestoPagoVentaServiceImpl implements GestoPagoVentaService {

    private static final String CODIGO_EXITO = "01";
    private static final String CODIGO_SALDO_PROVEEDOR_INSUFICIENTE = "02";
    private static final String CODIGO_YA_APLICADA = "06";
    private static final String CODIGO_NO_APLICADA = "70";

    private final GestoPagoTransaccionClient client;
    private final GestoPagoTokenService tokenService;
    private final GestoPagoCifradoService cifradoService;
    private final ObjectMapper objectMapper;

    @Value("${gestopago.auth.id-distribuidor}")
    private Integer idDistribuidor;

    @Value("${gestopago.auth.codigo-dispositivo}")
    private String codigoDispositivo;

    @Value("${product-service.api-key:}")
    private String apiKey;

    public GestoPagoVentaServiceImpl(GestoPagoTransaccionClient client,
                                     GestoPagoTokenService tokenService,
                                     GestoPagoCifradoService cifradoService,
                                     ObjectMapper objectMapper) {
        this.client = client;
        this.tokenService = tokenService;
        this.cifradoService = cifradoService;
        this.objectMapper = objectMapper;
    }

    @Override
    public ResultadoEnvio enviarVenta(Transaccion transaccion) {
        // Todo lo que puede fallar ANTES de salir a la red va fuera del try: si lanza, nada se envió.
        String authorization = authorization();
        String formulario = formulario(transaccion);

        log.info("Enviando venta a GestoPago (upc={})", transaccion.getUpc());
        try {
            GestoPagoTxResponse respuesta = client.sendTx(authorization, apiKeyHeader(), formulario);
            return interpretarEnvio(respuesta, transaccion.getUpc());

        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            log.error("GestoPago rechazó la autenticación (upc={}, status={})", transaccion.getUpc(), e.status());
            return new ResultadoEnvio(Resultado.RECHAZADA, "AUTH", null, null);

        } catch (FeignException e) {
            log.error("Resultado incierto al enviar venta (upc={}, status={})", transaccion.getUpc(), e.status());
            return new ResultadoEnvio(Resultado.INCIERTA, null, null, null);

        } catch (Exception e) {
            log.error("Error inesperado al enviar venta (upc={}, tipo={})",
                    transaccion.getUpc(), e.getClass().getSimpleName());
            return new ResultadoEnvio(Resultado.INCIERTA, null, null, null);
        }
    }

    @Override
    public ResultadoConfirmacion confirmarVenta(Transaccion transaccion) {
        String authorization = authorization();
        String formulario = formulario(transaccion);

        log.info("Consultando confirmación en GestoPago (upc={})", transaccion.getUpc());
        try {
            GestoPagoTxResponse respuesta = client.confirmTx(authorization, apiKeyHeader(), formulario);
            String codigo = respuesta != null ? respuesta.codigo() : null;
            Confirmacion resultado = switch (codigo == null ? "" : codigo) {
                case CODIGO_YA_APLICADA -> Confirmacion.APLICADA;
                case CODIGO_NO_APLICADA -> Confirmacion.NO_APLICADA;
                default -> Confirmacion.SIN_RESPUESTA;
            };
            log.info("Confirmación recibida (upc={}, codigo={}, resultado={})",
                    transaccion.getUpc(), codigo, resultado);
            return new ResultadoConfirmacion(resultado, codigo,
                    respuesta != null ? respuesta.getNumAutorizacion() : null,
                    respuesta != null ? respuesta.idTransaccionProveedor() : null);

        } catch (Exception e) {
            log.warn("Sin respuesta de confirmación (upc={}, tipo={})",
                    transaccion.getUpc(), e.getClass().getSimpleName());
            return new ResultadoConfirmacion(Confirmacion.SIN_RESPUESTA, null, null, null);
        }
    }

    private ResultadoEnvio interpretarEnvio(GestoPagoTxResponse respuesta, String upc) {
        String codigo = respuesta != null ? respuesta.codigo() : null;
        Resultado resultado = switch (codigo == null ? "" : codigo) {
            case CODIGO_EXITO, CODIGO_YA_APLICADA -> Resultado.EXITO;
            case CODIGO_SALDO_PROVEEDOR_INSUFICIENTE -> Resultado.RECHAZADA;
            default -> Resultado.INCIERTA; // 82 (timeout) o cualquier código desconocido: conciliar
        };
        log.info("Respuesta de GestoPago (upc={}, codigo={}, resultado={})", upc, codigo, resultado);

        if (resultado != Resultado.EXITO && respuesta != null && respuesta.getMensaje() != null) {
            log.warn("Detalle del proveedor (upc={}): {}", upc, recortar(respuesta.getMensaje().getTexto()));
        }

        return new ResultadoEnvio(resultado, codigo,
                respuesta != null ? respuesta.getNumAutorizacion() : null,
                respuesta != null ? respuesta.idTransaccionProveedor() : null);
    }

    private String authorization() {
        GestoPagoToken token = tokenService.obtenerTokenActivo(idDistribuidor, codigoDispositivo)
                .orElseThrow(() -> new ProductoServiceException("No hay un token vigente de GestoPago disponible"));
        return "Bearer " + token.getToken();
    }

    private String apiKeyHeader() {
        return (apiKey == null || apiKey.isBlank()) ? null : apiKey;
    }

    /** El mismo payload se usa en sendTx y confirmTx: el proveedor exige parámetros idénticos. */
    private String formulario(Transaccion t) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("idProducto", t.getIdProducto());
        payload.put("idServicio", t.getIdServicio());
        payload.put("telefono", t.getTelefono());
        payload.put("horaLocal", t.getHoraLocal());
        if (t.getReferencia() != null) {
            payload.put("referencia", t.getReferencia());
            payload.put("montoPago", t.getMonto());
        }
        payload.put("upc", t.getUpc());
        payload.put("unidad", String.format("%03d", idDistribuidor));

        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No fue posible armar el payload de GestoPago", e);
        }
        String cifrado = cifradoService.cifrar(json);
        return "random=" + codificar(String.valueOf(System.currentTimeMillis()))
                + "&signed=" + codificar(cifrado);
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private String recortar(String texto) {
        if (texto == null) {
            return "(sin texto)";
        }
        return texto.length() > 300 ? texto.substring(0, 300) + "..." : texto;
    }
}