package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

public interface NotaCreditoRepository extends JpaRepository<NotaCredito, Long>, JpaSpecificationExecutor<NotaCredito> {
    @EntityGraph(attributePaths = {"comprobanteVenta"})
    Page<NotaCredito> findAll(Specification<NotaCredito> spec, Pageable pageable);

    Optional<NotaCredito> findFirstByComprobanteVentaId(Long comprobanteVentaId);
    List<NotaCredito> findByComprobanteVentaId(Long comprobanteVentaId);
    List<NotaCredito> findByComprobanteVentaIdAndMotivoCodigo(Long comprobanteVentaId, String motivoCodigo);
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoIn(Long comprobanteVentaId, String motivoCodigo,
            List<EstadoComprobanteNota> estados);
    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and n.motivoCodigo = :motivoCodigo "
            + "and n.estado = :estado "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("motivoCodigo") String motivoCodigo,
            @Param("estado") EstadoComprobanteNota estado,
            @Param("excludeId") Long excludeId);

    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and n.motivoCodigo = :motivoCodigo "
            + "and n.estado in :estados "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("motivoCodigo") String motivoCodigo,
            @Param("estados") List<EstadoComprobanteNota> estados,
            @Param("excludeId") Long excludeId);

    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and n.estado in :estados "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndEstadoInExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("estados") List<EstadoComprobanteNota> estados,
            @Param("excludeId") Long excludeId);
}
