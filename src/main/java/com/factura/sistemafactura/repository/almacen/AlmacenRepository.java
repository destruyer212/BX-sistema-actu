package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.Almacen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AlmacenRepository extends JpaRepository<Almacen, Long>, JpaSpecificationExecutor<Almacen> {

    @Query("SELECT COALESCE(MAX(a.numero), 0) FROM Almacen a")
    Integer findMaxNumero();

    List<Almacen> findByEstadoIgnoreCase(String estado);
}
