package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.cuenta.Cuenta;
import com.proyecto.servicios.entity.producto.ProductoEntity;
import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.CuentaInactivaException;
import com.proyecto.servicios.exception.CuentaNoEncontradaException;
import com.proyecto.servicios.exception.OperacionInvalidaException;
import com.proyecto.servicios.exception.OperacionNoAutorizadaException;
import com.proyecto.servicios.exception.SaldoInsuficienteException;
import com.proyecto.servicios.exception.UsuarioInactivoException;
import com.proyecto.servicios.model.onboarding.VentaRequest;
import com.proyecto.servicios.repositorys.cuenta.CuentaRepository;
import com.proyecto.servicios.repositorys.producto.ProductoRepository;
import com.proyecto.servicios.repositorys.transaccion.TransaccionRepository;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.TransaccionRegistroService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class TransaccionRegistroServiceImpl implements TransaccionRegistroService {

    private static final String ESTATUS_ACTIVA = "ACTIVA";
    private static final Set<Integer> TIPOS_CANJEABLES = Set.of(10, 11);
    private static final String TELEFONO_PAGO_SERVICIOS = "1111111111";
    private static final DateTimeFormatter HORA_LOCAL = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private static final String ALFABETO_UPC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int LONGITUD_UPC = 15; // el proveedor acepta de 3 a 15 caracteres
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final CuentaRepository cuentaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final TransaccionRepository transaccionRepository;

    @Value("${ventas.monto-maximo:10000.00}")
    private BigDecimal montoMaximo;

    public TransaccionRegistroServiceImpl(CuentaRepository cuentaRepository,
                                          UsuarioRepository usuarioRepository,
                                          ProductoRepository productoRepository,
                                          TransaccionRepository transaccionRepository) {
        this.cuentaRepository = cuentaRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.transaccionRepository = transaccionRepository;
    }

    @Override
    @Transactional
    public Reserva reservar(VentaRequest request, String correoUsuario) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new OperacionNoAutorizadaException("Usuario no autorizado para operar"));
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("El usuario se encuentra inactivo");
        }

        // Identidad y propiedad: se validan antes de bloquear nada
        Cuenta referencia = cuentaRepository.findByNumeroCuenta(request.getNumeroCuenta())
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta indicada"));
        if (!referencia.getCliente().getId().equals(usuario.getCliente().getId())) {
            throw new OperacionNoAutorizadaException("No tienes autorización para operar esta cuenta");
        }

        // Bloqueo de la cuenta: desde aquí las solicitudes sobre ella se ejecutan una por una
        Cuenta cuenta = cuentaRepository.findByIdParaActualizar(referencia.getId())
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta indicada"));

        Optional<Transaccion> previa = transaccionRepository
                .findByCuentaIdAndClaveIdempotencia(cuenta.getId(), request.getClaveIdempotencia());
        if (previa.isPresent()) {
            Transaccion existente = previa.get();
            if (!existente.getIdServicio().equals(request.getIdServicio())
                    || !existente.getIdProducto().equals(request.getIdProducto())) {
                throw new OperacionInvalidaException("La clave de idempotencia ya fue usada con una operación distinta");
            }
            return new Reserva(existente, false);
        }

        if (!ESTATUS_ACTIVA.equals(cuenta.getEstatus())) {
            throw new CuentaInactivaException("La cuenta se encuentra inactiva");
        }

        ProductoEntity producto = productoRepository
                .findByIdServicioAndIdProducto(request.getIdServicio(), request.getIdProducto())
                .orElseThrow(() -> new OperacionInvalidaException("El producto no existe en el catálogo"));

        Transaccion transaccion = armarTransaccion(request, producto, cuenta);

        if (cuenta.getSaldo().compareTo(transaccion.getMonto()) < 0) {
            throw new SaldoInsuficienteException("Saldo insuficiente para realizar la operación");
        }
        cuenta.setSaldo(cuenta.getSaldo().subtract(transaccion.getMonto()));
        cuentaRepository.save(cuenta);

        Transaccion guardada = transaccionRepository.save(transaccion);
        log.info("Saldo reservado (transaccionId={}, upc={})", guardada.getId(), guardada.getUpc());
        return new Reserva(guardada, true);
    }

    @Override
    @Transactional
    public Transaccion marcarProcesada(Long transaccionId, String codigo, String numAutorizacion, Long idTxProveedor) {
        Transaccion t = bloquear(transaccionId);
        if (!noEsFinal(t)) {
            return t;
        }
        t.setEstado(EstadoTransaccion.PROCESADA);
        t.setCodigoRespuesta(codigo);
        t.setNumAutorizacion(numAutorizacion);
        t.setIdTxProveedor(idTxProveedor);
        log.info("Transacción procesada (transaccionId={})", t.getId());
        return transaccionRepository.save(t);
    }

    @Override
    @Transactional
    public Transaccion marcarFallidaYReembolsar(Long transaccionId, String codigo) {
        Transaccion t = bloquear(transaccionId);
        if (!noEsFinal(t)) {
            return t; // ya resuelta: no se reembolsa dos veces
        }
        Cuenta cuenta = cuentaRepository.findByIdParaActualizar(t.getCuenta().getId())
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta indicada"));
        cuenta.setSaldo(cuenta.getSaldo().add(t.getMonto()));
        cuentaRepository.save(cuenta);

        t.setEstado(EstadoTransaccion.FALLIDA);
        t.setCodigoRespuesta(codigo);
        log.info("Transacción fallida y saldo reembolsado (transaccionId={})", t.getId());
        return transaccionRepository.save(t);
    }

    @Override
    @Transactional
    public Transaccion marcarIncierta(Long transaccionId, String codigo) {
        Transaccion t = bloquear(transaccionId);
        if (t.getEstado() != EstadoTransaccion.PENDIENTE) {
            return t;
        }
        t.setEstado(EstadoTransaccion.INCIERTA);
        t.setCodigoRespuesta(codigo);
        log.warn("Transacción en estado incierto, pendiente de conciliación (transaccionId={})", t.getId());
        return transaccionRepository.save(t);
    }

        @Override
    @Transactional
    public Transaccion registrarIntentoConciliacion(Long transaccionId) {
        Transaccion t = bloquear(transaccionId);
        if (!noEsFinal(t)) {
            return t;
        }
        t.setEstado(EstadoTransaccion.INCIERTA);
        t.setIntentosConciliacion((short) (t.getIntentosConciliacion() + 1));
        return transaccionRepository.save(t);
    }

    private Transaccion armarTransaccion(VentaRequest request, ProductoEntity producto, Cuenta cuenta) {
        Integer tipoFront = producto.getTipoFront();
        if (tipoFront == null || (tipoFront != 1 && tipoFront != 2)
                || TIPOS_CANJEABLES.contains(producto.getIdCatTipoServicio())) {
            throw new OperacionInvalidaException("El producto no está disponible para esta operación");
        }

        BigDecimal monto;
        String telefono;
        String referencia;

        if (tipoFront == 1) {
            if (request.getTelefono() == null) {
                throw new OperacionInvalidaException("El teléfono es obligatorio para este producto");
            }
            if (request.getReferencia() != null) {
                throw new OperacionInvalidaException("Este producto no admite referencia");
            }
            if (producto.getPrecio() == null || producto.getPrecio() <= 0) {
                throw new OperacionInvalidaException("El producto no tiene un precio válido");
            }
            monto = BigDecimal.valueOf(producto.getPrecio()).setScale(2, RoundingMode.HALF_UP);
            if (request.getMontoPago() != null && request.getMontoPago().compareTo(monto) != 0) {
                throw new OperacionInvalidaException("El monto no corresponde al precio del producto");
            }
            telefono = request.getTelefono();
            referencia = null;
        } else {
            if (request.getReferencia() == null || request.getMontoPago() == null) {
                throw new OperacionInvalidaException("La referencia y el monto son obligatorios para este servicio");
            }
            if (request.getMontoPago().compareTo(montoMaximo) > 0) {
                throw new OperacionInvalidaException("El monto excede el límite permitido por operación");
            }
            monto = request.getMontoPago().setScale(2, RoundingMode.HALF_UP);
            telefono = TELEFONO_PAGO_SERVICIOS;
            referencia = request.getReferencia();
        }

        Transaccion t = new Transaccion();
        t.setCuenta(cuenta);
        t.setClaveIdempotencia(request.getClaveIdempotencia());
        t.setUpc(generarUpc());
        t.setIdServicio(request.getIdServicio());
        t.setIdProducto(request.getIdProducto());
        t.setServicioNombre(producto.getServicio());
        t.setProductoNombre(producto.getProducto());
        t.setTelefono(telefono);
        t.setReferencia(referencia);
        t.setMonto(monto);
        t.setHoraLocal(LocalDateTime.now(ZONA).format(HORA_LOCAL));
        t.setEstado(EstadoTransaccion.PENDIENTE);
        t.setFechaEnvio(LocalDateTime.now());
        return t;
    }

        private String generarUpc() {
        StringBuilder upc = new StringBuilder(LONGITUD_UPC);
        for (int i = 0; i < LONGITUD_UPC; i++) {
            upc.append(ALFABETO_UPC.charAt(ALEATORIO.nextInt(ALFABETO_UPC.length())));
        }
        return upc.toString();
    }

    private Transaccion bloquear(Long id) {
        return transaccionRepository.findByIdParaActualizar(id)
                .orElseThrow(() -> new IllegalStateException("Transacción inexistente: " + id));
    }

    private boolean noEsFinal(Transaccion t) {
        return t.getEstado() == EstadoTransaccion.PENDIENTE || t.getEstado() == EstadoTransaccion.INCIERTA;
    }
}