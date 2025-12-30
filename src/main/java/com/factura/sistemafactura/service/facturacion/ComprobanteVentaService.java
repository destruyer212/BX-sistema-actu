package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorListadoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorUpdateRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteSunatAceptadoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteSunatBajaResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoPrefillDetalle;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoPrefillResponse;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.TipoPrecioProducto;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteCuotaRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.util.IgvCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ComprobanteVentaService {

    private static final Logger log = LoggerFactory.getLogger(ComprobanteVentaService.class);
    private static final String MSG_NC_SOLO_FACTURAS = "Solo se permite Nota de Crédito para FACTURAS";

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal TRACE_UNIT_100 = new BigDecimal("100.00");
    private static final List<EstadoComprobanteVenta> ESTADOS_CANCELADOS = List.of(
            EstadoComprobanteVenta.ANULADO_POR_BAJA, EstadoComprobanteVenta.ANULADO_POR_NC);

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ClienteRepository clienteRepository;
    private final AlmacenRepository almacenRepository;
    private final ProductoRepository productoRepository;
    private final NotaPedidoRepository notaPedidoRepository;
    private final NotaCreditoRepository notaCreditoRepository;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final UsuarioRepository usuarioRepository;
    private final ComprobanteCuotaRepository comprobanteCuotaRepository;
    private final SeriesService seriesService;
    private final ReceptorSnapshotService receptorSnapshotService;
    private final AjusteSnapshotService ajusteSnapshotService;

    public ComprobanteVentaService(ComprobanteVentaRepository comprobanteVentaRepository,
            ClienteRepository clienteRepository,
            AlmacenRepository almacenRepository,
            ProductoRepository productoRepository,
            NotaPedidoRepository notaPedidoRepository,
            NotaCreditoRepository notaCreditoRepository,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            UsuarioRepository usuarioRepository,
            ComprobanteCuotaRepository comprobanteCuotaRepository,
            SeriesService seriesService,
            ReceptorSnapshotService receptorSnapshotService,
            AjusteSnapshotService ajusteSnapshotService) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.clienteRepository = clienteRepository;
        this.almacenRepository = almacenRepository;
        this.productoRepository = productoRepository;
        this.notaPedidoRepository = notaPedidoRepository;
        this.notaCreditoRepository = notaCreditoRepository;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.usuarioRepository = usuarioRepository;
        this.comprobanteCuotaRepository = comprobanteCuotaRepository;
        this.seriesService = seriesService;
        this.receptorSnapshotService = receptorSnapshotService;
        this.ajusteSnapshotService = ajusteSnapshotService;
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarElegiblesNd01(String texto) {
        List<EstadoComprobanteCuota> estados = List.of(EstadoComprobanteCuota.PENDIENTE, EstadoComprobanteCuota.VENCIDA);
        List<ComprobanteVenta> comps = comprobanteVentaRepository.findElegiblesNd01(
                TipoComprobanteVenta.FACTURA,
                EstadoComprobanteVenta.EMITIDA,
                SunatEstado.ACEPTADA,
                FormaPagoComprobante.CREDITO,
                LocalDate.now(),
                estados);
        String term = texto != null ? texto.trim().toLowerCase(Locale.ROOT) : null;
        return comps.stream()
                .filter(comp -> matchTexto(comp, term))
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerResumenNd01(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Comprobante no encontrado");
        }
        comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        List<EstadoComprobanteCuota> estados = List.of(EstadoComprobanteCuota.PENDIENTE, EstadoComprobanteCuota.VENCIDA);
        LocalDate hoy = LocalDate.now();
        long vencidas = comprobanteCuotaRepository.countVencidasConSaldo(comprobanteId, hoy, estados);
        BigDecimal saldoVencido = comprobanteCuotaRepository.sumSaldoVencido(comprobanteId, hoy, estados);
        return Map.of(
                "cuotasVencidas", vencidas,
                "saldoVencidoTotal", saldoVencido != null ? saldoVencido : BigDecimal.ZERO
        );
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarBorradores() {
        return listarPorEstado(EstadoComprobanteVenta.BORRADOR);
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarTodos() {
        Sort sort = Sort.by(Sort.Order.desc("fechaEmisionReal"), Sort.Order.desc("fechaEmision"), Sort.Order.desc("id"));
        List<ComprobanteVenta> comps = comprobanteVentaRepository.findAll(sort);
        return comps.stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarPorEstado(EstadoComprobanteVenta estado) {
        Sort sort = resolverOrdenEstado(estado);
        long totalStart = System.nanoTime();
        long findStart = System.nanoTime();
        List<ComprobanteVenta> comps = comprobanteVentaRepository.findByEstado(estado, sort);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<ComprobanteBorradorListadoResponse> resp = comps.stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[SUNAT_PERF] step=find_ms={}", findMs);
        log.info("[SUNAT_PERF] step=map_ms={}", mapMs);
        log.info("[SUNAT_PERF] rows={}", resp.size());
        log.info("[SUNAT_PERF] total_ms={}", totalMs);
        return resp;
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarPorEstado(EstadoComprobanteVenta estado,
            TipoComprobanteVenta tipo) {
        if (tipo == null) {
            return listarPorEstado(estado);
        }
        Sort sort = resolverOrdenEstado(estado);
        long totalStart = System.nanoTime();
        long findStart = System.nanoTime();
        List<ComprobanteVenta> comps = comprobanteVentaRepository.findByEstadoAndTipo(estado, tipo, sort);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<ComprobanteBorradorListadoResponse> resp = comps.stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[SUNAT_PERF] step=find_ms={}", findMs);
        log.info("[SUNAT_PERF] step=map_ms={}", mapMs);
        log.info("[SUNAT_PERF] rows={}", resp.size());
        log.info("[SUNAT_PERF] total_ms={}", totalMs);
        return resp;
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarPorEstado(EstadoComprobanteVenta estado,
            TipoComprobanteVenta tipo, SunatEstado sunatEstado) {
        if (sunatEstado == null) {
            return listarPorEstado(estado, tipo);
        }
        Sort sort = resolverOrdenEstado(estado);
        long totalStart = System.nanoTime();
        long findStart = System.nanoTime();
        List<ComprobanteVenta> comps = tipo != null
                ? comprobanteVentaRepository.findByEstadoAndTipoAndSunatEstado(estado, tipo, sunatEstado, sort)
                : comprobanteVentaRepository.findByEstadoAndSunatEstado(estado, sunatEstado, sort);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<ComprobanteBorradorListadoResponse> resp = comps.stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[SUNAT_PERF] step=find_ms={}", findMs);
        log.info("[SUNAT_PERF] step=map_ms={}", mapMs);
        log.info("[SUNAT_PERF] rows={}", resp.size());
        log.info("[SUNAT_PERF] total_ms={}", totalMs);
        return resp;
    }

    @Transactional(readOnly = true)
    public List<ComprobanteBorradorListadoResponse> listarCancelados() {
        Sort sort = Sort.by(Sort.Order.desc("fechaAnulacion"), Sort.Order.desc("id"));
        List<ComprobanteVenta> comps = comprobanteVentaRepository.findByEstadoIn(ESTADOS_CANCELADOS, sort);
        List<ComprobanteBorradorListadoResponse> resp = comps.stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long baja = comps.stream().filter(comp -> comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA).count();
        long nc = comps.stream().filter(comp -> comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC).count();
        log.info("[CV_CANCELADOS] total={} baja={} nc={}", resp.size(), baja, nc);
        return resp;
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ComprobanteBorradorListadoResponse> listarPorEstado(
            EstadoComprobanteVenta estado,
            org.springframework.data.domain.Pageable pageable) {
        Sort sort = resolverOrdenEstado(estado);
        org.springframework.data.domain.Pageable effective = pageable == null
                ? org.springframework.data.domain.PageRequest.of(0, 50, sort)
                : org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        long totalStart = System.nanoTime();
        long findStart = System.nanoTime();
        org.springframework.data.domain.Page<ComprobanteVenta> page = comprobanteVentaRepository.findByEstado(estado, effective);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<ComprobanteBorradorListadoResponse> content = page.getContent().stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[SUNAT_PERF] step=find_ms={}", findMs);
        log.info("[SUNAT_PERF] step=map_ms={}", mapMs);
        log.info("[SUNAT_PERF] rows={}", content.size());
        log.info("[SUNAT_PERF] total_ms={}", totalMs);
        return new org.springframework.data.domain.PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ComprobanteBorradorListadoResponse> listarCancelados(
            org.springframework.data.domain.Pageable pageable) {
        Sort sort = Sort.by(Sort.Order.desc("fechaAnulacion"), Sort.Order.desc("id"));
        org.springframework.data.domain.Pageable effective = pageable == null
                ? org.springframework.data.domain.PageRequest.of(0, 50, sort)
                : org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        org.springframework.data.domain.Page<ComprobanteVenta> page = comprobanteVentaRepository
                .findByEstadoIn(ESTADOS_CANCELADOS, effective);
        List<ComprobanteBorradorListadoResponse> content = page.getContent().stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        long baja = page.getContent().stream()
                .filter(comp -> comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA)
                .count();
        long nc = page.getContent().stream()
                .filter(comp -> comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC)
                .count();
        log.info("[CV_CANCELADOS] page_total={} baja={} nc={}", content.size(), baja, nc);
        return new org.springframework.data.domain.PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ComprobanteBorradorListadoResponse> listarBorradoresFiltrados(
            String texto,
            EstadoComprobanteVenta estado,
            TipoComprobanteVenta tipo,
            FormaPagoComprobante formaPago,
            TipoPagoComprobante tipoPago,
            Long vendedorId,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            boolean pendientesSunat,
            boolean bajasPendientesSunat,
            Pageable pageable) {
        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasFiltros = hasTexto
                || tipo != null
                || formaPago != null
                || tipoPago != null
                || vendedorId != null
                || fechaInicio != null
                || fechaFin != null
                || pendientesSunat
                || bajasPendientesSunat;
        if (fechaInicio == null && fechaFin == null && !hasFiltros) {
            fechaInicio = LocalDate.now().minusDays(30);
        }

        Sort sort = resolverOrdenListado(estado);
        Pageable effective = pageable == null
                ? PageRequest.of(0, 50, sort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;

        Specification<ComprobanteVenta> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }
            if (pendientesSunat) {
                predicates.add(cb.equal(root.get("estado"), EstadoComprobanteVenta.EMITIDA));
                Expression<SunatEstado> sunatExpr = root.get("sunatEstado");
                predicates.add(cb.or(
                        cb.isNull(sunatExpr),
                        sunatExpr.in(SunatEstado.PENDIENTE, SunatEstado.RECHAZADA)
                ));
            }
            if (bajasPendientesSunat) {
                predicates.add(cb.equal(root.get("estado"), EstadoComprobanteVenta.ANULADO_POR_BAJA));
                Expression<SunatEstado> sunatBajaExpr = root.get("sunatBajaEstado");
                predicates.add(cb.or(
                        cb.isNull(sunatBajaExpr),
                        sunatBajaExpr.in(SunatEstado.PENDIENTE, SunatEstado.RECHAZADA)
                ));
            }
            if (tipo != null) {
                predicates.add(cb.equal(root.get("tipo"), tipo));
            }
            if (formaPago != null) {
                predicates.add(cb.equal(root.get("formaPago"), formaPago));
            }
            if (tipoPago != null) {
                predicates.add(cb.equal(root.get("tipoPago"), tipoPago));
            }
            if (vendedorId != null) {
                Join<ComprobanteVenta, Funcionario> funcionario = root.join("funcionario", JoinType.LEFT);
                predicates.add(cb.equal(funcionario.get("id"), vendedorId));
            }
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = resolveFechaReferencia(cb, root, estado);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }
            if (term != null && !term.isBlank()) {
                String like = "%" + term + "%";
                Join<ComprobanteVenta, Cliente> cliente = root.join("cliente", JoinType.LEFT);
                Join<ComprobanteVenta, NotaPedido> notaPedido = root.join("notaPedido", JoinType.LEFT);
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNumDoc")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNombre")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("razonSocial")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("nombres")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("apellidoPaterno")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("apellidoMaterno")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("numeroDocumento")), like));
                orPredicates.add(cb.like(cb.lower(cliente.get("ruc")), like));
                orPredicates.add(cb.like(cb.lower(notaPedido.get("numero")), like));

                if (term.matches("\\d+")) {
                    try {
                        Long notaId = Long.parseLong(term);
                        orPredicates.add(cb.equal(notaPedido.get("id"), notaId));
                    } catch (NumberFormatException ignored) {
                        // ignore
                    }
                }

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serie = parts[0].trim().toUpperCase(Locale.ROOT);
                    String correlativoRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (correlativoRaw.isBlank()) {
                        correlativoRaw = "0";
                    }
                    try {
                        Integer correlativo = Integer.valueOf(correlativoRaw);
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(root.get("serie")), serie),
                                cb.equal(root.get("correlativo"), correlativo)
                        ));
                    } catch (NumberFormatException ignored) {
                        // ignore
                    }
                }
                predicates.add(cb.or(orPredicates.toArray(new Predicate[0])));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ComprobanteVenta> page = comprobanteVentaRepository.findAll(spec, effective);
        List<ComprobanteBorradorListadoResponse> content = page.getContent().stream()
                .map(this::mapearBorradorListado)
                .collect(Collectors.toList());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ComprobanteSunatAceptadoResponse> listarAceptadosSunat(
            String texto,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Pageable pageable) {
        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasFiltros = hasTexto || fechaInicio != null || fechaFin != null;
        if (!hasFiltros) {
            fechaInicio = LocalDate.now(ZONA_LIMA).minusDays(30);
        }

        Sort sort = Sort.by(Sort.Order.desc("fechaRespuestaSunat"),
                Sort.Order.desc("fechaEmisionReal"),
                Sort.Order.desc("fechaEmision"),
                Sort.Order.desc("id"));
        Pageable effective = pageable == null
                ? PageRequest.of(0, 30, sort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;

        Specification<ComprobanteVenta> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("sunatEstado"), SunatEstado.ACEPTADA));

            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = cb.coalesce(
                        root.get("fechaRespuestaSunat"),
                        root.get("fechaEmisionReal"));
                fechaRef = cb.coalesce(fechaRef, root.get("fechaEmision"));
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }

            if (term != null && !term.isBlank()) {
                String like = "%" + term + "%";
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNombre")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNumDoc")), like));

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serie = parts[0].trim().toUpperCase(Locale.ROOT);
                    String correlativoRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (correlativoRaw.isBlank()) {
                        correlativoRaw = "0";
                    }
                    try {
                        Integer correlativo = Integer.valueOf(correlativoRaw);
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(root.get("serie")), serie),
                                cb.equal(root.get("correlativo"), correlativo)
                        ));
                    } catch (NumberFormatException ignored) {
                        // ignore
                    }
                }

                predicates.add(cb.or(orPredicates.toArray(new Predicate[0])));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ComprobanteVenta> page = comprobanteVentaRepository.findAll(spec, effective);
        List<ComprobanteSunatAceptadoResponse> content = page.getContent().stream()
                .map(this::mapearAceptadoSunat)
                .collect(Collectors.toList());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ComprobanteSunatBajaResponse> listarBajasSunat(
            String texto,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Pageable pageable) {
        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasFiltros = hasTexto || fechaInicio != null || fechaFin != null;
        if (!hasFiltros) {
            fechaInicio = LocalDate.now(ZONA_LIMA).minusDays(30);
        }

        Sort sort = Sort.by(Sort.Order.desc("fechaRespuestaBaja"),
                Sort.Order.desc("fechaEnvioBaja"),
                Sort.Order.desc("fechaEmisionReal"),
                Sort.Order.desc("fechaEmision"),
                Sort.Order.desc("id"));
        Pageable effective = pageable == null
                ? PageRequest.of(0, 30, sort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;

        Specification<ComprobanteVenta> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("sunatBajaEstado"), SunatEstado.ACEPTADA));

            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = cb.coalesce(
                        root.get("fechaRespuestaBaja"),
                        root.get("fechaEnvioBaja"));
                fechaRef = cb.coalesce(fechaRef, root.get("fechaEmisionReal"));
                fechaRef = cb.coalesce(fechaRef, root.get("fechaEmision"));
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }

            if (term != null && !term.isBlank()) {
                String like = "%" + term + "%";
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNombre")), like));
                orPredicates.add(cb.like(cb.lower(root.get("receptorNumDoc")), like));

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serie = parts[0].trim().toUpperCase(Locale.ROOT);
                    String correlativoRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (correlativoRaw.isBlank()) {
                        correlativoRaw = "0";
                    }
                    try {
                        Integer correlativo = Integer.parseInt(correlativoRaw);
                        Predicate serieEq = cb.equal(root.get("serie"), serie);
                        Predicate correlativoEq = cb.equal(root.get("correlativo"), correlativo);
                        orPredicates.add(cb.and(serieEq, correlativoEq));
                    } catch (NumberFormatException ignored) {
                        // ignore invalid correlativo
                    }
                }

                predicates.add(cb.or(orPredicates.toArray(new Predicate[0])));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ComprobanteVenta> page = comprobanteVentaRepository.findAll(spec, effective);
        List<ComprobanteSunatBajaResponse> content = page.getContent().stream()
                .map(this::mapearBajaSunat)
                .collect(Collectors.toList());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ComprobanteVentaResponse obtener(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        return mapearRespuesta(comp);
    }

    public NotaCreditoPrefillResponse obtenerNotaCreditoPrefill(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getTipo() == TipoComprobanteVenta.BOLETA) {
            throw new IllegalStateException(MSG_NC_SOLO_FACTURAS);
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("El comprobante no está EMITIDA");
        }
        if (comp.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("El comprobante no está ACEPTADA por SUNAT");
        }
        NotaCreditoPrefillResponse resp = new NotaCreditoPrefillResponse();
        resp.setComprobanteId(comp.getId());
        resp.setComprobanteTipo(comp.getTipo() != null ? comp.getTipo().name() : null);
        resp.setComprobanteSerie(comp.getSerie());
        resp.setComprobanteCorrelativo(comp.getCorrelativo());
        String numero = comp.getNumero();
        if ((numero == null || numero.isBlank()) && comp.getSerie() != null && comp.getCorrelativo() != null) {
            numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        resp.setComprobanteNumero(numero);
        resp.setFechaEmision(comp.getFechaEmision());
        resp.setFechaEmisionReal(comp.getFechaEmisionReal());
        resp.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
        resp.setFechaRespuestaSunat(comp.getFechaRespuestaSunat());
        resp.setClienteNombre(comp.getCliente() != null ? buildNombreCliente(comp.getCliente()) : null);
        resp.setClienteDocumento(obtenerDocumentoCliente(comp.getCliente()));
        resp.setClienteDireccion(comp.getDireccion());
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        List<NotaCreditoPrefillDetalle> detalles = comp.getDetalles() == null ? List.of()
                : comp.getDetalles().stream().map(det -> {
                    NotaCreditoPrefillDetalle d = new NotaCreditoPrefillDetalle();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setProductoNombre(det.getProducto() != null ? det.getProducto().getNombre() : null);
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setTotal(det.getTotalItem() != null ? det.getTotalItem() : det.getTotal());
                    d.setIgvPorcentaje(det.getIgvPorcentaje());
                    d.setPrecioIncluyeIgv(det.getPrecioIncluyeIgv());
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(detalles);
        return resp;
    }

    @Transactional
    public ComprobanteVentaResponse actualizarBorrador(Long id, ComprobanteBorradorUpdateRequest request) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getEstado() != EstadoComprobanteVenta.BORRADOR) {
            throw new IllegalStateException("Solo se pueden editar comprobantes en borrador");
        }
        TipoPagoComprobante tipoPago = TipoPagoComprobante.normalizarRequest(request.getTipoPago());
        validarCabeceraBorrador(request.getFormaPago(), tipoPago, request.getFechaVencimiento(),
                request.getCuotas(), request.getFrecuenciaDias());
        LocalDateTime fecha = request.getFechaEmision() != null
                ? request.getFechaEmision().atStartOfDay().atZone(ZONA_LIMA).toLocalDateTime()
                : LocalDate.now(ZONA_LIMA).atStartOfDay();
        comp.setFechaEmision(fecha);
        comp.setFormaPago(request.getFormaPago());
        comp.setTipoPago(tipoPago);
        if (request.getFormaPago() == FormaPagoComprobante.CREDITO) {
            comp.setFechaVencimiento(request.getFechaVencimiento());
            boolean esAbonos = TipoPagoComprobante.esAbonos(tipoPago);
            comp.setCuotas(esAbonos ? request.getCuotas() : null);
            comp.setFrecuenciaDias(esAbonos ? request.getFrecuenciaDias() : null);
        } else {
            comp.setFechaVencimiento(null);
            comp.setCuotas(null);
            comp.setFrecuenciaDias(null);
        }
        comp.setObservaciones(request.getObservaciones());
        comp.setSerie(null);
        comp.setCorrelativo(null);
        comp.setNumero(null);
        Funcionario funcionario = resolverFuncionario(comp);
        if (funcionario != null) {
            asignarFuncionario(comp, funcionario);
        }
        ComprobanteVenta actualizado = comprobanteVentaRepository.save(comp);
        return mapearRespuesta(actualizado);
    }

    @Transactional
    public ComprobanteVentaResponse emitir(ComprobanteVentaRequest request) {
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El comprobante requiere al menos un detalle");
        }
        Cliente cliente = clienteRepository.findById(request.getClienteId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        Almacen almacen = almacenRepository.findById(request.getAlmacenId())
                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
        NotaPedido notaPedido = null;
        if (request.getNotaPedidoId() != null) {
            notaPedido = notaPedidoRepository.findById(request.getNotaPedidoId())
                    .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
            if (notaPedido.getEstado() != EstadoNotaPedido.CONFIRMADA) {
                throw new IllegalStateException("La nota de pedido debe estar CONFIRMADA para emitir");
            }
            if (comprobanteVentaRepository.existsByNotaPedidoId(request.getNotaPedidoId())) {
                throw new IllegalStateException("La nota de pedido ya tiene un comprobante emitido");
            }
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        validarTipoComprobanteCliente(cliente, request.getTipo());

        NumeroDocumento numeroDocumento = obtenerNumeroEmision(request.getTipo());
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(request.getTipo());
        comp.setSerie(numeroDocumento.getSerie());
        comp.setCorrelativo(numeroDocumento.getCorrelativo());
        comp.setNumero(numeroDocumento.getNumero());
        comp.setCliente(cliente);
        comp.setAlmacen(almacen);
        comp.setNotaPedido(notaPedido);
        if (notaPedido != null) {
            Funcionario funcionario = validarFuncionarioRequerido(resolverFuncionario(notaPedido));
            asignarFuncionario(comp, funcionario);
        }
        receptorSnapshotService.aplicarSnapshot(comp, cliente, notaPedido);
        if (notaPedido != null) {
            ajusteSnapshotService.aplicarSnapshotAjuste(comp, notaPedido);
        } else {
            comp.setSubtotal(request.getSubtotal());
            comp.setIgv(request.getIgv());
            comp.setTotal(request.getTotal());
        }
        comp.setUsuario(crearReferenciaUsuario(usuario.getId()));
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setFechaEmision(LocalDate.now(ZONA_LIMA).atStartOfDay());
        comp.setFechaEmisionReal(LocalDateTime.now(ZONA_LIMA));
        comp.setEmitidoPor(usuario);
        comp.setFechaAnulacion(null);
        comp.setAnuladoPor(null);

        List<ComprobanteVentaDetalle> detalles = new ArrayList<>();
        for (ComprobanteVentaDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
            det.setComprobanteVenta(comp);
            det.setProducto(producto);
            det.setCantidad(detReq.getCantidad());
            det.setPrecioUnitario(detReq.getPrecioUnitario());
            TipoPrecioProducto precioTipo = resolverPrecioTipo(detReq.getPrecioTipo());
            validarPrecioOferta(cliente, precioTipo);
            validarPrecioDisponible(producto, precioTipo);
            BigDecimal precioBase = obtenerPrecioBaseProducto(producto);
            det.setPrecioTipo(precioTipo);
            det.setPrecioBase(precioBase);
            detalles.add(det);
        }
        TotalesDetalle totales = notaPedido != null
                ? calcularTotalesDetalleConAjuste(detalles, notaPedido)
                : calcularTotalesDetalle(detalles);
        if (notaPedido == null && request.getTotal() != null
                && request.getTotal().setScale(2, RoundingMode.HALF_UP)
                .subtract(totales.total).abs().compareTo(new BigDecimal("0.02")) > 0) {
            throw new IllegalArgumentException("El total no coincide con el detalle calculado");
        }
        comp.setSubtotal(totales.subtotal);
        comp.setIgv(totales.igv);
        comp.setTotal(totales.total);
        comp.getDetalles().addAll(detalles);

        ComprobanteVenta guardado = null;
        for (int intento = 0; intento < 2; intento++) {
            try {
                guardado = comprobanteVentaRepository.save(comp);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (intento >= 1) {
                    throw new ValidationException(Map.of("serie", "Número de comprobante duplicado, intente nuevamente"));
                }
                NumeroDocumento nuevoNumero = obtenerNumeroEmision(request.getTipo());
                comp.setSerie(nuevoNumero.getSerie());
                comp.setCorrelativo(nuevoNumero.getCorrelativo());
                comp.setNumero(nuevoNumero.getNumero());
            }
        }

        final ComprobanteVenta guardadoFinal = guardado;
        List<Long> movimientos = new ArrayList<>();
        for (ComprobanteVentaDetalle det : guardadoFinal.getDetalles()) {
            com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest movimiento = new com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest();
            movimiento.setProductoId(det.getProducto().getId());
            movimiento.setAlmacenId(guardadoFinal.getAlmacen().getId());
            movimiento.setTipoMovimientoId(request.getTipoMovimientoId());
            movimiento.setCantidad(det.getCantidad());
            movimiento.setMotivo("Venta " + guardadoFinal.getSerie() + "-" + String.format("%08d", guardadoFinal.getCorrelativo()));
            movimiento.setDetalle("Comprobante " + guardadoFinal.getTipo().name());
            movimiento.setSalida(true);
            var kardex = movimientoStockService.registrarMovimiento(movimiento);
            movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                ms.setComprobanteVenta(guardadoFinal);
                movimientoStockRepository.save(ms);
            });
            movimientos.add(kardex.getId());
        }
        return mapearRespuesta(guardadoFinal, movimientos);
    }


    private void validarTipoComprobanteCliente(Cliente cliente, TipoComprobanteVenta tipo) {
        ClienteReceptorMapper.map(cliente, tipo);
    }

    private ComprobanteVentaResponse mapearRespuesta(ComprobanteVenta comp) {
        return mapearRespuesta(comp, List.of());
    }

    private ComprobanteVentaResponse mapearRespuesta(ComprobanteVenta comp, List<Long> movimientoIds) {
        ComprobanteVentaResponse resp = new ComprobanteVentaResponse();
        resp.setId(comp.getId());
        resp.setTipo(comp.getTipo());
        resp.setSerie(comp.getSerie());
        resp.setCorrelativo(comp.getCorrelativo());
        resp.setNumero(comp.getNumero());
        resp.setClienteId(comp.getCliente() != null ? comp.getCliente().getId() : null);
        resp.setAlmacenId(comp.getAlmacen() != null ? comp.getAlmacen().getId() : null);
        resp.setNotaPedidoId(comp.getNotaPedido() != null ? comp.getNotaPedido().getId() : null);
        resp.setEstado(comp.getEstado());
        resp.setSunatEstado(comp.getSunatEstado());
        resp.setSunatBajaEstado(comp.getSunatBajaEstado());
        resp.setSunatBajaTicket(comp.getSunatBajaTicket());
        resp.setSunatBajaMensaje(comp.getSunatBajaMensaje());
        resp.setFechaEnvioBaja(comp.getFechaEnvioBaja());
        resp.setFechaRespuestaBaja(comp.getFechaRespuestaBaja());
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        resp.setAjusteTipo(comp.getAjusteTipo() != null ? comp.getAjusteTipo().name() : null);
        resp.setAjusteForma(comp.getAjusteForma() != null ? comp.getAjusteForma().name() : null);
        resp.setAjusteValor(comp.getAjusteValor());
        resp.setAjusteMonto(comp.getAjusteMonto());
        resp.setClienteNombre(comp.getCliente() != null ? buildNombreCliente(comp.getCliente()) : null);
        resp.setClienteDocumento(obtenerDocumentoCliente(comp.getCliente()));
        resp.setReceptorNombre(comp.getReceptorNombre());
        resp.setReceptorNumDoc(comp.getReceptorNumDoc());
        resp.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        resp.setUsuarioNombre(obtenerUsuarioNombre(comp.getUsuario()));
        resp.setCreadoPorNombre(obtenerUsuarioNombre(comp.getUsuario()));
        resp.setFechaEmision(comp.getFechaEmision());
        resp.setFechaBorrador(comp.getFechaBorrador());
        resp.setFechaEmisionReal(comp.getFechaEmisionReal());
        resp.setFechaAnulacion(comp.getFechaAnulacion());
        resp.setFormaPago(comp.getFormaPago() != null ? comp.getFormaPago().name() : null);
        resp.setTipoPago(TipoPagoComprobante.normalizarNombre(comp.getTipoPago()));
        resp.setFechaVencimiento(comp.getFechaVencimiento());
        resp.setCuotas(comp.getCuotas());
        resp.setFrecuenciaDias(comp.getFrecuenciaDias());
        resp.setObservaciones(comp.getObservaciones());
        resp.setMovimientoStockIds(movimientoIds);
        Funcionario funcionario = resolverFuncionario(comp);
        if (funcionario != null) {
            resp.setFuncionarioId(funcionario.getId());
            resp.setFuncionarioNombre(buildNombreFuncionario(funcionario));
        }
        if (comp.getEmitidoPor() != null) {
            resp.setEmitidoPorId(comp.getEmitidoPor().getId());
            resp.setEmitidoPorNombre(obtenerUsuarioNombre(comp.getEmitidoPor()));
        }
        resp.setAprobadoPorNombre(obtenerUsuarioNombre(comp.getEmitidoPor()));
        if (comp.getAnuladoPor() != null) {
            resp.setAnuladoPorId(comp.getAnuladoPor().getId());
            resp.setAnuladoPorNombre(obtenerUsuarioNombre(comp.getAnuladoPor()));
        }
        List<ComprobanteVentaDetalleResponse> dets = comp.getDetalles() == null ? List.of()
                : comp.getDetalles().stream()
                    .map(this::mapearDetalleRespuesta)
                    .collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
    }

    private ComprobanteVentaDetalleResponse mapearDetalleRespuesta(ComprobanteVentaDetalle det) {
        ComprobanteVentaDetalleResponse d = new ComprobanteVentaDetalleResponse();
        d.setDetalleId(det.getId());
        d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
        d.setProductoCodigoInventario(det.getProducto() != null ? det.getProducto().getCodigoInventario() : null);
        d.setProductoNombre(det.getProducto() != null ? det.getProducto().getNombre() : null);
        d.setCantidad(det.getCantidad());
        d.setPrecioUnitario(det.getPrecioUnitario());
        d.setPrecioBase(det.getPrecioBase());
        d.setPrecioTipo(det.getPrecioTipo() != null ? det.getPrecioTipo().name() : null);
        d.setTotal(det.getTotal());

        BigDecimal subtotalItem = det.getSubtotalItem();
        BigDecimal igvItem = det.getIgvItem();
        BigDecimal totalItem = det.getTotalItem();
        d.setSubtotalItem(subtotalItem);
        d.setIgvItem(igvItem);
        d.setTotalItem(totalItem != null ? totalItem : det.getTotal());
        d.setIgvPorcentaje(det.getIgvPorcentaje());
        d.setPrecioIncluyeIgv(det.getPrecioIncluyeIgv());
        if (det.getProducto() != null) {
            d.setTipoIgv(det.getProducto().getTipoIgv() != null ? det.getProducto().getTipoIgv().name() : null);
            d.setAfectoIgv(det.getProducto().getAfectoIgv());
        }
        return d;
    }

    private ComprobanteBorradorListadoResponse mapearBorradorListado(ComprobanteVenta comp) {
        ComprobanteBorradorListadoResponse dto = new ComprobanteBorradorListadoResponse();
        dto.setId(comp.getId());
        dto.setTipo(comp.getTipo() != null ? comp.getTipo().name() : null);
        dto.setSerie(comp.getSerie());
        dto.setCorrelativo(comp.getCorrelativo());
        String numero = comp.getNumero();
        if ((numero == null || numero.isBlank()) && comp.getSerie() != null && comp.getCorrelativo() != null) {
            numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        dto.setNumero(numero);
        dto.setClienteId(comp.getCliente() != null ? comp.getCliente().getId() : null);
        dto.setClienteNombre(comp.getCliente() != null ? buildNombreCliente(comp.getCliente()) : null);
        dto.setClienteDocumento(obtenerDocumentoCliente(comp.getCliente()));
        dto.setClienteDocTipo(obtenerTipoDocumentoCliente(comp.getCliente()));
        dto.setClienteDocNro(obtenerDocumentoCliente(comp.getCliente()));
        Funcionario funcionario = resolverFuncionario(comp);
        dto.setFuncionarioNombre(funcionario != null ? buildNombreFuncionario(funcionario) : null);
        dto.setFechaEmision(comp.getFechaEmision());
        dto.setFechaBorrador(comp.getFechaBorrador());
        dto.setFechaEmisionReal(comp.getFechaEmisionReal());
        dto.setFechaAnulacion(comp.getFechaAnulacion());
        dto.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
        dto.setSunatMensaje(comp.getSunatMensaje());
        dto.setFechaEnvioSunat(comp.getFechaEnvioSunat());
        dto.setFechaRespuestaSunat(comp.getFechaRespuestaSunat());
        dto.setSunatBajaEstado(comp.getSunatBajaEstado() != null ? comp.getSunatBajaEstado().name() : null);
        dto.setSunatBajaTicket(comp.getSunatBajaTicket());
        dto.setSunatBajaMensaje(comp.getSunatBajaMensaje());
        dto.setFechaEnvioBaja(comp.getFechaEnvioBaja());
        dto.setFechaRespuestaBaja(comp.getFechaRespuestaBaja());
        dto.setFormaPago(comp.getFormaPago() != null ? comp.getFormaPago().name() : null);
        dto.setTipoPago(TipoPagoComprobante.normalizarNombre(comp.getTipoPago()));
        dto.setFechaVencimiento(comp.getFechaVencimiento());
        dto.setCuotas(comp.getCuotas());
        dto.setFrecuenciaDias(comp.getFrecuenciaDias());
        dto.setSubtotal(comp.getSubtotal());
        dto.setIgv(comp.getIgv());
        dto.setTotal(comp.getTotal());
        dto.setUsuarioNombre(obtenerUsuarioNombre(comp.getUsuario()));
        dto.setCreadoPorNombre(obtenerUsuarioNombre(comp.getUsuario()));
        dto.setAprobadoPorNombre(obtenerUsuarioNombre(comp.getEmitidoPor()));
        dto.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        dto.setEstado(comp.getEstado() != null ? comp.getEstado().name() : null);
        return dto;
    }

    private ComprobanteSunatAceptadoResponse mapearAceptadoSunat(ComprobanteVenta comp) {
        ComprobanteSunatAceptadoResponse dto = new ComprobanteSunatAceptadoResponse();
        dto.setId(comp.getId());
        dto.setTipo(comp.getTipo() != null ? comp.getTipo().name() : null);
        String numero = comp.getNumero();
        if ((numero == null || numero.isBlank()) && comp.getSerie() != null && comp.getCorrelativo() != null) {
            numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        dto.setNumero(numero);
        dto.setReceptorNombre(comp.getReceptorNombre());
        dto.setReceptorNumDoc(comp.getReceptorNumDoc());
        LocalDateTime fecha = comp.getFechaRespuestaSunat();
        if (fecha == null) {
            fecha = comp.getFechaEmisionReal();
        }
        if (fecha == null) {
            fecha = comp.getFechaEmision();
        }
        dto.setFechaRespuestaSunat(fecha);
        dto.setTotal(comp.getTotal());
        dto.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
        return dto;
    }

    private ComprobanteSunatBajaResponse mapearBajaSunat(ComprobanteVenta comp) {
        ComprobanteSunatBajaResponse dto = new ComprobanteSunatBajaResponse();
        dto.setId(comp.getId());
        dto.setTipo(comp.getTipo() != null ? comp.getTipo().name() : null);
        String numero = comp.getNumero();
        if ((numero == null || numero.isBlank()) && comp.getSerie() != null && comp.getCorrelativo() != null) {
            numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        dto.setNumero(numero);
        dto.setReceptorNombre(comp.getReceptorNombre());
        dto.setReceptorNumDoc(comp.getReceptorNumDoc());
        LocalDateTime fecha = comp.getFechaRespuestaBaja();
        if (fecha == null) {
            fecha = comp.getFechaEnvioBaja();
        }
        if (fecha == null) {
            fecha = comp.getFechaEmisionReal();
        }
        if (fecha == null) {
            fecha = comp.getFechaEmision();
        }
        dto.setFechaRespuestaBaja(fecha);
        dto.setTotal(comp.getTotal());
        dto.setSunatBajaEstado(comp.getSunatBajaEstado() != null ? comp.getSunatBajaEstado().name() : null);
        return dto;
    }

    private Sort resolverOrdenEstado(EstadoComprobanteVenta estado) {
        if (estado == EstadoComprobanteVenta.EMITIDA) {
            return Sort.by(Sort.Order.desc("fechaEmisionReal"), Sort.Order.desc("fechaEmision"), Sort.Order.desc("id"));
        }
        if (estado == EstadoComprobanteVenta.ANULADO_POR_BAJA || estado == EstadoComprobanteVenta.ANULADO_POR_NC) {
            return Sort.by(Sort.Order.desc("fechaAnulacion"), Sort.Order.desc("id"));
        }
        return Sort.by(Sort.Order.desc("fechaBorrador"), Sort.Order.desc("id"));
    }

    private Sort resolverOrdenListado(EstadoComprobanteVenta estado) {
        return Sort.by(
                Sort.Order.desc("fechaBorrador"),
                Sort.Order.desc("id")
        );
    }

    private Expression<LocalDateTime> resolveFechaReferencia(CriteriaBuilder cb,
            javax.persistence.criteria.Root<ComprobanteVenta> root,
            EstadoComprobanteVenta estado) {
        if (estado == EstadoComprobanteVenta.EMITIDA) {
            return cb.coalesce(root.get("fechaEmisionReal"), root.get("fechaEmision"));
        }
        if (estado == EstadoComprobanteVenta.ANULADO_POR_BAJA || estado == EstadoComprobanteVenta.ANULADO_POR_NC) {
            return root.get("fechaAnulacion");
        }
        if (estado == EstadoComprobanteVenta.BORRADOR) {
            return root.get("fechaBorrador");
        }
        Expression<LocalDateTime> coalesce = cb.coalesce(root.get("fechaEmisionReal"), root.get("fechaEmision"));
        coalesce = cb.coalesce(coalesce, root.get("fechaBorrador"));
        return cb.coalesce(coalesce, root.get("fechaAnulacion"));
    }

    private NumeroDocumento obtenerNumeroEmision(TipoComprobanteVenta tipo) {
        TipoSerie tipoSerie = tipo == TipoComprobanteVenta.FACTURA ? TipoSerie.FACTURA : TipoSerie.BOLETA;
        try {
            return seriesService.siguienteActivo(tipoSerie);
        } catch (IllegalArgumentException ex) {
            String etiqueta = tipo == TipoComprobanteVenta.FACTURA ? "FACTURA" : "BOLETA";
            throw new ValidationException(Map.of("serie", "No hay serie activa para " + etiqueta));
        }
    }

    private TipoPrecioProducto resolverPrecioTipo(String valor) {
        if (valor == null || valor.isBlank()) {
            return TipoPrecioProducto.UNITARIO;
        }
        try {
            return TipoPrecioProducto.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return TipoPrecioProducto.UNITARIO;
        }
    }

    private TotalesDetalle calcularTotalesDetalle(List<ComprobanteVentaDetalle> detalles) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal totalBruto = BigDecimal.ZERO;
        ComprobanteVentaDetalle ultimo = null;

        for (ComprobanteVentaDetalle det : detalles) {
            IgvInfo igvInfo = resolveIgvInfo(det);
            BigDecimal precioUnitario = det.getPrecioUnitario();
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            if (igvInfo.gravado) {
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioUnitario, cantidad, IgvCalculator.DEFAULT_RATE);
                BigDecimal subtotalItem = calc.getBaseLinea();
                BigDecimal igvItem = calc.getIgvLinea();
                BigDecimal totalItem = calc.getTotalLinea();
                det.setSubtotalItem(subtotalItem);
                det.setIgvItem(igvItem);
                det.setTotalItem(totalItem);
                det.setIgvPorcentaje(igvInfo.porcentaje);
                det.setPrecioIncluyeIgv(Boolean.TRUE);
                det.setTotal(totalItem);

                trace100("CV_CALC_SERVICE", det.getComprobanteVenta(), det.getProducto(), cantidad, precioUnitario,
                        subtotalItem, igvItem, totalItem);
                assertTotals("CV_CALC_SERVICE", det.getProducto(), cantidad, precioUnitario, subtotalItem, igvItem, totalItem);

                log.debug("[CV_CALC] prodId={} qty={} unitConIgv={} unitSinIgv={} baseLinea={} igvLinea={} totalLinea={}",
                        det.getProducto() != null ? det.getProducto().getId() : null,
                        cantidad,
                        IgvCalculator.toPlain(precioUnitario),
                        IgvCalculator.toPlain(calc.getUnitSinIgv()),
                        IgvCalculator.toPlain(subtotalItem),
                        IgvCalculator.toPlain(igvItem),
                        IgvCalculator.toPlain(totalItem));
                BigDecimal diff = subtotalItem.add(igvItem).subtract(totalItem).abs();
                if (diff.compareTo(new BigDecimal("0.01")) > 0) {
                    log.warn("[CV_CALC_DIFF] prodId={} diff={} subtotal={} igv={} total={}",
                            det.getProducto() != null ? det.getProducto().getId() : null,
                            IgvCalculator.toPlain(diff),
                            IgvCalculator.toPlain(subtotalItem),
                            IgvCalculator.toPlain(igvItem),
                            IgvCalculator.toPlain(totalItem));
                }
            } else {
                BigDecimal totalItem = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
                BigDecimal subtotalItem = totalItem;
                BigDecimal igvItem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                det.setSubtotalItem(subtotalItem);
                det.setIgvItem(igvItem);
                det.setTotalItem(totalItem);
                det.setIgvPorcentaje(igvInfo.porcentaje);
                det.setPrecioIncluyeIgv(Boolean.TRUE);
                det.setTotal(totalItem);

                trace100("CV_CALC_SERVICE", det.getComprobanteVenta(), det.getProducto(), cantidad, precioUnitario,
                        subtotalItem, igvItem, totalItem);
                assertTotals("CV_CALC_SERVICE", det.getProducto(), cantidad, precioUnitario, subtotalItem, igvItem, totalItem);

                subtotal = subtotal.add(subtotalItem);
                igv = igv.add(igvItem);
                total = total.add(totalItem);
                totalBruto = totalBruto.add(totalItem);
                ultimo = det;
                continue;
            }

            subtotal = subtotal.add(det.getSubtotalItem());
            igv = igv.add(det.getIgvItem());
            total = total.add(det.getTotalItem());
            totalBruto = totalBruto.add(det.getTotalItem());
            ultimo = det;
        }

        BigDecimal diff = totalBruto.subtract(total).setScale(2, RoundingMode.HALF_UP);
        BigDecimal aplicado = aplicarAjusteUltimoItem(ultimo, diff);
        if (aplicado.signum() != 0) {
            igv = igv.add(aplicado);
            total = total.add(aplicado);
        }

        return new TotalesDetalle(subtotal, igv, total);
    }

    private TotalesDetalle calcularTotalesDetalleConAjuste(List<ComprobanteVentaDetalle> detalles, NotaPedido nota) {
        if (detalles == null || detalles.isEmpty()) {
            return new TotalesDetalle(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal ajusteSubtotal = resolveAjusteSubtotal(detalles, nota);
        if (ajusteSubtotal.signum() == 0) {
            return calcularTotalesDetalle(detalles);
        }
        List<ItemAjuste> items = new ArrayList<>();
        BigDecimal subtotalBase = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            IgvInfo igvInfo = resolveIgvInfo(det);
            BigDecimal precioUnitario = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal totalItem;
            BigDecimal subtotalBruto;
            if (igvInfo.gravado) {
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioUnitario, cantidad, IgvCalculator.DEFAULT_RATE);
                subtotalBruto = calc.getBaseLinea();
                totalItem = calc.getTotalLinea();
            } else {
                totalItem = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
                subtotalBruto = totalItem;
            }
            items.add(new ItemAjuste(det, igvInfo, subtotalBruto));
            subtotalBase = subtotalBase.add(subtotalBruto);
        }
        if (subtotalBase.signum() == 0) {
            return calcularTotalesDetalle(detalles);
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal ajusteAcumulado = BigDecimal.ZERO;
        ItemAjuste ultimo = null;

        for (int i = 0; i < items.size(); i++) {
            ItemAjuste item = items.get(i);
            BigDecimal ajusteItem;
            if (i == items.size() - 1) {
                ajusteItem = ajusteSubtotal.subtract(ajusteAcumulado);
            } else {
                ajusteItem = ajusteSubtotal.multiply(item.subtotalBase)
                        .divide(subtotalBase, 6, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP);
                ajusteAcumulado = ajusteAcumulado.add(ajusteItem);
            }
            BigDecimal subtotalItem = item.subtotalBase.add(ajusteItem).setScale(2, RoundingMode.HALF_UP);
            if (subtotalItem.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("El subtotal ajustado no puede ser negativo para un item");
            }
            BigDecimal igvItem = item.igvInfo.gravado
                    ? subtotalItem.multiply(IgvCalculator.DEFAULT_RATE).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal totalItem = subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);

            item.det.setSubtotalItem(subtotalItem);
            item.det.setIgvItem(igvItem);
            item.det.setTotalItem(totalItem);
            item.det.setIgvPorcentaje(item.igvInfo.porcentaje);
            item.det.setPrecioIncluyeIgv(Boolean.TRUE);
            item.det.setTotal(totalItem);

            trace100("CV_CALC_AJUSTE", item.det.getComprobanteVenta(), item.det.getProducto(),
                    item.det.getCantidad(), item.det.getPrecioUnitario(), subtotalItem, igvItem, totalItem);
            assertTotals("CV_CALC_AJUSTE", item.det.getProducto(), item.det.getCantidad(),
                    item.det.getPrecioUnitario(), subtotalItem, igvItem, totalItem);

            subtotal = subtotal.add(subtotalItem);
            igv = igv.add(igvItem);
            total = total.add(totalItem);
            ultimo = item;
        }

        BigDecimal targetSubtotal = resolveTargetSubtotal(nota, subtotalBase, ajusteSubtotal);
        BigDecimal residual = targetSubtotal.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        if (ultimo != null && residual.signum() != 0) {
            BigDecimal base = ultimo.det.getSubtotalItem() != null ? ultimo.det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal ajustado = base.add(residual).setScale(2, RoundingMode.HALF_UP);
            if (ajustado.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("El subtotal ajustado no puede ser negativo para el ultimo item");
            }
            ultimo.det.setSubtotalItem(ajustado);
            BigDecimal igvItem = ultimo.igvInfo.gravado
                    ? ajustado.multiply(IgvCalculator.DEFAULT_RATE).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal totalItem = ajustado.add(igvItem).setScale(2, RoundingMode.HALF_UP);
            ultimo.det.setIgvItem(igvItem);
            ultimo.det.setTotalItem(totalItem);
            ultimo.det.setTotal(totalItem);
        }

        subtotal = BigDecimal.ZERO;
        igv = BigDecimal.ZERO;
        total = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal subtotalItem = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal igvItem = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
            BigDecimal totalItem = subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
            det.setTotalItem(totalItem);
            det.setTotal(totalItem);
            subtotal = subtotal.add(subtotalItem);
            igv = igv.add(igvItem);
            total = total.add(totalItem);
        }

        return new TotalesDetalle(subtotal, igv, total);
    }

    private static final class ItemAjuste {
        private final ComprobanteVentaDetalle det;
        private final IgvInfo igvInfo;
        private final BigDecimal subtotalBase;

        private ItemAjuste(ComprobanteVentaDetalle det, IgvInfo igvInfo, BigDecimal subtotalBase) {
            this.det = det;
            this.igvInfo = igvInfo;
            this.subtotalBase = subtotalBase;
        }
    }

    private BigDecimal aplicarAjusteUltimoItem(ComprobanteVentaDetalle ultimo, BigDecimal diff) {
        if (ultimo == null || diff == null) {
            return BigDecimal.ZERO;
        }
        if (diff.abs().compareTo(new BigDecimal("0.00")) <= 0
                || diff.abs().compareTo(new BigDecimal("0.02")) > 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal igvBase = ultimo.getIgvItem() != null ? ultimo.getIgvItem() : BigDecimal.ZERO;
        BigDecimal igvAjustado = igvBase.add(diff);
        if (igvAjustado.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        ultimo.setIgvItem(igvAjustado);
        BigDecimal totalBase = ultimo.getTotalItem() != null ? ultimo.getTotalItem() : BigDecimal.ZERO;
        BigDecimal totalItemAjustado = totalBase.add(diff).setScale(2, RoundingMode.HALF_UP);
        ultimo.setTotalItem(totalItemAjustado);
        ultimo.setTotal(totalItemAjustado);
        log.warn("[TRACE_RESIDUAL] stage=CV_APLICAR_RESIDUAL prodId={} diff={} igv_before={} igv_after={} total_before={} total_after={}",
                ultimo.getProducto() != null ? ultimo.getProducto().getId() : null,
                fmt(diff),
                fmt(igvBase),
                fmt(igvAjustado),
                fmt(totalBase),
                fmt(totalItemAjustado));
        return diff;
    }

    private boolean isTrace100(BigDecimal unitConIgv, Integer qty) {
        if (unitConIgv == null || qty == null) {
            return false;
        }
        if (qty != 1) {
            return false;
        }
        return unitConIgv.setScale(2, RoundingMode.HALF_UP).compareTo(TRACE_UNIT_100) == 0;
    }

    private String fmt(BigDecimal value) {
        return IgvCalculator.toPlainScale(value);
    }

    private void trace100(String stage,
            ComprobanteVenta comprobante,
            Producto producto,
            Integer qty,
            BigDecimal unit,
            BigDecimal subtotalItem,
            BigDecimal igvItem,
            BigDecimal totalItem) {
        if (!isTrace100(unit, qty)) {
            return;
        }
        BigDecimal subtotal = subtotalItem != null ? subtotalItem : BigDecimal.ZERO;
        BigDecimal igv = igvItem != null ? igvItem : BigDecimal.ZERO;
        BigDecimal sum = subtotal.add(igv).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = totalItem != null ? totalItem.setScale(2, RoundingMode.HALF_UP) : null;
        BigDecimal diff = total != null ? sum.subtract(total).setScale(2, RoundingMode.HALF_UP) : null;
        log.info("[TRACE_100] stage={} cvId={} prodId={} qty={} unit={} subtotalItem={} igvItem={} totalItem={} sum={} diff={}",
                stage,
                comprobante != null ? comprobante.getId() : null,
                producto != null ? producto.getId() : null,
                qty,
                fmt(unit),
                fmt(subtotalItem),
                fmt(igvItem),
                fmt(totalItem),
                fmt(sum),
                fmt(diff));
    }

    private void assertTotals(String stage,
            Producto producto,
            Integer qty,
            BigDecimal unitConIgv,
            BigDecimal subtotalItem,
            BigDecimal igvItem,
            BigDecimal totalItem) {
        if (subtotalItem == null || igvItem == null || totalItem == null) {
            throw new IllegalStateException("[TRACE_100_ASSERT] stage=" + stage
                    + " prodId=" + (producto != null ? producto.getId() : null)
                    + " qty=" + qty
                    + " unit=" + fmt(unitConIgv)
                    + " subtotalItem=" + fmt(subtotalItem)
                    + " igvItem=" + fmt(igvItem)
                    + " totalItem=" + fmt(totalItem)
                    + " msg=totales_null");
        }
        BigDecimal sum = subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = totalItem.setScale(2, RoundingMode.HALF_UP);
        if (sum.compareTo(total) != 0) {
            BigDecimal diff = sum.subtract(total).setScale(2, RoundingMode.HALF_UP);
            throw new IllegalStateException("[TRACE_100_ASSERT] stage=" + stage
                    + " prodId=" + (producto != null ? producto.getId() : null)
                    + " qty=" + qty
                    + " unit=" + fmt(unitConIgv)
                    + " subtotalItem=" + fmt(subtotalItem)
                    + " igvItem=" + fmt(igvItem)
                    + " totalItem=" + fmt(totalItem)
                    + " sum=" + fmt(sum)
                    + " diff=" + fmt(diff));
        }
        if (isTrace100(unitConIgv, qty) && total.compareTo(TRACE_UNIT_100) != 0) {
            throw new IllegalStateException("[TRACE_100_ASSERT] stage=" + stage
                    + " prodId=" + (producto != null ? producto.getId() : null)
                    + " qty=" + qty
                    + " unit=" + fmt(unitConIgv)
                    + " totalItem=" + fmt(totalItem)
                    + " msg=total_must_be_100");
        }
    }

    private BigDecimal resolveIgvPorcentaje() {
        return IgvCalculator.DEFAULT_RATE
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private IgvInfo resolveIgvInfo(ComprobanteVentaDetalle det) {
        Producto producto = det.getProducto();
        boolean afecto = true;
        TipoIgv tipo = TipoIgv.GRAVADO;
        if (producto != null) {
            if (producto.getAfectoIgv() != null) {
                afecto = producto.getAfectoIgv();
            }
            if (producto.getTipoIgv() != null) {
                tipo = producto.getTipoIgv();
            }
        }
        boolean gravado = afecto && tipo == TipoIgv.GRAVADO;
        BigDecimal porcentaje = gravado ? resolveIgvPorcentaje() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return new IgvInfo(gravado, porcentaje);
    }

    private BigDecimal resolveAjusteSubtotal(List<ComprobanteVentaDetalle> detalles, NotaPedido nota) {
        if (nota == null || detalles == null || detalles.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal subtotalBase = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            IgvInfo igvInfo = resolveIgvInfo(det);
            BigDecimal precioUnitario = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal base;
            if (igvInfo.gravado) {
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioUnitario, cantidad, IgvCalculator.DEFAULT_RATE);
                base = calc.getBaseLinea();
            } else {
                BigDecimal totalItem = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
                base = totalItem;
            }
            subtotalBase = subtotalBase.add(base);
        }
        if (subtotalBase.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (nota.getSubtotal() != null) {
            return nota.getSubtotal().subtract(subtotalBase).setScale(2, RoundingMode.HALF_UP);
        }
        if (nota.getAjusteForma() != null && nota.getAjusteValor() != null) {
            BigDecimal valor = nota.getAjusteValor();
            BigDecimal monto;
            if (nota.getAjusteForma() == FormaAjuste.PORCENTAJE) {
                monto = subtotalBase.multiply(valor).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            } else {
                monto = valor;
            }
            monto = monto.setScale(2, RoundingMode.HALF_UP);
            if (nota.getAjusteTipo() == TipoAjusteNotaPedido.DESCUENTO) {
                return monto.negate();
            }
            return monto;
        }
        if (nota.getAjusteMonto() != null) {
            return nota.getAjusteMonto().setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal resolveTargetSubtotal(NotaPedido nota, BigDecimal subtotalBase, BigDecimal ajusteSubtotal) {
        if (nota != null && nota.getSubtotal() != null) {
            return nota.getSubtotal().setScale(2, RoundingMode.HALF_UP);
        }
        return subtotalBase.add(ajusteSubtotal).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveUnitarioConIgv(BigDecimal subtotalItem, Integer cantidad, boolean gravado) {
        if (subtotalItem == null || cantidad == null || cantidad <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (gravado) {
            return IgvCalculator.unitConIgvFromBase(subtotalItem, cantidad, IgvCalculator.DEFAULT_RATE);
        }
        return subtotalItem.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static final class IgvInfo {
        private final boolean gravado;
        private final BigDecimal porcentaje;

        private IgvInfo(boolean gravado, BigDecimal porcentaje) {
            this.gravado = gravado;
            this.porcentaje = porcentaje;
        }
    }

    private static final class TotalesDetalle {
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;

        private TotalesDetalle(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
        }
    }

    private BigDecimal obtenerPrecioBaseProducto(Producto producto) {
        return producto != null ? producto.getPrecioUnitario() : null;
    }

    private void validarPrecioOferta(Cliente cliente, TipoPrecioProducto tipo) {
        return;
    }

    private void validarCabeceraBorrador(FormaPagoComprobante formaPago, TipoPagoComprobante tipoPago,
                                         LocalDate fechaVencimiento, Integer cuotas, Integer frecuenciaDias) {
        if (formaPago == null) {
            throw new IllegalArgumentException("La forma de pago es obligatoria");
        }
        if (tipoPago == null) {
            throw new IllegalArgumentException("El tipo de pago es obligatorio");
        }
        if (formaPago == FormaPagoComprobante.CREDITO) {
            if (!TipoPagoComprobante.esAbonos(tipoPago)) {
                throw new IllegalArgumentException("El tipo de pago para crédito debe ser LETRAS o ABONOS");
            }
            if (fechaVencimiento == null) {
                throw new IllegalArgumentException("La fecha de vencimiento es obligatoria para crédito");
            }
            if (TipoPagoComprobante.esAbonos(tipoPago)) {
                if (cuotas == null || cuotas < 1) {
                    throw new IllegalArgumentException("El número de letras/abonos debe ser mayor a cero");
                }
                if (frecuenciaDias == null || frecuenciaDias < 1) {
                    throw new IllegalArgumentException("La frecuencia en días debe ser mayor a cero");
                }
            }
        } else if (TipoPagoComprobante.esAbonos(tipoPago)) {
            throw new IllegalArgumentException("Las letras/abonos requieren forma de pago crédito");
        }
    }

    private boolean matchTexto(ComprobanteVenta comp, String term) {
        if (term == null || term.isBlank()) {
            return true;
        }
        String normalized = term.toLowerCase(Locale.ROOT);
        String numero = comp.getNumero();
        if ((numero == null || numero.isBlank()) && comp.getSerie() != null && comp.getCorrelativo() != null) {
            numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        String clienteNombre = buildNombreCliente(comp.getCliente());
        String clienteDoc = obtenerDocumentoCliente(comp.getCliente());
        String receptorDoc = comp.getReceptorNumDoc();
        String receptorNombre = comp.getReceptorNombre();
        return contiene(numero, normalized)
                || contiene(clienteNombre, normalized)
                || contiene(clienteDoc, normalized)
                || contiene(receptorDoc, normalized)
                || contiene(receptorNombre, normalized);
    }

    private boolean contiene(String valor, String term) {
        if (valor == null || term == null || term.isBlank()) {
            return false;
        }
        return valor.toLowerCase(Locale.ROOT).contains(term);
    }

    private String buildNombreCliente(Cliente cliente) {
        if (cliente == null) return null;
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder sb = new StringBuilder();
        if (cliente.getNombres() != null && !cliente.getNombres().isBlank()) sb.append(cliente.getNombres()).append(" ");
        if (cliente.getApellidoPaterno() != null && !cliente.getApellidoPaterno().isBlank()) sb.append(cliente.getApellidoPaterno()).append(" ");
        if (cliente.getApellidoMaterno() != null && !cliente.getApellidoMaterno().isBlank()) sb.append(cliente.getApellidoMaterno());
        String nombre = sb.toString().trim();
        return nombre.isEmpty() ? cliente.getNumeroDocumento() : nombre;
    }

    private String obtenerTipoDocumentoCliente(Cliente cliente) {
        if (cliente == null || cliente.getTipoDocumento() == null) {
            return null;
        }
        String codigo = cliente.getTipoDocumento().getCodigo();
        if (codigo != null && !codigo.isBlank()) {
            return codigo;
        }
        String nombre = cliente.getTipoDocumento().getNombre();
        return (nombre != null && !nombre.isBlank()) ? nombre : null;
    }

    private String obtenerDocumentoCliente(Cliente cliente) {
        if (cliente == null) return null;
        if (cliente.getRuc() != null && !cliente.getRuc().isBlank()) {
            return cliente.getRuc();
        }
        return cliente.getNumeroDocumento();
    }

    private String buildNombreFuncionario(Funcionario funcionario) {
        if (funcionario == null) return null;
        StringBuilder sb = new StringBuilder();
        if (funcionario.getApellidoPaterno() != null && !funcionario.getApellidoPaterno().isBlank()) {
            sb.append(funcionario.getApellidoPaterno()).append(" ");
        }
        if (funcionario.getApellidoMaterno() != null && !funcionario.getApellidoMaterno().isBlank()) {
            sb.append(funcionario.getApellidoMaterno()).append(" ");
        }
        if (funcionario.getNombres() != null && !funcionario.getNombres().isBlank()) {
            sb.append(funcionario.getNombres());
        }
        return sb.toString().trim();
    }

    private String obtenerUsuarioNombre(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        if (usuario.getPersona() != null && !usuario.getPersona().isBlank()) {
            return usuario.getPersona();
        }
        return usuario.getUsuario();
    }

    private void validarPrecioDisponible(Producto producto, TipoPrecioProducto tipo) {
        return;
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails) {
            Usuario usuario = ((CustomUserDetails) principal).getUsuario();
            if (usuario != null && usuario.getId() != null) {
                return usuarioRepository.findById(usuario.getId()).orElse(usuario);
            }
            return usuario;
        }
        return null;
    }

    private Usuario crearReferenciaUsuario(Long id) {
        if (id == null) return null;
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private Funcionario resolverFuncionario(ComprobanteVenta comp) {
        if (comp == null) {
            return null;
        }
        return comp.getFuncionario();
    }

    private Funcionario resolverFuncionario(NotaPedido notaPedido) {
        if (notaPedido == null) {
            return null;
        }
        return notaPedido.getVendedor();
    }

    private Funcionario validarFuncionarioRequerido(Funcionario funcionario) {
        if (funcionario == null) {
            throw new ValidationException(Map.of("funcionario_id", "funcionario_id requerido"));
        }
        return funcionario;
    }

    private void asignarFuncionario(ComprobanteVenta comp, Funcionario funcionario) {
        if (comp == null || funcionario == null) {
            return;
        }
        comp.setFuncionario(funcionario);
    }

}
