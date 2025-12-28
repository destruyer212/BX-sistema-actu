package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface NotaDebitoRepository extends JpaRepository<NotaDebito, Long>, JpaSpecificationExecutor<NotaDebito> {
    @EntityGraph(attributePaths = {"comprobanteVenta"})
    Page<NotaDebito> findAll(Specification<NotaDebito> spec, Pageable pageable);
}
