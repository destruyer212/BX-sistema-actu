package com.factura.sistemafactura.repository.guias;

import com.factura.sistemafactura.entity.guias.GuiaRemision;
import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface GuiaRemisionRepository extends JpaRepository<GuiaRemision, Long>, JpaSpecificationExecutor<GuiaRemision> {

    List<GuiaRemision> findByEstado(GuiaRemisionEstado estado, Sort sort);

    boolean existsByOrigenTipoAndOrigenId(GuiaRemisionOrigenTipo origenTipo, Long origenId);

    @EntityGraph(attributePaths = {"cliente", "detalles", "detalles.producto"})
    Optional<GuiaRemision> findWithDetallesById(Long id);
}
