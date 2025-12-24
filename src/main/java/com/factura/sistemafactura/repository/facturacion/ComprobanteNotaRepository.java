package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteNota;
import com.factura.sistemafactura.entity.enums.TipoComprobanteNota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComprobanteNotaRepository extends JpaRepository<ComprobanteNota, Long> {

    List<ComprobanteNota> findByTipoOrderByFechaEmisionDesc(TipoComprobanteNota tipo);

    @Query("select max(c.correlativo) from ComprobanteNota c where c.tipo = :tipo and c.serie = :serie and c.correlativo is not null")
    Integer findMaxCorrelativo(@Param("tipo") TipoComprobanteNota tipo, @Param("serie") String serie);
}
