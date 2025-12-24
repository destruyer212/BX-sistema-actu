package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.List;

public interface ComprobanteCuotaRepository extends JpaRepository<ComprobanteCuota, Long> {

    long countByComprobanteId(Long comprobanteId);

    boolean existsByComprobanteId(Long comprobanteId);

    List<ComprobanteCuota> findByComprobanteIdOrderByNroCuotaAsc(Long comprobanteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select cc from ComprobanteCuota cc where cc.comprobante.id = :comprobanteId order by cc.nroCuota asc")
    List<ComprobanteCuota> findByComprobanteIdOrderByNroCuotaAscForUpdate(@Param("comprobanteId") Long comprobanteId);

    List<ComprobanteCuota> findByComprobanteClienteIdAndComprobanteFormaPago(Long clienteId,
                                                                              FormaPagoComprobante formaPago);

    @Query("select cc from ComprobanteCuota cc join cc.comprobante cv "
            + "where cv.formaPago = :formaPago and cc.monto > cc.montoPagado and cc.estado <> :estadoAnulada")
    List<ComprobanteCuota> findConSaldoByFormaPago(@Param("formaPago") FormaPagoComprobante formaPago,
                                                   @Param("estadoAnulada") EstadoComprobanteCuota estadoAnulada);
}
