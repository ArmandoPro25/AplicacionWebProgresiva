package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.CuentaBloqueadaException;
import com.proyecto.servicios.exception.OperacionNoAutorizadaException;
import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.model.onboarding.VentaResponse;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.BloqueoService;
import com.proyecto.servicios.service.BloqueoService.ResultadoFallo;
import com.proyecto.servicios.service.GestoPagoVentaService;
import com.proyecto.servicios.service.GestoPagoVentaService.Resultado;
import com.proyecto.servicios.service.GestoPagoVentaService.ResultadoEnvio;
import com.proyecto.servicios.service.TotpService;
import com.proyecto.servicios.service.TransaccionRegistroService;
import com.proyecto.servicios.service.TransaccionRegistroService.Reserva;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    @Mock
    private TransaccionRegistroService registro;

    @Mock
    private GestoPagoVentaService gestoPago;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TotpService totpService;

    @Mock
    private BloqueoService bloqueoService;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Usuario usuario;
    private VentaRequest request;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(10);
        usuario.setCorreo("cliente@correo.com");
        usuario.setActivo(true);
        usuario.setTotpActivo(true);
        usuario.setTotpSecreto("JBSWY3DPEHPK3PXP");

        request = new VentaRequest();
        request.setNumeroCuenta("1234567890123456");
        request.setClaveIdempotencia("clave-idempotencia-1");
        request.setIdServicio(79);
        request.setIdProducto(100);
        request.setTelefono("5512345678");
        request.setCodigo2fa("123456");
    }

    @Test
    void procesar_codigo2faCorrecto_realizaCompra() {
        Transaccion pendiente = crearTransaccion(EstadoTransaccion.PENDIENTE);
        Transaccion procesada = crearTransaccion(EstadoTransaccion.PROCESADA);
        procesada.setNumAutorizacion("AUTH999");

        when(usuarioRepository.findByCorreo("cliente@correo.com")).thenReturn(Optional.of(usuario));
        when(totpService.verificarCodigo("JBSWY3DPEHPK3PXP", "123456")).thenReturn(true);
        when(registro.reservar(request, "cliente@correo.com")).thenReturn(new Reserva(pendiente, true));
        when(gestoPago.enviarVenta(pendiente)).thenReturn(new ResultadoEnvio(Resultado.EXITO, "01", "AUTH999", 500L));
        when(registro.marcarProcesada(1L, "01", "AUTH999", 500L)).thenReturn(procesada);

        VentaResponse respuesta = ventaService.procesar(request, "cliente@correo.com");

        assertEquals(EstadoTransaccion.PROCESADA, respuesta.getEstado());
        assertEquals("AUTH999", respuesta.getNumAutorizacion());
        verify(bloqueoService).registrarExito(10);
        verify(registro).reservar(request, "cliente@correo.com");
        verify(gestoPago).enviarVenta(pendiente);
    }

    @Test
    void procesar_codigo2faIncorrecto_rechazaSinReservarNiCobrar() {
        when(usuarioRepository.findByCorreo("cliente@correo.com")).thenReturn(Optional.of(usuario));
        when(totpService.verificarCodigo("JBSWY3DPEHPK3PXP", "123456")).thenReturn(false);
        when(bloqueoService.registrarFallo(10)).thenReturn(new ResultadoFallo(false, 4, 0));

        OperacionNoAutorizadaException ex = assertThrows(OperacionNoAutorizadaException.class,
                () -> ventaService.procesar(request, "cliente@correo.com"));

        assertTrue(ex.getMessage().contains("incorrecto"));
        assertTrue(ex.getMessage().contains("4"));
        verifyNoInteractions(registro, gestoPago);
    }

    @Test
    void procesar_codigo2faIncorrectoYBloqueaCuenta_lanzaCuentaBloqueada() {
        when(usuarioRepository.findByCorreo("cliente@correo.com")).thenReturn(Optional.of(usuario));
        when(totpService.verificarCodigo("JBSWY3DPEHPK3PXP", "123456")).thenReturn(false);
        when(bloqueoService.registrarFallo(10)).thenReturn(new ResultadoFallo(true, 0, 15));

        CuentaBloqueadaException ex = assertThrows(CuentaBloqueadaException.class,
                () -> ventaService.procesar(request, "cliente@correo.com"));

        assertEquals(15L, ex.getMinutosRestantes());
        verifyNoInteractions(registro, gestoPago);
    }

    private Transaccion crearTransaccion(EstadoTransaccion estado) {
        Transaccion t = new Transaccion();
        t.setId(1L);
        t.setClaveIdempotencia("clave-idempotencia-1");
        t.setIdServicio(79);
        t.setIdProducto(100);
        t.setMonto(new BigDecimal("100.00"));
        t.setEstado(estado);
        t.setFechaCreacion(LocalDateTime.now());
        return t;
    }
}
