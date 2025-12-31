package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.time.LocalDate;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.domain.Specification;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long>,
        JpaSpecificationExecutor<ComprobanteVenta> {
    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstadoAndTipo(EstadoComprobanteVenta estado, TipoComprobanteVenta tipo, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstadoAndSunatEstado(EstadoComprobanteVenta estado, SunatEstado sunatEstado, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstadoAndTipoAndSunatEstado(EstadoComprobanteVenta estado,
            TipoComprobanteVenta tipo, SunatEstado sunatEstado, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    Page<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstadoIn(List<EstadoComprobanteVenta> estados, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    Page<ComprobanteVenta> findByEstadoIn(List<EstadoComprobanteVenta> estados, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    Page<ComprobanteVenta> findAll(Specification<ComprobanteVenta> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "detalles", "detalles.producto"})
    Optional<ComprobanteVenta> findWithDetallesById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"cliente", "detalles", "detalles.producto"})
    @Query("select c from ComprobanteVenta c where c.id = :id")
    Optional<ComprobanteVenta> findWithDetallesByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ComprobanteVenta c where c.id = :id")
    Optional<ComprobanteVenta> findByIdForUpdate(@Param("id") Long id);

    boolean existsByNotaPedidoId(Long notaPedidoId);
    Optional<ComprobanteVenta> findFirstByNotaPedidoId(Long notaPedidoId);
    boolean existsByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    Optional<ComprobanteVenta> findFirstByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    boolean existsByNotaPedidoIdAndEstadoIn(Long notaPedidoId, List<EstadoComprobanteVenta> estados);
    List<ComprobanteVenta> findByNotaPedidoId(Long notaPedidoId);
    List<ComprobanteVenta> findByNotaPedidoIdIn(List<Long> notaPedidoIds);
    List<ComprobanteVenta> findByEstadoOrderByFechaEmisionDescIdDesc(EstadoComprobanteVenta estado);

    @EntityGraph(attributePaths = {"cliente"})
    List<ComprobanteVenta> findByFormaPagoAndEstadoAndSunatEstado(FormaPagoComprobante formaPago,
                                                                  EstadoComprobanteVenta estado,
                                                                  SunatEstado sunatEstado);

    @EntityGraph(attributePaths = {"cliente"})
    List<ComprobanteVenta> findByClienteIdAndFormaPagoAndEstadoAndSunatEstado(Long clienteId,
                                                                              FormaPagoComprobante formaPago,
                                                                              EstadoComprobanteVenta estado,
                                                                              SunatEstado sunatEstado);

    @EntityGraph(attributePaths = {"cliente"})
    List<ComprobanteVenta> findByFuncionarioIdAndFormaPagoAndEstadoAndSunatEstado(Long funcionarioId,
                                                                                  FormaPagoComprobante formaPago,
                                                                                  EstadoComprobanteVenta estado,
                                                                                  SunatEstado sunatEstado);

    @EntityGraph(attributePaths = {"cliente"})
    List<ComprobanteVenta> findByClienteIdAndFuncionarioIdAndFormaPagoAndEstadoAndSunatEstado(Long clienteId,
                                                                                              Long funcionarioId,
                                                                                              FormaPagoComprobante formaPago,
                                                                                              EstadoComprobanteVenta estado,
                                                                                              SunatEstado sunatEstado);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    @Query("select distinct cv from ComprobanteVenta cv join ComprobanteCuota cc on cc.comprobante = cv "
            + "where cv.tipo = :tipo "
            + "and cv.estado = :estado "
            + "and cv.sunatEstado = :sunatEstado "
            + "and cv.formaPago = :formaPago "
            + "and cc.fechaVencimiento < :fecha "
            + "and cc.estado in :estados "
            + "and (cc.monto - cc.montoPagado) > 0 "
            + "order by cv.fechaEmision desc, cv.id desc")
    List<ComprobanteVenta> findElegiblesNd01(@Param("tipo") TipoComprobanteVenta tipo,
                                             @Param("estado") EstadoComprobanteVenta estado,
                                             @Param("sunatEstado") SunatEstado sunatEstado,
                                             @Param("formaPago") FormaPagoComprobante formaPago,
                                             @Param("fecha") LocalDate fecha,
                                             @Param("estados") List<EstadoComprobanteCuota> estados);
}
