package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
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
import javax.persistence.LockModeType;
import org.springframework.data.jpa.domain.Specification;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long>,
        JpaSpecificationExecutor<ComprobanteVenta> {
    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Sort sort);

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
}
