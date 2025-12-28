package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.SunatEstado;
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
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndSunatEstadoIn(Long comprobanteVentaId, String motivoCodigo,
            List<SunatEstado> estados);
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(Long comprobanteVentaId, String motivoCodigo,
            EstadoComprobanteNota estado, SunatEstado sunatEstado);
    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and n.motivoCodigo = :motivoCodigo "
            + "and (n.estado in :estados or n.sunatEstado in :sunatEstados) "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("motivoCodigo") String motivoCodigo,
            @Param("estados") List<EstadoComprobanteNota> estados,
            @Param("sunatEstados") List<SunatEstado> sunatEstados,
            @Param("excludeId") Long excludeId);
    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and (n.estado in :estados or n.sunatEstado in :sunatEstados) "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndEstadoInOrSunatEstadoInExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("estados") List<EstadoComprobanteNota> estados,
            @Param("sunatEstados") List<SunatEstado> sunatEstados,
            @Param("excludeId") Long excludeId);
    @Query("select (count(n) > 0) from NotaCredito n "
            + "where n.comprobanteVenta.id = :comprobanteId "
            + "and n.motivoCodigo = :motivoCodigo "
            + "and n.estado = :estado and n.sunatEstado = :sunatEstado "
            + "and (:excludeId is null or n.id <> :excludeId)")
    boolean existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
            @Param("comprobanteId") Long comprobanteId,
            @Param("motivoCodigo") String motivoCodigo,
            @Param("estado") EstadoComprobanteNota estado,
            @Param("sunatEstado") SunatEstado sunatEstado,
            @Param("excludeId") Long excludeId);
}
