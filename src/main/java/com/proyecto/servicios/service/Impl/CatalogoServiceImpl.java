package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.producto.ProductoEntity;
import com.proyecto.servicios.model.catalogo.CatalogoRequest;
import com.proyecto.servicios.model.catalogo.CatalogoResponse;
import com.proyecto.servicios.model.catalogo.CategoriaResponse;
import com.proyecto.servicios.model.catalogo.ProductoCatalogoResponse;
import com.proyecto.servicios.repositorys.producto.ProductoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.proyecto.servicios.service.CatalogoService;

import java.util.List;
import java.util.Locale;

@Service
public class CatalogoServiceImpl implements CatalogoService {

    private final ProductoRepository productoRepository;

    // Debe coincidir con TIPOS_CANJEABLES de TransaccionRegistroServiceImpl
    private static final java.util.Set<Integer> CATEGORIAS_NO_SOPORTADAS = java.util.Set.of(10, 11);

    public CatalogoServiceImpl(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional(value = "sfTransactionManager", readOnly = true)
    public CatalogoResponse consultar(CatalogoRequest request) {
        String texto = request.getBusqueda() == null || request.getBusqueda().isBlank()
                ? "%"
                : "%" + request.getBusqueda().trim().toLowerCase(Locale.ROOT) + "%";
        int categoria = request.getIdCategoria() == null ? 0 : request.getIdCategoria();

        PageRequest pagina = PageRequest.of(request.getPagina(), request.getTamano(),
                Sort.by("servicio").ascending().and(Sort.by("producto").ascending()));

        Page<ProductoEntity> resultado = productoRepository.buscarCatalogo(categoria, texto, pagina);

        List<ProductoCatalogoResponse> productos = resultado.getContent().stream()
                .map(this::aRespuesta)
                .toList();

        return new CatalogoResponse(productos, resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    @Transactional(value = "sfTransactionManager", readOnly = true)
    public List<CategoriaResponse> categorias() {
        return productoRepository.listarCategorias().stream()
                .map(id -> new CategoriaResponse(id, nombreCategoria(id)))
                .toList();
    }

    private ProductoCatalogoResponse aRespuesta(ProductoEntity p) {
        Integer tipo = p.getTipoFront();
        boolean disponible = tipo != null && (tipo == 1 || tipo == 2)
            && !CATEGORIAS_NO_SOPORTADAS.contains(p.getIdCatTipoServicio());
        boolean requiereReferencia = tipo != null && tipo == 2;
        return new ProductoCatalogoResponse(
                p.getId(), p.getIdServicio(), p.getIdProducto(),
                p.getServicio(), p.getProducto(), p.getLegend(),
                p.getPrecio(), p.getIdCatTipoServicio(), nombreCategoria(p.getIdCatTipoServicio()),
                tipo, requiereReferencia, disponible);
    }

    private String nombreCategoria(Integer id) {
        return id == null ? "Sin categoría" : "Categoría " + id;
    }
}