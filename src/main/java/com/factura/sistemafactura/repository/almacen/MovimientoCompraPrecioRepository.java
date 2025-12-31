package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.MovimientoCompraPrecio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimientoCompraPrecioRepository extends JpaRepository<MovimientoCompraPrecio, Long> {

        @EntityGraph(attributePaths = { "proveedor" })
        @Query("SELECT mcp FROM MovimientoCompraPrecio mcp WHERE mcp.id IN (" +
                        "SELECT MAX(mcp2.id) FROM MovimientoCompraPrecio mcp2 " +
                        "WHERE mcp2.producto.id IN :productoIds " +
                        "AND (:proveedorId IS NULL OR mcp2.proveedor.id = :proveedorId) " +
                        "AND (:desde IS NULL OR mcp2.fecha >= :desde) " +
                        "AND (:hasta IS NULL OR mcp2.fecha <= :hasta) " +
                        "GROUP BY mcp2.producto.id)")
        List<MovimientoCompraPrecio> findUltimosPorProducto(
                        @Param("productoIds") List<Long> productoIds,
                        @Param("proveedorId") Long proveedorId,
                        @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta);

        @EntityGraph(attributePaths = { "proveedor", "registradoPor", "movimientoStock" })
        Page<MovimientoCompraPrecio> findByProductoIdOrderByFechaDescIdDesc(Long productoId, Pageable pageable);

        @Query(value = """
                        SELECT
                            ms.operacion_compra_id AS operacionCompraId,
                            oc.origen AS origen,
                            MAX(mcp.fecha) AS fecha,
                            mcp.proveedor_id AS proveedorId,
                            prov.nombre AS proveedorNombre,
                            mcp.precio AS precio,
                            mcp.registrado_por AS registradoPorId,
                            COALESCE(NULLIF(u.persona, ''), u.usuario) AS registradoPorNombre,
                            mcp.observacion AS observacion,
                            GROUP_CONCAT(DISTINCT ms.id ORDER BY ms.id SEPARATOR ',') AS movimientoIds,
                            GROUP_CONCAT(DISTINCT a.descripcion ORDER BY a.descripcion SEPARATOR ', ') AS almacenes,
                            SUM(ms.cantidad) AS cantidadTotal
                        FROM movimiento_compra_precio mcp
                        JOIN movimiento_stock ms ON ms.id = mcp.movimiento_stock_id
                        LEFT JOIN operacion_compra oc ON oc.id = ms.operacion_compra_id
                        JOIN almacen a ON a.id = ms.almacen_id
                        LEFT JOIN proveedor prov ON prov.id = mcp.proveedor_id
                        LEFT JOIN usuarios u ON u.id = mcp.registrado_por
                        WHERE mcp.producto_id = :productoId
                            AND (:proveedorId IS NULL OR mcp.proveedor_id = :proveedorId)
                            AND (:desde IS NULL OR mcp.fecha >= :desde)
                            AND (:hasta IS NULL OR mcp.fecha <= :hasta)
                            AND (:origen IS NULL OR oc.origen = :origen)
                        GROUP BY ms.operacion_compra_id, oc.origen, mcp.producto_id, mcp.proveedor_id, mcp.precio,
                            mcp.registrado_por, mcp.observacion, mcp.fecha
                        ORDER BY MAX(mcp.fecha) DESC, MAX(mcp.id) DESC
                        LIMIT :limit OFFSET :offset
                        """, nativeQuery = true)
        List<ProductoCompraHistorialAgrupadoProjection> fetchHistorialAgrupado(
                        @Param("productoId") Long productoId,
                        @Param("proveedorId") Long proveedorId,
                        @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta,
                        @Param("origen") String origen,
                        @Param("limit") int limit,
                        @Param("offset") int offset);

        @Query(value = "SELECT COUNT(*) FROM (" +
                        "SELECT 1 " +
                        "FROM movimiento_compra_precio mcp " +
                        "JOIN movimiento_stock ms ON ms.id = mcp.movimiento_stock_id " +
                        "LEFT JOIN operacion_compra oc ON oc.id = ms.operacion_compra_id " +
                        "WHERE mcp.producto_id = :productoId " +
                        "AND (:proveedorId IS NULL OR mcp.proveedor_id = :proveedorId) " +
                        "AND (:desde IS NULL OR mcp.fecha >= :desde) " +
                        "AND (:hasta IS NULL OR mcp.fecha <= :hasta) " +
                        "AND (:origen IS NULL OR oc.origen = :origen) " +
                        "GROUP BY ms.operacion_compra_id, oc.origen, mcp.producto_id, mcp.proveedor_id, mcp.precio, " +
                        "mcp.registrado_por, mcp.observacion, mcp.fecha" +
                        ") resumen", nativeQuery = true)
        long countHistorialAgrupado(
                        @Param("productoId") Long productoId,
                        @Param("proveedorId") Long proveedorId,
                        @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta,
                        @Param("origen") String origen);

        interface ProductoCompraHistorialAgrupadoProjection {
                Long getOperacionCompraId();

                String getOrigen();

                LocalDateTime getFecha();

                Long getProveedorId();

                String getProveedorNombre();

                java.math.BigDecimal getPrecio();

                Long getRegistradoPorId();

                String getRegistradoPorNombre();

                String getObservacion();

                String getMovimientoIds();

                String getAlmacenes();

                Long getCantidadTotal();
        }
}
