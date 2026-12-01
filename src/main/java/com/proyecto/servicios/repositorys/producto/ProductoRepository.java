package com.proyecto.servicios.repositorys.producto;

import com.proyecto.servicios.entity.producto.ProductoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<ProductoEntity, Integer> {

    Optional<ProductoEntity> findByIdServicioAndIdProducto(Integer idServicio, Integer idProducto);

    @Query("""
            select p from ProductoEntity p
            where (:categoria = 0 or p.idCatTipoServicio = :categoria)
              and (lower(p.servicio) like :texto or lower(p.producto) like :texto)
            """)
    Page<ProductoEntity> buscarCatalogo(@Param("categoria") int categoria,
                                        @Param("texto") String texto,
                                        Pageable pageable);

    @Query("select distinct p.idCatTipoServicio from ProductoEntity p where p.idCatTipoServicio is not null order by p.idCatTipoServicio")
    List<Integer> listarCategorias();
}