package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.exception.ProveedorRechazoException;
import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.model.onboarding.VentaResponse;
import com.proyecto.servicios.service.GestoPagoVentaService;
import com.proyecto.servicios.service.GestoPagoVentaService.ResultadoEnvio;
import com.proyecto.servicios.service.TransaccionRegistroService;
import com.proyecto.servicios.service.TransaccionRegistroService.Reserva;
import com.proyecto.servicios.service.VentaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class VentaServiceImpl implements VentaService {

    private static final String CODIGO_ERROR_INTERNO = "INT";

    private final TransaccionRegistroService registro;
    private final GestoPagoVentaService gestoPago;

    public VentaServiceImpl(TransaccionRegistroService registro, GestoPagoVentaService gestoPago) {
        this.registro = registro;
        this.gestoPago = gestoPago;
    }

    // Sin @Transactional a propósito: la llamada al proveedor no debe ocurrir dentro de una transacción de BD.
    @Override
    public VentaResponse procesar(VentaRequest request, String correoUsuario) {
        Reserva reserva = registro.reservar(request, correoUsuario);
        Transaccion transaccion = reserva.transaccion();

        if (!reserva.nueva()) {
            return resolverRepeticion(transaccion, request);
        }
        return enviarYResolver(transaccion, request);
    }

    private VentaResponse resolverRepeticion(Transaccion transaccion, VentaRequest request) {
        log.info("Solicitud repetida (transaccionId={}, estado={})", transaccion.getId(), transaccion.getEstado());
        return switch (transaccion.getEstado()) {
            case FALLIDA -> throw new ProveedorRechazoException(
                    "La operación fue rechazada y no se realizó ningún cargo; usa una nueva clave de idempotencia para reintentar");
            default -> aResponse(transaccion, request);
        };
    }

    private VentaResponse enviarYResolver(Transaccion transaccion, VentaRequest request) {
        ResultadoEnvio envio;
        try {
            envio = gestoPago.enviarVenta(transaccion);
        } catch (RuntimeException e) {
            // enviarVenta solo lanza antes de salir a la red (token o cifrado): nada se envió, se reembolsa
            registro.marcarFallidaYReembolsar(transaccion.getId(), CODIGO_ERROR_INTERNO);
            throw e;
        }

        Transaccion resultado;
        switch (envio.resultado()) {
            case EXITO -> resultado = registro.marcarProcesada(
                    transaccion.getId(), envio.codigo(), envio.numAutorizacion(), envio.idTx());
            case RECHAZADA -> {
                registro.marcarFallidaYReembolsar(transaccion.getId(), envio.codigo());
                throw new ProveedorRechazoException(
                        "El servicio de pagos rechazó la operación; no se realizó ningún cargo");
            }
            default -> resultado = registro.marcarIncierta(transaccion.getId(), envio.codigo());
        }
        return aResponse(resultado, request);
    }

    private VentaResponse aResponse(Transaccion t, VentaRequest request) {
        VentaResponse response = new VentaResponse();
        response.setTransaccionId(t.getId());
        response.setClaveIdempotencia(t.getClaveIdempotencia());
        response.setEstado(t.getEstado());
        response.setNumeroCuenta(request.getNumeroCuenta());
        response.setIdServicio(t.getIdServicio());
        response.setIdProducto(t.getIdProducto());
        response.setMonto(t.getMonto());
        response.setNumAutorizacion(t.getNumAutorizacion());
        response.setFecha(t.getFechaCreacion());
        return response;
    }
}