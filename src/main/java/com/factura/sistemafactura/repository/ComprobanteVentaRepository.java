package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long> {
    List<ComprobanteVenta> findByEstado(EstadoComprobanteVenta estado, Sort sort);

    boolean existsByNotaPedidoId(Long notaPedidoId);
    Optional<ComprobanteVenta> findFirstByNotaPedidoId(Long notaPedidoId);
    boolean existsByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    Optional<ComprobanteVenta> findFirstByNotaPedidoIdAndEstado(Long notaPedidoId, EstadoComprobanteVenta estado);
    boolean existsByNotaPedidoIdAndEstadoIn(Long notaPedidoId, List<EstadoComprobanteVenta> estados);
    List<ComprobanteVenta> findByNotaPedidoId(Long notaPedidoId);
    List<ComprobanteVenta> findByEstadoOrderByFechaEmisionDescIdDesc(EstadoComprobanteVenta estado);
}
