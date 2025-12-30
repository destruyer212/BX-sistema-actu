package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;

public interface NotaPedidoRepository extends JpaRepository<NotaPedido, Long> {
    @Override
    @EntityGraph(attributePaths = {"cliente", "vendedor"})
    List<NotaPedido> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"cliente", "vendedor"})
    Page<NotaPedido> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "vendedor", "detalles", "detalles.producto"})
    Optional<NotaPedido> findWithDetallesById(Long id);

    @EntityGraph(attributePaths = {"cliente", "vendedor"})
    @Query(value = """
            select np from NotaPedido np
            join np.cliente c
            where (:clienteId is null or c.id = :clienteId)
              and (:estadoVacio = true or np.estado in :estados)
              and (:correlativo is null or np.correlativo = :correlativo)
              and (:serie is null or upper(np.serie) = :serie)
              and (:ventaConfirmada is null or np.ventaConfirmada = :ventaConfirmada)
              and (:texto is null
                   or lower(coalesce(c.razonSocial, '')) like :texto
                   or lower(concat(coalesce(c.apellidoPaterno, ''), ' ', coalesce(c.apellidoMaterno, ''), ' ', coalesce(c.nombres, ''))) like :texto)
              and (:fechaInicio is null or np.fechaCreacion >= :fechaInicio)
              and (:fechaFin is null or np.fechaCreacion <= :fechaFin)
            """,
            countQuery = """
            select count(np) from NotaPedido np
            join np.cliente c
            where (:clienteId is null or c.id = :clienteId)
              and (:estadoVacio = true or np.estado in :estados)
              and (:correlativo is null or np.correlativo = :correlativo)
              and (:serie is null or upper(np.serie) = :serie)
              and (:ventaConfirmada is null or np.ventaConfirmada = :ventaConfirmada)
              and (:texto is null
                   or lower(coalesce(c.razonSocial, '')) like :texto
                   or lower(concat(coalesce(c.apellidoPaterno, ''), ' ', coalesce(c.apellidoMaterno, ''), ' ', coalesce(c.nombres, ''))) like :texto)
              and (:fechaInicio is null or np.fechaCreacion >= :fechaInicio)
              and (:fechaFin is null or np.fechaCreacion <= :fechaFin)
            """)
    Page<NotaPedido> buscarListado(@Param("texto") String texto,
                                   @Param("correlativo") Integer correlativo,
                                   @Param("serie") String serie,
                                   @Param("ventaConfirmada") Boolean ventaConfirmada,
                                   @Param("estadoVacio") boolean estadoVacio,
                                   @Param("estados") List<EstadoNotaPedido> estados,
                                   @Param("clienteId") Long clienteId,
                                   @Param("fechaInicio") LocalDateTime fechaInicio,
                                   @Param("fechaFin") LocalDateTime fechaFin,
                                   Pageable pageable);
}
