package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaPedidoRepository extends JpaRepository<NotaPedido, Long> {
    @Override
    @EntityGraph(attributePaths = {"cliente", "vendedor"})
    List<NotaPedido> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"cliente", "vendedor"})
    Page<NotaPedido> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "detalles", "detalles.producto"})
    Optional<NotaPedido> findWithDetallesById(Long id);
}
