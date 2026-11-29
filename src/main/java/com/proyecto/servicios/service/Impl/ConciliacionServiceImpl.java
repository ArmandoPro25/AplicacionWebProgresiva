package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.repositorys.transaccion.TransaccionRepository;
import com.proyecto.servicios.service.ConciliacionService;
import com.proyecto.servicios.service.GestoPagoVentaService;
import com.proyecto.servicios.service.GestoPagoVentaService.ResultadoConfirmacion;
import com.proyecto.servicios.service.TransaccionRegistroService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class ConciliacionServiceImpl implements ConciliacionService {

    // Vigencia de confirmTx según el proveedor
    private static final Duration VIGENCIA_CONFIRMACION = Duration.ofHours(24);

    private final TransaccionRepository transaccionRepository;
    private final TransaccionRegistroService registro;
    private final GestoPagoVentaService gestoPago;

    @Value("${ventas.conciliacion.espera-minima-segundos:90}")
    private long esperaMinimaSegundos;

    public ConciliacionServiceImpl(TransaccionRepository transaccionRepository,
                                   TransaccionRegistroService registro,
                                   GestoPagoVentaService gestoPago) {
        this.transaccionRepository = transaccionRepository;
        this.registro = registro;
        this.gestoPago = gestoPago;
    }

    @Override
    @Scheduled(fixedDelayString = "${ventas.conciliacion.intervalo-ms:120000}", initialDelay = 60000)
    public void conciliarPendientes() {
        LocalDateTime ahora = LocalDateTime.now();
        List<Transaccion> pendientes = transaccionRepository.findByEstadoInAndFechaEnvioBetween(
                List.of(EstadoTransaccion.PENDIENTE, EstadoTransaccion.INCIERTA),
                ahora.minus(VIGENCIA_CONFIRMACION),
                ahora.minusSeconds(esperaMinimaSegundos));

        if (pendientes.isEmpty()) {
            return;
        }
        log.info("Conciliando {} transacción(es) pendiente(s)", pendientes.size());
        for (Transaccion transaccion : pendientes) {
            try {
                conciliar(transaccion);
            } catch (Exception e) {
                log.error("Error al conciliar (transaccionId={}, tipo={})",
                        transaccion.getId(), e.getClass().getSimpleName());
            }
        }
    }

    private void conciliar(Transaccion t) {
        ResultadoConfirmacion confirmacion = gestoPago.confirmarVenta(t);
        switch (confirmacion.resultado()) {
            case APLICADA -> registro.marcarProcesada(
                    t.getId(), confirmacion.codigo(), confirmacion.numAutorizacion(), confirmacion.idTx());
            case NO_APLICADA -> registro.marcarFallidaYReembolsar(t.getId(), confirmacion.codigo());
            case SIN_RESPUESTA -> registro.registrarIntentoConciliacion(t.getId());
        }
    }
}