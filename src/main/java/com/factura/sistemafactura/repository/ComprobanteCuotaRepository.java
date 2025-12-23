package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobanteCuota;
import com.factura.sistemafactura.entity.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComprobanteCuotaRepository extends JpaRepository<ComprobanteCuota, Long> {

    long countByComprobanteId(Long comprobanteId);

    boolean existsByComprobanteId(Long comprobanteId);

    List<ComprobanteCuota> findByComprobanteIdOrderByNroCuotaAsc(Long comprobanteId);

    List<ComprobanteCuota> findByComprobanteClienteIdAndComprobanteFormaPago(Long clienteId,
                                                                              FormaPagoComprobante formaPago);

    @Query("select cc from ComprobanteCuota cc join cc.comprobante cv "
            + "where cv.formaPago = :formaPago and cc.monto > cc.montoPagado and cc.estado <> :estadoAnulada")
    List<ComprobanteCuota> findConSaldoByFormaPago(@Param("formaPago") FormaPagoComprobante formaPago,
                                                   @Param("estadoAnulada") EstadoComprobanteCuota estadoAnulada);
}
