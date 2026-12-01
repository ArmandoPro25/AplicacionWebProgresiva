package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.UsuarioNoEncontradoException;
import com.proyecto.servicios.model.onboarding.NotificacionRequest;
import com.proyecto.servicios.model.onboarding.NotificacionResponse;
import com.proyecto.servicios.model.onboarding.NotificacionesResponse;
import com.proyecto.servicios.repositorys.transaccion.TransaccionRepository;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.NotificacionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificacionServiceImpl implements NotificacionService {

    private static final List<EstadoTransaccion> EN_PROCESO =
            List.of(EstadoTransaccion.PENDIENTE, EstadoTransaccion.INCIERTA);

    private final TransaccionRepository transaccionRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacionServiceImpl(TransaccionRepository transaccionRepository,
                                   UsuarioRepository usuarioRepository) {
        this.transaccionRepository = transaccionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificacionesResponse consultar(String correoUsuario, NotificacionRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
        Integer clienteId = usuario.getCliente().getId();

        PageRequest pagina = PageRequest.of(request.getPagina(), request.getTamano(),
                Sort.by(Sort.Direction.DESC, "fechaActualizacion"));
        Page<Transaccion> resultado = transaccionRepository.findByCuenta_Cliente_Id(clienteId, pagina);
        long pendientes = transaccionRepository.countByCuenta_Cliente_IdAndEstadoIn(clienteId, EN_PROCESO);

        return new NotificacionesResponse(
                resultado.getContent().stream().map(this::aResponse).toList(),
                pendientes,
                resultado.getNumber(),
                resultado.getSize(),
                resultado.getTotalElements(),
                resultado.getTotalPages());
    }

    private NotificacionResponse aResponse(Transaccion t) {
        String tipo;
        String titulo;
        String mensaje;

        switch (t.getEstado()) {
            case PROCESADA -> {
                tipo = "EXITOSA";
                titulo = "Compra confirmada";
                mensaje = "El proveedor confirmó tu compra.";
            }
            case FALLIDA -> {
                tipo = "RECHAZADA";
                titulo = "Pago no realizado";
                mensaje = "El pago no se pudo realizar. El dinero fue devuelto a tu cuenta.";
            }
            default -> {
                tipo = "PENDIENTE";
                titulo = "Compra en proceso";
                mensaje = "Tu compra está pendiente de confirmación. Te avisaremos cuando el proveedor responda; "
                        + "si no se aplica, tu dinero se devuelve automáticamente.";
            }
        }

        return new NotificacionResponse(
                t.getId(), tipo, titulo, mensaje,
                t.getServicioNombre(), t.getProductoNombre(),
                t.getMonto(), t.getFechaActualizacion());
    }
}