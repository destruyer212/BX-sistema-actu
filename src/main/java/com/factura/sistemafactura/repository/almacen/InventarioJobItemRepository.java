package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.InventarioJobItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InventarioJobItemRepository extends JpaRepository<InventarioJobItem, Long> {
    List<InventarioJobItem> findByJobIdOrderByIdAsc(Long jobId);

    @Query("SELECT i FROM InventarioJobItem i WHERE i.job.id = :jobId AND i.estado = :estado")
    List<InventarioJobItem> findByJobIdAndEstado(@Param("jobId") Long jobId, @Param("estado") String estado);
}
