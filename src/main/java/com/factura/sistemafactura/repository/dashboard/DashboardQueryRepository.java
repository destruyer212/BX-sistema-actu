package com.factura.sistemafactura.repository.dashboard;

import com.factura.sistemafactura.dto.dashboard.DashboardTopEntry;
import org.springframework.stereotype.Repository;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DashboardQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public DashboardTotals fetchNotaPedidoTotals(LocalDateTime inicio,
                                                 LocalDateTime fin,
                                                 Long vendedorId,
                                                 Long almacenId,
                                                 boolean soloConfirmadas) {
        StringBuilder sql = new StringBuilder();
        sql.append("select coalesce(sum(np.total), 0) as total, count(np.id) as cantidad ")
                .append("from nota_pedido np where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
        Query query = buildQuery(sql.toString(), params);
        Object[] row = (Object[]) query.getSingleResult();
        BigDecimal total = toBigDecimal(row[0]);
        long cantidad = row[1] != null ? ((Number) row[1]).longValue() : 0L;
        return new DashboardTotals(total, cantidad);
    }

    public DashboardTopEntry fetchTopVendedor(LocalDateTime inicio,
                                              LocalDateTime fin,
                                              Long vendedorId,
                                              Long almacenId,
                                              boolean soloConfirmadas) {
        StringBuilder sql = new StringBuilder();
        sql.append("select concat_ws(' ', f.apellido_paterno, f.apellido_materno, f.nombres) as nombre, ")
                .append("coalesce(sum(np.total), 0) as total ")
                .append("from nota_pedido np ")
                .append("join funcionario f on f.id = np.funcionario_id ")
                .append("where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
        sql.append(" group by f.id, f.apellido_paterno, f.apellido_materno, f.nombres ")
                .append(" order by total desc ");
        Query query = buildQuery(sql.toString(), params);
        query.setMaxResults(1);
        List<Object[]> rows = query.getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object[] row = rows.get(0);
        String nombre = row[0] != null ? row[0].toString() : "";
        BigDecimal total = toBigDecimal(row[1]);
        return new DashboardTopEntry(nombre, total);
    }

    public DashboardTopEntry fetchTopCliente(LocalDateTime inicio,
                                             LocalDateTime fin,
                                             Long vendedorId,
                                             Long almacenId,
                                             boolean soloConfirmadas) {
        StringBuilder sql = new StringBuilder();
        sql.append("select coalesce(nullif(trim(c.razon_social), ''), ")
                .append("concat_ws(' ', c.apellido_paterno, c.apellido_materno, c.nombres)) as nombre, ")
                .append("coalesce(sum(np.total), 0) as total ")
                .append("from nota_pedido np ")
                .append("join cliente c on c.id = np.cliente_id ")
                .append("where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
        sql.append(" group by c.id, c.razon_social, c.apellido_paterno, c.apellido_materno, c.nombres ")
                .append(" order by total desc ");
        Query query = buildQuery(sql.toString(), params);
        query.setMaxResults(1);
        List<Object[]> rows = query.getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object[] row = rows.get(0);
        String nombre = row[0] != null ? row[0].toString() : "";
        BigDecimal total = toBigDecimal(row[1]);
        return new DashboardTopEntry(nombre, total);
    }

    public List<LabelValue> fetchTimeSeries(LocalDateTime inicio,
                                            LocalDateTime fin,
                                            Long vendedorId,
                                            Long almacenId,
                                            boolean soloConfirmadas,
                                            String agrupacion,
                                            String metrica) {
        String labelExpr;
        String groupExpr;
        String orderExpr;
        if ("week".equals(agrupacion)) {
            labelExpr = "concat(year(np.fecha_creacion), '-W', lpad(week(np.fecha_creacion, 1), 2, '0'))";
            groupExpr = "yearweek(np.fecha_creacion, 1)";
            orderExpr = "yearweek(np.fecha_creacion, 1)";
        } else if ("month".equals(agrupacion)) {
            labelExpr = "date_format(np.fecha_creacion, '%Y-%m')";
            groupExpr = "date_format(np.fecha_creacion, '%Y-%m')";
            orderExpr = "date_format(np.fecha_creacion, '%Y-%m')";
        } else {
            labelExpr = "date(np.fecha_creacion)";
            groupExpr = "date(np.fecha_creacion)";
            orderExpr = "date(np.fecha_creacion)";
        }
        String valueExpr = "totalVentas".equals(metrica) ? "coalesce(sum(np.total), 0)" : "count(np.id)";

        StringBuilder sql = new StringBuilder();
        sql.append("select ")
                .append(labelExpr).append(" as label, ")
                .append(valueExpr).append(" as value ")
                .append("from nota_pedido np where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
        sql.append(" group by ").append(groupExpr)
                .append(" order by ").append(orderExpr);
        Query query = buildQuery(sql.toString(), params);
        List<Object[]> rows = query.getResultList();
        return mapLabelValues(rows);
    }

    public List<LabelValue> fetchRanking(LocalDateTime inicio,
                                         LocalDateTime fin,
                                         Long vendedorId,
                                         Long almacenId,
                                         boolean soloConfirmadas,
                                         String dimension,
                                         String metrica,
                                         int top) {
        StringBuilder sql = new StringBuilder();
        Map<String, Object> params = new HashMap<>();

        if ("productos".equals(dimension)) {
            boolean useAlmacen = almacenId != null;
            String valueExpr;
            if ("cantidad".equals(metrica)) {
                valueExpr = useAlmacen ? "coalesce(sum(nr.cantidad), 0)" : "coalesce(sum(nd.cantidad), 0)";
            } else {
                valueExpr = useAlmacen
                        ? "coalesce(sum(nd.total * (nr.cantidad / nd.cantidad)), 0)"
                        : "coalesce(sum(nd.total), 0)";
            }

            sql.append("select p.nombre as label, ")
                    .append(valueExpr).append(" as value ")
                    .append("from nota_pedido_detalle nd ")
                    .append("join nota_pedido np on np.id = nd.nota_pedido_id ")
                    .append("join producto p on p.id = nd.producto_id ");
            if (useAlmacen) {
                sql.append("join nota_pedido_retiro nr on nr.nota_pedido_detalle_id = nd.id ");
            }
            sql.append("where 1=1 ");
            appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
            if (useAlmacen) {
                sql.append(" and nr.almacen_id = :almacenId ");
                params.put("almacenId", almacenId);
            }
            sql.append(" group by p.id, p.nombre ")
                    .append(" order by value desc ");
        } else if ("clientes".equals(dimension)) {
            String valueExpr = "cantidad".equals(metrica) ? "count(np.id)" : "coalesce(sum(np.total), 0)";
            sql.append("select coalesce(nullif(trim(c.razon_social), ''), ")
                    .append("concat_ws(' ', c.apellido_paterno, c.apellido_materno, c.nombres)) as label, ")
                    .append(valueExpr).append(" as value ")
                    .append("from nota_pedido np ")
                    .append("join cliente c on c.id = np.cliente_id ")
                    .append("where 1=1 ");
            appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
            sql.append(" group by c.id, c.razon_social, c.apellido_paterno, c.apellido_materno, c.nombres ")
                    .append(" order by value desc ");
        } else {
            String valueExpr = "cantidad".equals(metrica) ? "count(np.id)" : "coalesce(sum(np.total), 0)";
            sql.append("select concat_ws(' ', f.apellido_paterno, f.apellido_materno, f.nombres) as label, ")
                    .append(valueExpr).append(" as value ")
                    .append("from nota_pedido np ")
                    .append("join funcionario f on f.id = np.funcionario_id ")
                    .append("where 1=1 ");
            appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, soloConfirmadas);
            sql.append(" group by f.id, f.apellido_paterno, f.apellido_materno, f.nombres ")
                    .append(" order by value desc ");
        }

        Query query = buildQuery(sql.toString(), params);
        query.setMaxResults(top);
        List<Object[]> rows = query.getResultList();
        return mapLabelValues(rows);
    }

    public List<LabelValue> fetchNotaEstadoDistribution(LocalDateTime inicio,
                                                        LocalDateTime fin,
                                                        Long vendedorId,
                                                        Long almacenId) {
        StringBuilder sql = new StringBuilder();
        sql.append("select np.estado as label, count(np.id) as value ")
                .append("from nota_pedido np where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(sql, params, "np", inicio, fin, vendedorId, almacenId, false);
        sql.append(" group by np.estado order by value desc ");
        Query query = buildQuery(sql.toString(), params);
        List<Object[]> rows = query.getResultList();
        return mapLabelValues(rows);
    }

    public PendienteFacturadaCounts fetchNotasPendientesFacturadas(LocalDateTime inicio,
                                                                   LocalDateTime fin,
                                                                   Long vendedorId,
                                                                   Long almacenId) {
        StringBuilder totalSql = new StringBuilder();
        totalSql.append("select count(np.id) from nota_pedido np where 1=1 ");
        Map<String, Object> params = new HashMap<>();
        appendNotaPedidoFilters(totalSql, params, "np", inicio, fin, vendedorId, almacenId, true);
        Query totalQuery = buildQuery(totalSql.toString(), params);
        long total = totalQuery.getSingleResult() != null ? ((Number) totalQuery.getSingleResult()).longValue() : 0L;

        StringBuilder factSql = new StringBuilder();
        factSql.append("select count(distinct np.id) ")
                .append("from nota_pedido np ")
                .append("join comprobante_venta cv on cv.nota_pedido_id = np.id ")
                .append("where 1=1 ");
        Map<String, Object> factParams = new HashMap<>();
        appendNotaPedidoFilters(factSql, factParams, "np", inicio, fin, vendedorId, almacenId, true);
        Query factQuery = buildQuery(factSql.toString(), factParams);
        long facturadas = factQuery.getSingleResult() != null ? ((Number) factQuery.getSingleResult()).longValue() : 0L;
        long pendientes = Math.max(total - facturadas, 0L);
        return new PendienteFacturadaCounts(pendientes, facturadas);
    }

    public List<LabelValue> fetchComprobanteDistribution(LocalDateTime inicio,
                                                         LocalDateTime fin,
                                                         Long vendedorId,
                                                         Long almacenId,
                                                         String tipo) {
        String groupColumn;
        if ("tipo_pago".equals(tipo)) {
            groupColumn = "cv.tipo_pago";
        } else {
            groupColumn = "cv.forma_pago";
        }
        StringBuilder sql = new StringBuilder();
        sql.append("select ").append(groupColumn).append(" as label, count(cv.id) as value ")
                .append("from comprobante_venta cv where cv.estado = 'EMITIDA' ");
        Map<String, Object> params = new HashMap<>();
        if (inicio != null) {
            sql.append(" and coalesce(cv.fecha_emision_real, cv.fecha_emision) >= :fechaInicio ");
            params.put("fechaInicio", inicio);
        }
        if (fin != null) {
            sql.append(" and coalesce(cv.fecha_emision_real, cv.fecha_emision) <= :fechaFin ");
            params.put("fechaFin", fin);
        }
        if (vendedorId != null) {
            sql.append(" and cv.funcionario_id = :vendedorId ");
            params.put("vendedorId", vendedorId);
        }
        if (almacenId != null) {
            sql.append(" and cv.almacen_id = :almacenId ");
            params.put("almacenId", almacenId);
        }
        sql.append(" group by ").append(groupColumn).append(" order by value desc ");
        Query query = buildQuery(sql.toString(), params);
        List<Object[]> rows = query.getResultList();
        return mapLabelValues(rows);
    }

    private void appendNotaPedidoFilters(StringBuilder sql,
                                         Map<String, Object> params,
                                         String alias,
                                         LocalDateTime inicio,
                                         LocalDateTime fin,
                                         Long vendedorId,
                                         Long almacenId,
                                         boolean soloConfirmadas) {
        if (soloConfirmadas) {
            sql.append(" and ").append(alias).append(".estado = :estadoConfirmada ");
            params.put("estadoConfirmada", "CONFIRMADA");
        }
        if (inicio != null) {
            sql.append(" and ").append(alias).append(".fecha_creacion >= :fechaInicio ");
            params.put("fechaInicio", inicio);
        }
        if (fin != null) {
            sql.append(" and ").append(alias).append(".fecha_creacion <= :fechaFin ");
            params.put("fechaFin", fin);
        }
        if (vendedorId != null) {
            sql.append(" and ").append(alias).append(".funcionario_id = :vendedorId ");
            params.put("vendedorId", vendedorId);
        }
        if (almacenId != null) {
            sql.append(" and exists (")
                    .append("select 1 from nota_pedido_detalle nd ")
                    .append("join nota_pedido_retiro nr on nr.nota_pedido_detalle_id = nd.id ")
                    .append("where nd.nota_pedido_id = ").append(alias).append(".id ")
                    .append("and nr.almacen_id = :almacenId ")
                    .append(") ");
            params.put("almacenId", almacenId);
        }
    }

    private Query buildQuery(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }
        return query;
    }

    private List<LabelValue> mapLabelValues(List<Object[]> rows) {
        List<LabelValue> values = new ArrayList<>();
        if (rows == null) {
            return values;
        }
        for (Object[] row : rows) {
            String label = row[0] != null ? row[0].toString() : "";
            BigDecimal value = toBigDecimal(row[1]);
            values.add(new LabelValue(label, value));
        }
        return values;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof BigInteger) {
            return new BigDecimal((BigInteger) value);
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    public static class DashboardTotals {
        private final BigDecimal total;
        private final long cantidad;

        public DashboardTotals(BigDecimal total, long cantidad) {
            this.total = total;
            this.cantidad = cantidad;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public long getCantidad() {
            return cantidad;
        }
    }

    public static class LabelValue {
        private final String label;
        private final BigDecimal value;

        public LabelValue(String label, BigDecimal value) {
            this.label = label;
            this.value = value;
        }

        public String getLabel() {
            return label;
        }

        public BigDecimal getValue() {
            return value;
        }
    }

    public static class PendienteFacturadaCounts {
        private final long pendientes;
        private final long facturadas;

        public PendienteFacturadaCounts(long pendientes, long facturadas) {
            this.pendientes = pendientes;
            this.facturadas = facturadas;
        }

        public long getPendientes() {
            return pendientes;
        }

        public long getFacturadas() {
            return facturadas;
        }
    }
}
