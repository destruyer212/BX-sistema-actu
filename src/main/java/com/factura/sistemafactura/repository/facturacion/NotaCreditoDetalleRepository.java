package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotaCreditoDetalleRepository extends JpaRepository<NotaCreditoDetalle, Long> {
    @Query("""
            select d.producto.id as productoId, sum(d.cantidad) as cantidad
            from NotaCreditoDetalle d
            join d.notaCredito n
            where n.comprobanteVenta.id = :comprobanteId
              and n.estado = com.factura.sistemafactura.entity.enums.EstadoComprobanteNota.EMITIDA
              and n.sunatEstado = com.factura.sistemafactura.entity.enums.SunatEstado.ACEPTADA
              and n.motivoCodigo = '07'
              and n.modo = com.factura.sistemafactura.entity.enums.ModoNota.ITEM
              and d.producto is not null
            group by d.producto.id
            """)
    List<DevueltoPorProducto> sumDevueltoAceptadoPorProducto(@Param("comprobanteId") Long comprobanteId);

    interface DevueltoPorProducto {
        Long getProductoId();
        Integer getCantidad();
    }
}
