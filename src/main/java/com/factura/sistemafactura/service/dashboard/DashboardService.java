package com.factura.sistemafactura.service.dashboard;

import com.factura.sistemafactura.dto.dashboard.DashboardActividadResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardKpiResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardSeriesResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardSummaryResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardTopEntry;
import com.factura.sistemafactura.repository.dashboard.DashboardQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DashboardService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    private final DashboardQueryRepository dashboardQueryRepository;

    public DashboardService(DashboardQueryRepository dashboardQueryRepository) {
        this.dashboardQueryRepository = dashboardQueryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse obtenerResumen(LocalDate fechaInicio,
                                                   LocalDate fechaFin,
                                                   Long vendedorId,
                                                   Long almacenId) {
        DashboardDateRange range = normalizeRange(fechaInicio, fechaFin);
        DashboardQueryRepository.DashboardTotals totals = dashboardQueryRepository.fetchNotaPedidoTotals(
                range.getInicio(), range.getFin(), vendedorId, almacenId, true);
        BigDecimal totalVentas = totals.getTotal();
        long cantidadNotas = totals.getCantidad();
        BigDecimal ticketPromedio = BigDecimal.ZERO;
        if (cantidadNotas > 0) {
            ticketPromedio = totalVentas.divide(BigDecimal.valueOf(cantidadNotas), 2, RoundingMode.HALF_UP);
        }

        BigDecimal crecimiento = calcularCrecimiento(range, vendedorId, almacenId, totalVentas);
        DashboardTopEntry topVendedor = dashboardQueryRepository.fetchTopVendedor(
                range.getInicio(), range.getFin(), vendedorId, almacenId, true);
        DashboardTopEntry topCliente = dashboardQueryRepository.fetchTopCliente(
                range.getInicio(), range.getFin(), vendedorId, almacenId, true);

        DashboardKpiResponse kpis = new DashboardKpiResponse();
        kpis.setTotalVentas(totalVentas);
        kpis.setCantidadNotas(cantidadNotas);
        kpis.setTicketPromedio(ticketPromedio);
        kpis.setCrecimientoPct(crecimiento);
        kpis.setTopVendedor(normalizarTopEntry(topVendedor));
        kpis.setTopCliente(normalizarTopEntry(topCliente));
        return new DashboardSummaryResponse(kpis);
    }

    @Transactional(readOnly = true)
    public DashboardSeriesResponse obtenerTimeSeries(LocalDate fechaInicio,
                                                     LocalDate fechaFin,
                                                     Long vendedorId,
                                                     Long almacenId,
                                                     String agrupacion,
                                                     String metrica) {
        DashboardDateRange range = normalizeRange(fechaInicio, fechaFin);
        String agrupacionSafe = validarAgrupacion(agrupacion);
        String metricaSafe = validarMetricaSerie(metrica);
        List<DashboardQueryRepository.LabelValue> data = dashboardQueryRepository.fetchTimeSeries(
                range.getInicio(),
                range.getFin(),
                vendedorId,
                almacenId,
                true,
                agrupacionSafe,
                metricaSafe);
        return buildSeriesResponse(data, data.isEmpty() ? "Sin datos para el rango seleccionado" : null);
    }

    @Transactional(readOnly = true)
    public DashboardSeriesResponse obtenerRanking(LocalDate fechaInicio,
                                                  LocalDate fechaFin,
                                                  Long vendedorId,
                                                  Long almacenId,
                                                  String dimension,
                                                  String metrica,
                                                  Integer top) {
        DashboardDateRange range = normalizeRange(fechaInicio, fechaFin);
        String dimensionSafe = validarDimension(dimension);
        String metricaSafe = validarMetricaRanking(metrica);
        int topSafe = top == null ? 10 : Math.min(Math.max(top, 1), 50);
        List<DashboardQueryRepository.LabelValue> data = dashboardQueryRepository.fetchRanking(
                range.getInicio(),
                range.getFin(),
                vendedorId,
                almacenId,
                true,
                dimensionSafe,
                metricaSafe,
                topSafe);
        return buildSeriesResponse(data, data.isEmpty() ? "Sin datos para el ranking" : null);
    }

    @Transactional(readOnly = true)
    public DashboardSeriesResponse obtenerDistribucion(LocalDate fechaInicio,
                                                       LocalDate fechaFin,
                                                       Long vendedorId,
                                                       Long almacenId,
                                                       String tipo) {
        DashboardDateRange range = normalizeRange(fechaInicio, fechaFin);
        String tipoSafe = validarTipoDistribucion(tipo);

        List<DashboardQueryRepository.LabelValue> data;
        if ("estado_nota".equals(tipoSafe)) {
            data = dashboardQueryRepository.fetchNotaEstadoDistribution(
                    range.getInicio(), range.getFin(), vendedorId, almacenId);
        } else if ("notas_pendientes_vs_facturadas".equals(tipoSafe)) {
            DashboardQueryRepository.PendienteFacturadaCounts counts =
                    dashboardQueryRepository.fetchNotasPendientesFacturadas(
                            range.getInicio(), range.getFin(), vendedorId, almacenId);
            data = new ArrayList<>();
            data.add(new DashboardQueryRepository.LabelValue("Pendientes", BigDecimal.valueOf(counts.getPendientes())));
            data.add(new DashboardQueryRepository.LabelValue("Facturadas", BigDecimal.valueOf(counts.getFacturadas())));
        } else {
            data = dashboardQueryRepository.fetchComprobanteDistribution(
                    range.getInicio(), range.getFin(), vendedorId, almacenId, tipoSafe);
        }
        return buildSeriesResponse(data, data.isEmpty() ? "Sin datos para la distribución" : null);
    }

    @Transactional(readOnly = true)
    public List<DashboardActividadResponse> obtenerActividadesRecientes(LocalDate desde,
                                                                        LocalDate hasta,
                                                                        Long vendedorId,
                                                                        Long almacenId,
                                                                        String tipos,
                                                                        Integer offset,
                                                                        Integer limit) {
        DashboardDateRange range = normalizeRange(desde, hasta);
        List<String> tiposSafe = parseTipos(tipos);
        if (tiposSafe.isEmpty()) {
            return new ArrayList<>();
        }
        int limitSafe = limit == null ? 20 : Math.min(Math.max(limit, 1), 100);
        int offsetSafe = offset == null ? 0 : Math.max(offset, 0);
        List<DashboardQueryRepository.DashboardActividadRow> rows = dashboardQueryRepository.fetchRecentActivities(
                range.getInicio(),
                range.getFin(),
                vendedorId,
                almacenId,
                tiposSafe,
                offsetSafe,
                limitSafe);
        List<DashboardActividadResponse> resp = new ArrayList<>();
        for (DashboardQueryRepository.DashboardActividadRow row : rows) {
            String usuario = row.getUsuarioNombre();
            if (usuario == null || usuario.isBlank()) {
                usuario = "-";
            }
            String referencia = row.getReferencia();
            if (referencia == null || referencia.isBlank()) {
                referencia = "-";
            }
            resp.add(new DashboardActividadResponse(
                    row.getFecha(),
                    row.getTipo(),
                    referencia,
                    usuario,
                    row.getEstado(),
                    row.getUrlDetalle()
            ));
        }
        return resp;
    }

    private DashboardSeriesResponse buildSeriesResponse(List<DashboardQueryRepository.LabelValue> data, String message) {
        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        for (DashboardQueryRepository.LabelValue item : data) {
            labels.add(item.getLabel());
            values.add(item.getValue());
        }
        return new DashboardSeriesResponse(labels, values, message);
    }

    private DashboardTopEntry normalizarTopEntry(DashboardTopEntry entry) {
        if (entry == null) {
            return new DashboardTopEntry("-", BigDecimal.ZERO);
        }
        String nombre = entry.getNombre();
        if (nombre == null || nombre.isBlank()) {
            nombre = "-";
        }
        BigDecimal total = entry.getTotal() != null ? entry.getTotal() : BigDecimal.ZERO;
        return new DashboardTopEntry(nombre, total);
    }

    private BigDecimal calcularCrecimiento(DashboardDateRange range,
                                           Long vendedorId,
                                           Long almacenId,
                                           BigDecimal currentTotal) {
        LocalDate inicio = range.getInicio().toLocalDate();
        LocalDate fin = range.getFin().toLocalDate();
        long length = ChronoUnit.DAYS.between(inicio, fin) + 1;
        LocalDate prevEnd = inicio.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(length - 1);
        DashboardQueryRepository.DashboardTotals prevTotals = dashboardQueryRepository.fetchNotaPedidoTotals(
                prevStart.atStartOfDay(),
                prevEnd.atTime(23, 59, 59),
                vendedorId,
                almacenId,
                true);
        BigDecimal prevTotal = prevTotals.getTotal();
        if (prevTotal == null || prevTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal current = currentTotal != null ? currentTotal : BigDecimal.ZERO;
        BigDecimal diff = current.subtract(prevTotal);
        return diff.multiply(BigDecimal.valueOf(100))
                .divide(prevTotal, 2, RoundingMode.HALF_UP);
    }

    private String validarAgrupacion(String agrupacion) {
        if (agrupacion == null) {
            return "day";
        }
        String value = agrupacion.trim().toLowerCase();
        if (!value.equals("day") && !value.equals("week") && !value.equals("month")) {
            throw new IllegalArgumentException("Agrupacion invalida");
        }
        return value;
    }

    private String validarMetricaSerie(String metrica) {
        if (metrica == null) {
            return "totalVentas";
        }
        String value = metrica.trim();
        if (!value.equals("totalVentas") && !value.equals("cantidadNotas")) {
            throw new IllegalArgumentException("Metrica invalida");
        }
        return value;
    }

    private String validarDimension(String dimension) {
        if (dimension == null) {
            return "vendedores";
        }
        String value = dimension.trim().toLowerCase();
        if (!value.equals("vendedores") && !value.equals("clientes") && !value.equals("productos")) {
            throw new IllegalArgumentException("Dimension invalida");
        }
        return value;
    }

    private String validarMetricaRanking(String metrica) {
        if (metrica == null) {
            return "totalVentas";
        }
        String value = metrica.trim();
        if (!value.equals("totalVentas") && !value.equals("cantidad")) {
            throw new IllegalArgumentException("Metrica invalida");
        }
        return value;
    }

    private String validarTipoDistribucion(String tipo) {
        if (tipo == null) {
            return "estado_nota";
        }
        String value = tipo.trim().toLowerCase();
        if (!value.equals("contado_credito")
                && !value.equals("estado_nota")
                && !value.equals("tipo_pago")
                && !value.equals("notas_pendientes_vs_facturadas")) {
            throw new IllegalArgumentException("Tipo invalido");
        }
        return value;
    }

    private List<String> parseTipos(String tipos) {
        List<String> defaults = List.of("nota_pedido", "comprobantes", "guia_remision", "kardex");
        if (tipos == null || tipos.isBlank()) {
            return new ArrayList<>(defaults);
        }
        Set<String> result = new LinkedHashSet<>();
        String[] tokens = tipos.split(",");
        for (String token : tokens) {
            String value = token == null ? "" : token.trim().toLowerCase();
            if (value.isEmpty()) {
                continue;
            }
            if ("movimiento_stock".equals(value)) {
                value = "kardex";
            }
            if (!defaults.contains(value)) {
                throw new IllegalArgumentException("Tipo invalido");
            }
            result.add(value);
        }
        return new ArrayList<>(result);
    }

    private DashboardDateRange normalizeRange(LocalDate inicio, LocalDate fin) {
        LocalDate now = LocalDate.now(ZONA_LIMA);
        LocalDate start = inicio != null ? inicio : now.minusDays(30);
        LocalDate end = fin != null ? fin : now;
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Rango de fechas invalido");
        }
        LocalDateTime inicioDt = start.atStartOfDay();
        LocalDateTime finDt = end.atTime(23, 59, 59);
        return new DashboardDateRange(inicioDt, finDt);
    }

    private static class DashboardDateRange {
        private final LocalDateTime inicio;
        private final LocalDateTime fin;

        DashboardDateRange(LocalDateTime inicio, LocalDateTime fin) {
            this.inicio = inicio;
            this.fin = fin;
        }

        public LocalDateTime getInicio() {
            return inicio;
        }

        public LocalDateTime getFin() {
            return fin;
        }
    }
}
