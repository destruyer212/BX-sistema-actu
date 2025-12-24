package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long> {
    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    List<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "usuario", "notaPedido", "funcionario"})
    Page<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Pageable pageable);

    boolean existsByNotaPedidoId(Long notaPedidoId);
    Optional<ComprobanteVenta> findFirstByNotaPedidoId(Long notaPedidoId);
    boolean existsByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    Optional<ComprobanteVenta> findFirstByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    boolean existsByNotaPedidoIdAndEstadoIn(Long notaPedidoId, List<EstadoComprobanteVenta> estados);
    List<ComprobanteVenta> findByNotaPedidoId(Long notaPedidoId);
    List<ComprobanteVenta> findByNotaPedidoIdIn(List<Long> notaPedidoIds);
    List<ComprobanteVenta> findByEstadoOrderByFechaEmisionDescIdDesc(EstadoComprobanteVenta estado);
}
