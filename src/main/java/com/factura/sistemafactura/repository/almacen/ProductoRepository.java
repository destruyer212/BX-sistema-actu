package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {
    Optional<Producto> findByCodigoInventarioIgnoreCase(String codigoInventario);
    Optional<Producto> findByNombreIgnoreCase(String nombre);

    @Query("select p.codigoInventario from Producto p where p.codigoInventario in :codigos")
    List<String> findCodigosInventarioExistentes(@Param("codigos") Collection<String> codigos);

    @Query(value = "select p from Producto p " +
            "left join StockAlmacen sa on sa.producto = p and sa.almacen.id in :almacenIds " +
            "where (:query is null or :query = '' " +
            "or lower(p.nombre) like lower(concat('%', :query, '%')) " +
            "or lower(p.codigoInventario) like lower(concat('%', :query, '%'))) " +
            "and (:categoriaId is null or p.categoria.id = :categoriaId) " +
            "group by p " +
            "order by case when coalesce(sum(sa.stock), 0) > 0 then 0 else 1 end, " +
            "p.nombre asc, p.id asc",
            countQuery = "select count(distinct p) from Producto p " +
                    "left join StockAlmacen sa on sa.producto = p and sa.almacen.id in :almacenIds " +
                    "where (:query is null or :query = '' " +
                    "or lower(p.nombre) like lower(concat('%', :query, '%')) " +
                    "or lower(p.codigoInventario) like lower(concat('%', :query, '%'))) " +
                    "and (:categoriaId is null or p.categoria.id = :categoriaId)")
    Page<Producto> findCatalogoPage(@Param("query") String query,
                                    @Param("categoriaId") Long categoriaId,
                                    @Param("almacenIds") List<Long> almacenIds,
                                    Pageable pageable);
}
