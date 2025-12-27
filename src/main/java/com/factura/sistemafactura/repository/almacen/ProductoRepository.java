package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {
    Optional<Producto> findByCodigoInventarioIgnoreCase(String codigoInventario);
    Optional<Producto> findByNombreIgnoreCase(String nombre);

    @Query("select p.codigoInventario from Producto p where p.codigoInventario in :codigos")
    List<String> findCodigosInventarioExistentes(@Param("codigos") Collection<String> codigos);
}
