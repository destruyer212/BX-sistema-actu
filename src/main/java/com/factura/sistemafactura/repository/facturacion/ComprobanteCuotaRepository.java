package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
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

    List<ComprobanteCuota> findByComprobanteClienteIdAndComprobanteFuncionarioIdAndComprobanteFormaPago(Long clienteId,
                                                                                                         Long funcionarioId,
                                                                                                         FormaPagoComprobante formaPago);

    @Query("select cc from ComprobanteCuota cc join cc.comprobante cv "
            + "where cv.formaPago = :formaPago and cc.monto > cc.montoPagado and cc.estado <> :estadoAnulada")
    List<ComprobanteCuota> findConSaldoByFormaPago(@Param("formaPago") FormaPagoComprobante formaPago,
                                                   @Param("estadoAnulada") EstadoComprobanteCuota estadoAnulada);

    @Query("select cc from ComprobanteCuota cc join cc.comprobante cv "
            + "where cv.formaPago = :formaPago "
            + "and cv.funcionario.id = :funcionarioId "
            + "and cc.monto > cc.montoPagado "
            + "and cc.estado <> :estadoAnulada")
    List<ComprobanteCuota> findConSaldoByFormaPagoAndFuncionario(@Param("formaPago") FormaPagoComprobante formaPago,
                                                                 @Param("estadoAnulada") EstadoComprobanteCuota estadoAnulada,
                                                                 @Param("funcionarioId") Long funcionarioId);

    @Query("select count(cc) from ComprobanteCuota cc "
            + "where cc.comprobante.id = :comprobanteId "
            + "and cc.fechaVencimiento < :fecha "
            + "and cc.estado in :estados "
            + "and (cc.monto - cc.montoPagado) > 0")
    long countVencidasConSaldo(@Param("comprobanteId") Long comprobanteId,
                               @Param("fecha") LocalDate fecha,
                               @Param("estados") List<EstadoComprobanteCuota> estados);

    @Query("select coalesce(sum(cc.monto - cc.montoPagado), 0) from ComprobanteCuota cc "
            + "where cc.comprobante.id = :comprobanteId "
            + "and cc.fechaVencimiento < :fecha "
            + "and cc.estado in :estados "
            + "and (cc.monto - cc.montoPagado) > 0")
    BigDecimal sumSaldoVencido(@Param("comprobanteId") Long comprobanteId,
                               @Param("fecha") LocalDate fecha,
                               @Param("estados") List<EstadoComprobanteCuota> estados);

    @Query("select count(cc) from ComprobanteCuota cc "
            + "where cc.codigoPagoBanco is null or trim(cc.codigoPagoBanco) = ''")
    long countSinCodigoPagoBanco();

    @Query("select count(cc) from ComprobanteCuota cc "
            + "where cc.codigoPagoBanco is not null and trim(cc.codigoPagoBanco) <> '' "
            + "and cc.codigoPagoBancoFuente is null")
    long countConCodigoPagoBancoSinFuente();
}
