package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.CuentaBloqueadaException;
import com.proyecto.servicios.exception.OperacionInvalidaException;
import com.proyecto.servicios.exception.OperacionNoAutorizadaException;
import com.proyecto.servicios.exception.ProveedorRechazoException;
import com.proyecto.servicios.exception.UsuarioInactivoException;
import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.model.onboarding.VentaResponse;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.BloqueoService;
import com.proyecto.servicios.service.BloqueoService.ResultadoFallo;
import com.proyecto.servicios.service.GestoPagoVentaService;
import com.proyecto.servicios.service.GestoPagoVentaService.ResultadoEnvio;
import com.proyecto.servicios.service.TotpService;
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
    private final UsuarioRepository usuarioRepository;
    private final TotpService totpService;
    private final BloqueoService bloqueoService;

    public VentaServiceImpl(TransaccionRegistroService registro,
                            GestoPagoVentaService gestoPago,
                            UsuarioRepository usuarioRepository,
                            TotpService totpService,
                            BloqueoService bloqueoService) {
        this.registro = registro;
        this.gestoPago = gestoPago;
        this.usuarioRepository = usuarioRepository;
        this.totpService = totpService;
        this.bloqueoService = bloqueoService;
    }

    // Sin @Transactional a propósito: la verificación 2FA (con conteo de fallos) y la llamada al proveedor
    // no deben ocurrir dentro de la misma transacción de BD.
    @Override
    public VentaResponse procesar(VentaRequest request, String correoUsuario) {
        verificarSegundoFactor(correoUsuario, request.getCodigo2fa());

        Reserva reserva = registro.reservar(request, correoUsuario);
        Transaccion transaccion = reserva.transaccion();

        if (!reserva.nueva()) {
            return resolverRepeticion(transaccion, request);
        }
        return enviarYResolver(transaccion, request);
    }

    private void verificarSegundoFactor(String correoUsuario, String codigo2fa) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new OperacionNoAutorizadaException("Usuario no autorizado para operar"));
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("El usuario se encuentra inactivo");
        }
        bloqueoService.verificarNoBloqueada(usuario);

        if (!Boolean.TRUE.equals(usuario.getTotpActivo()) || usuario.getTotpSecreto() == null) {
            throw new OperacionInvalidaException("Debes tener activada la verificación en dos pasos para realizar compras");
        }
        if (!totpService.verificarCodigo(usuario.getTotpSecreto(), codigo2fa)) {
            log.warn("Código 2FA incorrecto al intentar comprar (usuarioId={})", usuario.getId());
            ResultadoFallo resultado = bloqueoService.registrarFallo(usuario.getId());
            if (resultado.bloqueada()) {
                long minutos = resultado.minutosBloqueo();
                throw new CuentaBloqueadaException(
                        "Cuenta bloqueada temporalmente por demasiados intentos fallidos. Intenta de nuevo en "
                                + minutos + (minutos == 1 ? " minuto." : " minutos."), minutos);
            }
            throw new OperacionNoAutorizadaException(
                    "El código de verificación es incorrecto. Intentos restantes: " + resultado.restantes());
        }
        bloqueoService.registrarExito(usuario.getId());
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
