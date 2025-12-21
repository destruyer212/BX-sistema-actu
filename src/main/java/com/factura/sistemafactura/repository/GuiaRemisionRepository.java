package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.GuiaRemision;
import com.factura.sistemafactura.entity.GuiaRemisionEstado;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuiaRemisionRepository extends JpaRepository<GuiaRemision, Long> {

    List<GuiaRemision> findByEstado(GuiaRemisionEstado estado, Sort sort);

    @EntityGraph(attributePaths = {"cliente", "notaPedido", "comprobanteVenta", "detalles", "detalles.producto"})
    Optional<GuiaRemision> findWithDetallesById(Long id);
}
