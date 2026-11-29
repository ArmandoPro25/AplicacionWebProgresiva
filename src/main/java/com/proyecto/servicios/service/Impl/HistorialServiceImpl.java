package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.transaccion.EstadoTransaccion;
import com.proyecto.servicios.entity.transaccion.Transaccion;
import com.proyecto.servicios.entity.usuario.Usuario;
import com.proyecto.servicios.exception.TransaccionNoEncontradaException;
import com.proyecto.servicios.exception.UsuarioNoEncontradoException;
import com.proyecto.servicios.model.onboarding.CompraResponse;
import com.proyecto.servicios.model.onboarding.HistorialRequest;
import com.proyecto.servicios.model.onboarding.HistorialResponse;
import com.proyecto.servicios.repositorys.transaccion.TransaccionRepository;
import com.proyecto.servicios.repositorys.usuario.UsuarioRepository;
import com.proyecto.servicios.service.HistorialService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistorialServiceImpl implements HistorialService {

    private final TransaccionRepository transaccionRepository;
    private final UsuarioRepository usuarioRepository;

    public HistorialServiceImpl(TransaccionRepository transaccionRepository, UsuarioRepository usuarioRepository) {
        this.transaccionRepository = transaccionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public HistorialResponse consultar(String correoUsuario, HistorialRequest request) {
        Integer clienteId = clienteDe(correoUsuario);
        PageRequest pagina = PageRequest.of(request.getPagina(), request.getTamano(),
                Sort.by(Sort.Direction.DESC, "fechaCreacion"));

        // Solo operaciones confirmadas como exitosas por el proveedor
        Page<Transaccion> resultado = transaccionRepository
                .findByCuenta_Cliente_IdAndEstado(clienteId, EstadoTransaccion.PROCESADA, pagina);

        return new HistorialResponse(
                resultado.getContent().stream().map(this::aResponse).toList(),
                resultado.getNumber(),
                resultado.getSize(),
                resultado.getTotalElements(),
                resultado.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public CompraResponse detalle(String correoUsuario, Long transaccionId) {
        Integer clienteId = clienteDe(correoUsuario);
        Transaccion transaccion = transaccionRepository
                .findByIdAndCuenta_Cliente_IdAndEstado(transaccionId, clienteId, EstadoTransaccion.PROCESADA)
                .orElseThrow(() -> new TransaccionNoEncontradaException("No existe la compra indicada"));
        return aResponse(transaccion);
    }

    private Integer clienteDe(String correoUsuario) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
        return usuario.getCliente().getId();
    }

    private CompraResponse aResponse(Transaccion t) {
        return new CompraResponse(
                t.getId(),
                t.getFechaCreacion(),
                t.getCuenta().getNumeroCuenta(),
                t.getIdServicio(),
                t.getIdProducto(),
                t.getServicioNombre(),
                t.getProductoNombre(),
                t.getTelefono(),
                t.getReferencia(),
                t.getMonto(),
                t.getNumAutorizacion(),
                t.getIdTxProveedor());
    }
}