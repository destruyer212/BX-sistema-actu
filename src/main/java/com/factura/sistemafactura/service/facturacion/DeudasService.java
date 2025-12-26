package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.deudas.ClienteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaItemResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResumenResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResumenResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.GenerarDeudaRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.ComprobantePagoDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.ComprobantePagoResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoAplicacionRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoEvidenciaRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoEvidenciaResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteCuota;
import com.factura.sistemafactura.entity.facturacion.ComprobantePago;
import com.factura.sistemafactura.entity.facturacion.ComprobantePagoDetalle;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteCuotaRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobantePagoDetalleRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobantePagoRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class DeudasService {

    private static final Logger log = LoggerFactory.getLogger(DeudasService.class);
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal TOLERANCIA = new BigDecimal("0.01");
    private static final int MAX_EVIDENCIAS = 5;
    private static final String ESTADO_PENDIENTE_DEUDA = "PENDIENTE_DEUDA";

    private final ComprobanteCuotaRepository comprobanteCuotaRepository;
    private final ComprobantePagoRepository comprobantePagoRepository;
    private final ComprobantePagoDetalleRepository comprobantePagoDetalleRepository;
    private final ClienteRepository clienteRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public DeudasService(ComprobanteCuotaRepository comprobanteCuotaRepository,
            ComprobantePagoRepository comprobantePagoRepository,
            ComprobantePagoDetalleRepository comprobantePagoDetalleRepository,
            ClienteRepository clienteRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            UsuarioRepository usuarioRepository,
            ObjectMapper objectMapper) {
        this.comprobanteCuotaRepository = comprobanteCuotaRepository;
        this.comprobantePagoRepository = comprobantePagoRepository;
        this.comprobantePagoDetalleRepository = comprobantePagoDetalleRepository;
        this.clienteRepository = clienteRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<ClienteDeudaResponse> listarClientesConDeuda() {
        List<ComprobanteCuota> cuotas = comprobanteCuotaRepository
                .findConSaldoByFormaPago(FormaPagoComprobante.CREDITO, EstadoComprobanteCuota.ANULADA);
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        List<ComprobanteCuota> cuotasActualizadas = actualizarEstados(cuotas, hoy, hoy, null);

        Map<Long, ClienteDeudaResponse> acumulado = new LinkedHashMap<>();
        for (ComprobanteCuota cuota : cuotasActualizadas) {
            if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA
                    || cuota.getEstado() == EstadoComprobanteCuota.PAGADA) {
                continue;
            }
            ComprobanteVenta comprobante = cuota.getComprobante();
            if (!esComprobanteCreditoActivo(comprobante)) {
                continue;
            }
            BigDecimal saldo = calcularSaldo(cuota.getMonto(), cuota.getMontoPagado());
            if (saldo.compareTo(ZERO) <= 0) {
                continue;
            }
            Cliente cliente = comprobante != null ? comprobante.getCliente() : null;
            if (cliente == null || cliente.getId() == null) {
                continue;
            }
            ClienteDeudaResponse item = acumulado.computeIfAbsent(cliente.getId(),
                    id -> crearClienteDeudaResponse(cliente));
            item.setTotalDeudaPendiente(item.getTotalDeudaPendiente().add(saldo));
            if (cuota.getEstado() == EstadoComprobanteCuota.VENCIDA) {
                item.setCantCuotasVencidas(item.getCantCuotasVencidas() + 1);
            } else {
                item.setCantCuotasPendientes(item.getCantCuotasPendientes() + 1);
            }
            LocalDate fechaVencimiento = cuota.getFechaVencimiento();
            if (fechaVencimiento != null) {
                if (item.getUltimoVencimiento() == null || fechaVencimiento.isAfter(item.getUltimoVencimiento())) {
                    item.setUltimoVencimiento(fechaVencimiento);
                }
                if (!fechaVencimiento.isBefore(hoy)
                        && (item.getProximoVencimiento() == null || fechaVencimiento.isBefore(item.getProximoVencimiento()))) {
                    item.setProximoVencimiento(fechaVencimiento);
                }
            }
        }

        List<ComprobanteVenta> comprobantesCredito = comprobanteVentaRepository
                .findByFormaPagoAndEstadoAndSunatEstado(FormaPagoComprobante.CREDITO,
                        EstadoComprobanteVenta.EMITIDA,
                        SunatEstado.ACEPTADA);
        for (ComprobanteVenta comprobante : comprobantesCredito) {
            Cliente cliente = comprobante != null ? comprobante.getCliente() : null;
            if (cliente == null || cliente.getId() == null) {
                continue;
            }
            if (!esComprobanteCreditoActivo(comprobante)) {
                continue;
            }
            acumulado.computeIfAbsent(cliente.getId(), id -> crearClienteDeudaResponse(cliente));
        }

        List<ClienteDeudaResponse> respuesta = new ArrayList<>(acumulado.values());
        respuesta.forEach(item -> item.setTotalDeudaPendiente(normalizar(item.getTotalDeudaPendiente())));
        return respuesta;
    }

    @Transactional
    public List<ComprobanteDeudaResponse> listarComprobantesCliente(Long clienteId) {
        if (clienteId == null) {
            throw new IllegalArgumentException("Cliente invalido");
        }
        if (!clienteRepository.existsById(clienteId)) {
            throw new IllegalArgumentException("Cliente no encontrado");
        }
        Map<Long, ComprobanteDeudaAcumulado> acumulado = new HashMap<>();
        List<ComprobanteVenta> comprobantesCredito = comprobanteVentaRepository
                .findByClienteIdAndFormaPagoAndEstadoAndSunatEstado(clienteId,
                        FormaPagoComprobante.CREDITO,
                        EstadoComprobanteVenta.EMITIDA,
                        SunatEstado.ACEPTADA);
        for (ComprobanteVenta comprobante : comprobantesCredito) {
            if (!esComprobanteCreditoActivo(comprobante)) {
                continue;
            }
            ComprobanteDeudaAcumulado item = acumulado.computeIfAbsent(comprobante.getId(), id -> {
                ComprobanteDeudaAcumulado acc = new ComprobanteDeudaAcumulado();
                acc.comprobante = comprobante;
                acc.sinCuotas = true;
                return acc;
            });
            item.sinCuotas = true;
        }

        List<ComprobanteCuota> cuotas = comprobanteCuotaRepository
                .findByComprobanteClienteIdAndComprobanteFormaPago(clienteId, FormaPagoComprobante.CREDITO);
        if (cuotas.isEmpty()) {
            if (acumulado.isEmpty()) {
                return List.of();
            }
            return acumulado.values().stream()
                    .map(this::mapearComprobanteDeuda)
                    .sorted(Comparator.comparing(ComprobanteDeudaResponse::getFechaEmisionReal,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .collect(Collectors.toList());
        }
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        List<ComprobanteCuota> cuotasActualizadas = actualizarEstados(cuotas, hoy, hoy, null);
        for (ComprobanteCuota cuota : cuotasActualizadas) {
            ComprobanteVenta comprobante = cuota.getComprobante();
            if (comprobante == null || comprobante.getId() == null) {
                continue;
            }
            if (!esComprobanteCreditoActivo(comprobante)) {
                continue;
            }
            ComprobanteDeudaAcumulado item = acumulado.computeIfAbsent(comprobante.getId(), id -> {
                ComprobanteDeudaAcumulado acc = new ComprobanteDeudaAcumulado();
                acc.comprobante = comprobante;
                acc.sinCuotas = false;
                return acc;
            });
            item.sinCuotas = false;
            if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
                continue;
            }
            BigDecimal saldo = calcularSaldo(cuota.getMonto(), cuota.getMontoPagado());
            item.saldo = item.saldo.add(saldo);
            item.totalPagado = item.totalPagado.add(normalizar(cuota.getMontoPagado()));
            if (cuota.getEstado() == EstadoComprobanteCuota.VENCIDA) {
                item.tieneVencidas = true;
            }
        }

        return acumulado.values().stream()
                .map(this::mapearComprobanteDeuda)
                .sorted(Comparator.comparing(ComprobanteDeudaResponse::getFechaEmisionReal,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Transactional
    public ComprobanteCuotasResponse obtenerCuotasComprobante(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Comprobante invalido");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (!esComprobanteCreditoActivo(comprobante)) {
            throw new IllegalArgumentException("Comprobante no habilitado para cuotas");
        }
        List<ComprobanteCuota> cuotas = comprobanteCuotaRepository
                .findByComprobanteIdOrderByNroCuotaAsc(comprobanteId);
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        List<ComprobanteCuota> cuotasActualizadas = actualizarEstados(cuotas, hoy, hoy, null);

        List<ComprobanteCuotaItemResponse> items = cuotasActualizadas.stream()
                .map(this::mapearCuota)
                .collect(Collectors.toList());

        ComprobanteCuotasResumenResponse resumen = cuotasActualizadas.isEmpty()
                ? construirResumenSinCuotas(comprobante)
                : construirResumen(cuotasActualizadas);
        ComprobanteCuotasResponse response = new ComprobanteCuotasResponse();
        response.setComprobanteId(comprobanteId);
        response.setCuotas(items);
        response.setResumen(resumen);
        return response;
    }

    @Transactional(readOnly = true)
    public ComprobanteDeudaResumenResponse obtenerResumenDeuda(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Comprobante invalido");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (!esComprobanteCreditoActivo(comprobante)) {
            throw new IllegalArgumentException("Comprobante no habilitado para deuda");
        }
        boolean tieneDeuda = comprobanteCuotaRepository.existsByComprobanteId(comprobanteId);
        BigDecimal total = normalizar(comprobante.getTotal());
        BigDecimal subtotal = normalizar(comprobante.getSubtotal());
        BigDecimal igv = normalizar(comprobante.getIgv());
        BigDecimal saldo = total;
        if (tieneDeuda) {
            List<ComprobanteCuota> cuotas = comprobanteCuotaRepository
                    .findByComprobanteIdOrderByNroCuotaAsc(comprobanteId);
            BigDecimal totalPagado = BigDecimal.ZERO;
            for (ComprobanteCuota cuota : cuotas) {
                if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
                    continue;
                }
                totalPagado = totalPagado.add(normalizar(cuota.getMontoPagado()));
            }
            saldo = calcularSaldo(total, totalPagado);
        }

        ComprobanteDeudaResumenResponse response = new ComprobanteDeudaResumenResponse();
        response.setId(comprobante.getId());
        response.setNumero(comprobante.getNumero());
        response.setFechaEmision(comprobante.getFechaEmisionReal() != null
                ? comprobante.getFechaEmisionReal()
                : comprobante.getFechaEmision());
        response.setSubtotal(subtotal);
        response.setIgv(igv);
        response.setTotal(total);
        response.setSaldo(saldo);
        response.setTieneDeudaGenerada(tieneDeuda);
        return response;
    }

    @Transactional
    public ComprobanteCuotasResponse generarDeuda(Long comprobanteId, GenerarDeudaRequest request) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Comprobante invalido");
        }
        validarGenerarDeuda(request);
        ComprobanteVenta comprobante = comprobanteVentaRepository.findByIdForUpdate(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (!esComprobanteCreditoActivo(comprobante)) {
            throw new IllegalArgumentException("Comprobante no habilitado para cuotas");
        }
        if (comprobanteCuotaRepository.existsByComprobanteId(comprobanteId)) {
            log.info("[DEUDA_BLOQUEADA_EXISTE] comprobanteId={}", comprobanteId);
            throw new ConflictException("La deuda ya fue generada para este comprobante");
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        Usuario usuarioRef = crearReferenciaUsuario(usuario.getId());

        TipoPagoComprobante tipoDeuda = resolverTipoDeuda(request.getTipoDeuda());
        if (tipoDeuda != null) {
            comprobante.setTipoPago(tipoDeuda);
        }

        Integer nroCuotas = request.getNroCuotas();
        Integer frecuenciaDias = request.getFrecuenciaDias();
        LocalDate fechaPrimerVencimiento = resolverFechaPrimerVencimiento(comprobante, request.getFechaPrimerVencimiento());
        BigDecimal total = normalizar(comprobante.getTotal());
        BigDecimal montoCuota = request.getMontoCuota() != null ? normalizar(request.getMontoCuota()) : null;

        if (montoCuota != null && montoCuota.compareTo(ZERO) <= 0) {
            throw new ValidationException(Map.of("montoCuota", "El monto por cuota debe ser mayor a cero"));
        }
        if (montoCuota != null && nroCuotas != null && nroCuotas > 1) {
            BigDecimal minimo = montoCuota.multiply(BigDecimal.valueOf(nroCuotas - 1L));
            if (minimo.add(TOLERANCIA).compareTo(total) >= 0) {
                throw new ValidationException(Map.of("montoCuota", "El monto por cuota no es valido"));
            }
        }

        List<ComprobanteCuota> cuotas = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal base = montoCuota == null
                ? total.divide(BigDecimal.valueOf(nroCuotas), 2, RoundingMode.DOWN)
                : montoCuota;
        for (int i = 1; i <= nroCuotas; i++) {
            BigDecimal monto;
            if (montoCuota != null && i < nroCuotas) {
                monto = montoCuota;
            } else if (montoCuota != null) {
                monto = total.subtract(sum);
            } else {
                monto = i == nroCuotas ? total.subtract(sum) : base;
            }
            monto = normalizar(monto);
            if (monto.compareTo(ZERO) <= 0) {
                throw new ValidationException(Map.of("montoCuota", "El monto por cuota no es valido"));
            }
            sum = sum.add(monto);
            LocalDate dueDate = i == 1
                    ? fechaPrimerVencimiento
                    : fechaPrimerVencimiento.plusDays((long) frecuenciaDias * (i - 1));
            ComprobanteCuota cuota = new ComprobanteCuota();
            cuota.setComprobante(comprobante);
            cuota.setNroCuota(i);
            cuota.setFechaVencimiento(dueDate);
            cuota.setMonto(monto);
            cuota.setMontoPagado(ZERO);
            cuota.setEstado(EstadoComprobanteCuota.PENDIENTE);
            cuota.setCreadoPor(usuarioRef);
            cuotas.add(cuota);
        }

        BigDecimal totalCuotas = normalizar(sum);
        if (totalCuotas.subtract(total).abs().compareTo(TOLERANCIA) > 0) {
            throw new ValidationException(Map.of("montoCuota", "La suma de cuotas no cuadra con el total"));
        }
        log.info("[DEUDA_SUM_OK] comprobanteId={} cuotas={} total={} sum={}",
                comprobanteId, nroCuotas, total, totalCuotas);

        comprobante.setCuotas(nroCuotas);
        comprobante.setFrecuenciaDias(frecuenciaDias);
        comprobante.setFechaVencimiento(fechaPrimerVencimiento);

        List<ComprobanteCuota> guardadas;
        try {
            guardadas = comprobanteCuotaRepository.saveAll(cuotas);
        } catch (DataIntegrityViolationException ex) {
            log.warn("[DEUDA_BLOQUEADA_EXISTE] comprobanteId={} error={}", comprobanteId, ex.getMessage());
            throw new ConflictException("La deuda ya fue generada para este comprobante");
        }

        log.info("[DEUDA_GENERAR] comprobanteId={} cuotas={}", comprobanteId, nroCuotas);

        ComprobanteCuotasResponse response = new ComprobanteCuotasResponse();
        response.setComprobanteId(comprobanteId);
        response.setCuotas(guardadas.stream().map(this::mapearCuota).collect(Collectors.toList()));
        response.setResumen(construirResumen(guardadas));
        return response;
    }

    @Transactional(readOnly = true)
    public List<ComprobantePagoResponse> listarPagosComprobante(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Comprobante invalido");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (!esComprobanteCreditoActivo(comprobante)) {
            throw new IllegalArgumentException("Comprobante no habilitado para pagos");
        }
        List<ComprobantePago> pagos = comprobantePagoRepository
                .findByComprobanteIdOrderByFechaPagoDescIdDesc(comprobanteId);
        if (pagos.isEmpty()) {
            return List.of();
        }
        List<Long> pagoIds = pagos.stream().map(ComprobantePago::getId).collect(Collectors.toList());
        List<ComprobantePagoDetalle> detalles = comprobantePagoDetalleRepository.findByPagoIdIn(pagoIds);
        Map<Long, List<ComprobantePagoDetalle>> detallesPorPago = detalles.stream()
                .collect(Collectors.groupingBy(det -> det.getPago().getId()));

        List<ComprobantePagoResponse> respuestas = new ArrayList<>();
        for (ComprobantePago pago : pagos) {
            List<ComprobantePagoDetalle> dets = detallesPorPago.getOrDefault(pago.getId(), List.of());
            respuestas.add(mapearPago(pago, dets));
        }
        return respuestas;
    }

    @Transactional
    public RegistrarPagoResponse registrarPago(RegistrarPagoRequest request) {
        validarRegistrarPago(request);
        String referenciaBanco = request.getReferenciaBanco() != null ? request.getReferenciaBanco().trim() : null;
        request.setReferenciaBanco(referenciaBanco);
        if (referenciaBanco != null && comprobantePagoRepository.existsByReferenciaBanco(referenciaBanco)) {
            throw new ConflictException("Referencia bancaria ya registrada");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(request.getComprobanteId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        Cliente cliente = comprobante.getCliente();
        if (request.getClienteId() != null && cliente != null
                && !Objects.equals(cliente.getId(), request.getClienteId())) {
            throw new IllegalArgumentException("El comprobante no pertenece al cliente");
        }
        if (comprobante.getFormaPago() != FormaPagoComprobante.CREDITO) {
            throw new IllegalArgumentException("El comprobante no es de credito");
        }
        if (!esComprobanteCreditoActivo(comprobante)) {
            throw new IllegalArgumentException("El comprobante no esta activo para cobranza");
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        Usuario usuarioRef = crearReferenciaUsuario(usuario.getId());

        List<PagoAplicacionRequest> detalleAplicaciones = request.getDetalle();
        if (detalleAplicaciones == null || detalleAplicaciones.isEmpty()) {
            detalleAplicaciones = request.getAplicaciones();
        }
        Map<Long, PagoAplicacionRequest> aplicaciones = normalizarAplicaciones(detalleAplicaciones);
        List<ComprobanteCuota> cuotasComprobante = comprobanteCuotaRepository
                .findByComprobanteIdOrderByNroCuotaAscForUpdate(comprobante.getId());
        Map<Long, ComprobanteCuota> cuotasPorId = cuotasComprobante.stream()
                .collect(Collectors.toMap(ComprobanteCuota::getId, cuota -> cuota));
        List<Long> cuotaIds = new ArrayList<>(aplicaciones.keySet());
        if (!cuotasPorId.keySet().containsAll(cuotaIds)) {
            throw new IllegalArgumentException("Una o mas cuotas no existen");
        }

        Integer primeraPendiente = encontrarPrimeraCuotaPendiente(cuotasComprobante);
        if (primeraPendiente != null) {
            for (PagoAplicacionRequest aplicacion : aplicaciones.values()) {
                ComprobanteCuota cuota = cuotasPorId.get(aplicacion.getCuotaId());
                if (cuota == null) {
                    continue;
                }
                Integer nroCuota = cuota.getNroCuota();
                if (nroCuota != null && nroCuota > primeraPendiente) {
                    throw new ConflictException("No puedes pagar la cuota " + nroCuota
                            + " sin haber cancelado la cuota " + primeraPendiente);
                }
            }
        }

        LocalDateTime fechaPago = request.getFechaPago() != null
                ? request.getFechaPago()
                : LocalDateTime.now(ZONA_LIMA);
        LocalDate fechaPagoCuota = fechaPago.toLocalDate();
        BigDecimal totalAplicado = BigDecimal.ZERO;

        for (PagoAplicacionRequest aplicacion : aplicaciones.values()) {
            ComprobanteCuota cuota = cuotasPorId.get(aplicacion.getCuotaId());
            if (cuota.getComprobante() == null
                    || !Objects.equals(cuota.getComprobante().getId(), comprobante.getId())) {
                throw new IllegalArgumentException("La cuota no pertenece al comprobante");
            }
            if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
                throw new IllegalArgumentException("No se puede aplicar pago a cuotas anuladas");
            }
            BigDecimal montoAplicado = normalizar(aplicacion.getMontoAplicado());
            if (montoAplicado.compareTo(ZERO) <= 0) {
                throw new ValidationException(Map.of("monto_aplicado", "El monto aplicado debe ser mayor a cero"));
            }
            BigDecimal saldo = calcularSaldo(cuota.getMonto(), cuota.getMontoPagado());
            if (montoAplicado.compareTo(saldo.add(TOLERANCIA)) > 0) {
                throw new ValidationException(Map.of("monto_aplicado",
                        "El monto aplicado excede el saldo de la cuota"));
            }
            totalAplicado = totalAplicado.add(montoAplicado);
        }

        if (normalizar(totalAplicado).subtract(normalizar(request.getMontoTotal())).abs().compareTo(TOLERANCIA) > 0) {
            throw new ValidationException(Map.of("monto_total", "La suma aplicada debe igualar el monto total"));
        }

        List<PagoEvidenciaRequest> evidencias = validarEvidencias(request.getEvidencias());
        String observacion = request.getObservacion();

        ComprobantePago pago = new ComprobantePago();
        pago.setCliente(cliente);
        pago.setComprobante(comprobante);
        pago.setFechaPago(fechaPago);
        pago.setMontoTotal(normalizar(request.getMontoTotal()));
        pago.setReferenciaBanco(referenciaBanco);
        pago.setBanco(request.getBanco());
        pago.setObservacion(observacion);
        aplicarEvidencias(pago, evidencias);
        pago.setRegistradoPor(usuarioRef);
        if (pago.getEvidenciaUrl() != null || pago.getEvidenciaNombre() != null || pago.getEvidenciaMime() != null) {
            pago.setEvidenciaFecha(LocalDateTime.now(ZONA_LIMA));
            pago.setEvidenciaUsuario(usuarioRef);
        }
        ComprobantePago pagoGuardado;
        try {
            pagoGuardado = comprobantePagoRepository.save(pago);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Referencia bancaria ya registrada");
        }

        List<ComprobantePagoDetalle> detalles = new ArrayList<>();
        List<ComprobanteCuota> cuotasAplicadas = new ArrayList<>();
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        for (PagoAplicacionRequest aplicacion : aplicaciones.values()) {
            ComprobanteCuota cuota = cuotasPorId.get(aplicacion.getCuotaId());
            BigDecimal montoAplicado = normalizar(aplicacion.getMontoAplicado());
            BigDecimal montoPagado = normalizar(cuota.getMontoPagado()).add(montoAplicado)
                    .setScale(2, RoundingMode.HALF_UP);
            cuota.setMontoPagado(montoPagado);
            actualizarEstadoCuota(cuota, hoy, fechaPagoCuota, request.getReferenciaBanco());
            cuotasAplicadas.add(cuota);

            ComprobantePagoDetalle detalle = new ComprobantePagoDetalle();
            detalle.setPago(pagoGuardado);
            detalle.setCuota(cuota);
            detalle.setMontoAplicado(montoAplicado);
            detalles.add(detalle);
        }

        comprobanteCuotaRepository.saveAll(cuotasAplicadas);
        comprobantePagoDetalleRepository.saveAll(detalles);

        List<ComprobanteCuota> cuotasActualizadas = comprobanteCuotaRepository
                .findByComprobanteIdOrderByNroCuotaAsc(comprobante.getId());
        actualizarEstados(cuotasActualizadas, hoy, fechaPagoCuota, request.getReferenciaBanco());

        RegistrarPagoResponse response = new RegistrarPagoResponse();
        response.setPago(mapearPago(pagoGuardado, detalles));
        response.setCuotas(cuotasActualizadas.stream().map(this::mapearCuota).collect(Collectors.toList()));
        response.setResumen(construirResumen(cuotasActualizadas));
        return response;
    }

    private void validarRegistrarPago(RegistrarPagoRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (request == null) {
            throw new IllegalArgumentException("Solicitud invalida");
        }
        if (request.getComprobanteId() == null) {
            errores.put("comprobanteId", "comprobanteId requerido");
        }
        if (request.getMontoTotal() == null || request.getMontoTotal().compareTo(ZERO) <= 0) {
            errores.put("montoTotal", "montoTotal requerido");
        }
        if (request.getReferenciaBanco() == null || request.getReferenciaBanco().isBlank()) {
            errores.put("referenciaBanco", "referenciaBanco requerido");
        }
        List<PagoAplicacionRequest> detalle = request.getDetalle();
        if (detalle == null || detalle.isEmpty()) {
            detalle = request.getAplicaciones();
        }
        if (detalle == null || detalle.isEmpty()) {
            errores.put("detalle", "Debe indicar las aplicaciones de pago");
        }
        if (!errores.isEmpty()) {
            throw new ValidationException(errores);
        }
    }

    private void validarGenerarDeuda(GenerarDeudaRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (request == null) {
            throw new IllegalArgumentException("Solicitud invalida");
        }
        if (request.getNroCuotas() == null || request.getNroCuotas() < 1) {
            errores.put("nroCuotas", "nroCuotas requerido");
        }
        if (request.getFrecuenciaDias() == null || request.getFrecuenciaDias() < 1) {
            errores.put("frecuenciaDias", "frecuenciaDias requerido");
        }
        if (request.getMontoCuota() != null && request.getMontoCuota().compareTo(ZERO) <= 0) {
            errores.put("montoCuota", "montoCuota debe ser mayor a cero");
        }
        if (request.getTipoDeuda() != null && !request.getTipoDeuda().isBlank()) {
            try {
                TipoPagoComprobante tipo = resolverTipoDeuda(request.getTipoDeuda());
                if (tipo != TipoPagoComprobante.ABONOS && tipo != TipoPagoComprobante.LETRAS) {
                    errores.put("tipoDeuda", "tipoDeuda debe ser ABONOS o LETRAS");
                }
            } catch (ValidationException ex) {
                errores.put("tipoDeuda", "tipoDeuda invalido");
            }
        }
        if (!errores.isEmpty()) {
            throw new ValidationException(errores);
        }
    }

    private Map<Long, PagoAplicacionRequest> normalizarAplicaciones(List<PagoAplicacionRequest> aplicaciones) {
        Map<Long, PagoAplicacionRequest> resultado = new LinkedHashMap<>();
        for (PagoAplicacionRequest aplicacion : aplicaciones) {
            if (aplicacion == null || aplicacion.getCuotaId() == null) {
                throw new ValidationException(Map.of("detalle", "Cuota invalida"));
            }
            if (resultado.containsKey(aplicacion.getCuotaId())) {
                throw new ValidationException(Map.of("detalle", "La cuota esta duplicada"));
            }
            resultado.put(aplicacion.getCuotaId(), aplicacion);
        }
        return resultado;
    }

    private List<ComprobanteCuota> actualizarEstados(List<ComprobanteCuota> cuotas, LocalDate hoy,
            LocalDate fechaPago, String referenciaPago) {
        if (cuotas == null || cuotas.isEmpty()) {
            return cuotas == null ? List.of() : cuotas;
        }
        List<ComprobanteCuota> actualizadas = new ArrayList<>();
        for (ComprobanteCuota cuota : cuotas) {
            if (cuota == null) {
                continue;
            }
            EstadoComprobanteCuota anterior = cuota.getEstado();
            LocalDate fechaPagoAnterior = cuota.getFechaPago();
            String referenciaAnterior = cuota.getReferenciaPago();
            actualizarEstadoCuota(cuota, hoy, fechaPago, referenciaPago);
            if (anterior != cuota.getEstado()
                    || !Objects.equals(fechaPagoAnterior, cuota.getFechaPago())
                    || !Objects.equals(referenciaAnterior, cuota.getReferenciaPago())) {
                actualizadas.add(cuota);
            }
        }
        if (!actualizadas.isEmpty()) {
            comprobanteCuotaRepository.saveAll(actualizadas);
        }
        return cuotas;
    }

    private void actualizarEstadoCuota(ComprobanteCuota cuota, LocalDate hoy,
            LocalDate fechaPago, String referenciaPago) {
        if (cuota == null) {
            return;
        }
        if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
            return;
        }
        if (estaPagada(cuota)) {
            cuota.setEstado(EstadoComprobanteCuota.PAGADA);
            if (cuota.getFechaPago() == null && fechaPago != null) {
                cuota.setFechaPago(fechaPago);
            }
            if (cuota.getReferenciaPago() == null && referenciaPago != null && !referenciaPago.isBlank()) {
                cuota.setReferenciaPago(referenciaPago);
            }
            return;
        }
        if (cuota.getFechaVencimiento() != null && hoy.isAfter(cuota.getFechaVencimiento())) {
            cuota.setEstado(EstadoComprobanteCuota.VENCIDA);
            return;
        }
        cuota.setEstado(EstadoComprobanteCuota.PENDIENTE);
    }

    private boolean estaPagada(ComprobanteCuota cuota) {
        BigDecimal monto = normalizar(cuota.getMonto());
        BigDecimal pagado = normalizar(cuota.getMontoPagado());
        return pagado.add(TOLERANCIA).compareTo(monto) >= 0;
    }

    private ComprobanteCuotaItemResponse mapearCuota(ComprobanteCuota cuota) {
        ComprobanteCuotaItemResponse resp = new ComprobanteCuotaItemResponse();
        resp.setCuotaId(cuota.getId());
        resp.setNroCuota(cuota.getNroCuota());
        resp.setFechaVencimiento(cuota.getFechaVencimiento());
        resp.setMonto(normalizar(cuota.getMonto()));
        resp.setMontoPagado(normalizar(cuota.getMontoPagado()));
        resp.setSaldo(calcularSaldo(cuota.getMonto(), cuota.getMontoPagado()));
        resp.setEstado(cuota.getEstado() != null ? cuota.getEstado().name() : null);
        resp.setFechaPago(cuota.getFechaPago());
        resp.setReferenciaPago(cuota.getReferenciaPago());
        return resp;
    }

    private ComprobanteCuotasResumenResponse construirResumen(List<ComprobanteCuota> cuotas) {
        ComprobanteCuotasResumenResponse resumen = new ComprobanteCuotasResumenResponse();
        BigDecimal total = ZERO;
        BigDecimal totalPagado = ZERO;
        BigDecimal totalSaldo = ZERO;
        int pendientes = 0;
        int vencidas = 0;
        int pagadas = 0;
        for (ComprobanteCuota cuota : cuotas) {
            if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
                continue;
            }
            total = total.add(normalizar(cuota.getMonto()));
            totalPagado = totalPagado.add(normalizar(cuota.getMontoPagado()));
            BigDecimal saldo = calcularSaldo(cuota.getMonto(), cuota.getMontoPagado());
            totalSaldo = totalSaldo.add(saldo);
            if (cuota.getEstado() == EstadoComprobanteCuota.PAGADA) {
                pagadas++;
            } else if (cuota.getEstado() == EstadoComprobanteCuota.VENCIDA) {
                vencidas++;
            } else if (cuota.getEstado() == EstadoComprobanteCuota.PENDIENTE) {
                pendientes++;
            }
        }
        resumen.setTotal(normalizar(total));
        resumen.setTotalPagado(normalizar(totalPagado));
        resumen.setTotalSaldo(normalizar(totalSaldo));
        resumen.setCantPendientes(pendientes);
        resumen.setCantVencidas(vencidas);
        resumen.setCantPagadas(pagadas);
        return resumen;
    }

    private ComprobanteCuotasResumenResponse construirResumenSinCuotas(ComprobanteVenta comprobante) {
        ComprobanteCuotasResumenResponse resumen = new ComprobanteCuotasResumenResponse();
        BigDecimal total = normalizar(comprobante != null ? comprobante.getTotal() : ZERO);
        resumen.setTotal(total);
        resumen.setTotalPagado(ZERO);
        resumen.setTotalSaldo(total);
        resumen.setCantPendientes(0);
        resumen.setCantVencidas(0);
        resumen.setCantPagadas(0);
        return resumen;
    }

    private ClienteDeudaResponse crearClienteDeudaResponse(Cliente cliente) {
        ClienteDeudaResponse resp = new ClienteDeudaResponse();
        resp.setClienteId(cliente.getId());
        resp.setDocumento(obtenerDocumentoCliente(cliente));
        resp.setNombre(buildNombreCliente(cliente));
        resp.setTotalDeudaPendiente(ZERO);
        resp.setCantCuotasPendientes(0);
        resp.setCantCuotasVencidas(0);
        return resp;
    }

    private ComprobantePagoResponse mapearPago(ComprobantePago pago, List<ComprobantePagoDetalle> detalles) {
        ComprobantePagoResponse resp = new ComprobantePagoResponse();
        resp.setPagoId(pago.getId());
        resp.setFechaPago(pago.getFechaPago());
        resp.setMontoTotal(normalizar(pago.getMontoTotal()));
        resp.setReferenciaBanco(pago.getReferenciaBanco());
        resp.setBanco(pago.getBanco());
        resp.setObservacion(pago.getObservacion());
        if (pago.getRegistradoPor() != null) {
            resp.setUsuarioId(pago.getRegistradoPor().getId());
            resp.setUsuarioNombre(obtenerUsuarioNombre(pago.getRegistradoPor()));
        }
        resp.setEvidenciaUrl(pago.getEvidenciaUrl());
        resp.setEvidenciaNombre(pago.getEvidenciaNombre());
        resp.setEvidenciaMime(pago.getEvidenciaMime());
        resp.setEvidenciaFecha(pago.getEvidenciaFecha());
        resp.setEvidencias(mapearEvidencias(pago));

        List<ComprobantePagoDetalleResponse> dets = detalles == null ? List.of() : detalles.stream()
                .sorted(Comparator.comparing(ComprobantePagoDetalle::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(det -> {
                    ComprobantePagoDetalleResponse d = new ComprobantePagoDetalleResponse();
                    d.setCuotaId(det.getCuota() != null ? det.getCuota().getId() : null);
                    d.setNroCuota(det.getCuota() != null ? det.getCuota().getNroCuota() : null);
                    d.setMontoAplicado(normalizar(det.getMontoAplicado()));
                    return d;
                })
                .collect(Collectors.toList());
        resp.setDetalle(dets);
        return resp;
    }

    private ComprobanteDeudaResponse mapearComprobanteDeuda(ComprobanteDeudaAcumulado acc) {
        ComprobanteVenta comprobante = acc.comprobante;
        ComprobanteDeudaResponse resp = new ComprobanteDeudaResponse();
        resp.setComprobanteId(comprobante.getId());
        resp.setNumero(comprobante.getNumero());
        resp.setFechaEmisionReal(comprobante.getFechaEmisionReal());
        BigDecimal total = normalizar(comprobante.getTotal());
        BigDecimal totalPagado = normalizar(acc.totalPagado);
        BigDecimal saldo = acc.sinCuotas ? total : normalizar(acc.saldo);
        resp.setTotal(total);
        resp.setTotalPagado(totalPagado);
        resp.setSaldo(saldo);
        if (acc.sinCuotas) {
            resp.setEstado(ESTADO_PENDIENTE_DEUDA);
            return resp;
        }
        if (saldo.compareTo(ZERO) <= 0) {
            resp.setEstado("PAGADO");
        } else if (acc.tieneVencidas) {
            resp.setEstado("VENCIDO");
        } else {
            resp.setEstado("AL_DIA");
        }
        return resp;
    }

    private BigDecimal calcularSaldo(BigDecimal monto, BigDecimal pagado) {
        BigDecimal total = normalizar(monto);
        BigDecimal totalPagado = normalizar(pagado);
        BigDecimal saldo = total.subtract(totalPagado);
        if (saldo.compareTo(ZERO) < 0) {
            saldo = ZERO;
        }
        return saldo.setScale(2, RoundingMode.HALF_UP);
    }

    private Integer encontrarPrimeraCuotaPendiente(List<ComprobanteCuota> cuotas) {
        if (cuotas == null || cuotas.isEmpty()) {
            return null;
        }
        for (ComprobanteCuota cuota : cuotas) {
            if (cuota == null) {
                continue;
            }
            if (cuota.getEstado() == EstadoComprobanteCuota.ANULADA) {
                continue;
            }
            BigDecimal saldo = calcularSaldo(cuota.getMonto(), cuota.getMontoPagado());
            if (saldo.compareTo(ZERO) > 0) {
                return cuota.getNroCuota();
            }
        }
        return null;
    }

    private BigDecimal normalizar(BigDecimal valor) {
        if (valor == null) {
            return ZERO;
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDate resolverFechaPrimerVencimiento(ComprobanteVenta comprobante, LocalDate fecha) {
        if (fecha != null) {
            return fecha;
        }
        LocalDateTime emision = comprobante != null && comprobante.getFechaEmisionReal() != null
                ? comprobante.getFechaEmisionReal()
                : (comprobante != null ? comprobante.getFechaEmision() : null);
        if (emision != null) {
            return emision.toLocalDate();
        }
        return LocalDate.now(ZONA_LIMA);
    }

    private TipoPagoComprobante resolverTipoDeuda(String tipoDeuda) {
        if (tipoDeuda == null || tipoDeuda.isBlank()) {
            return null;
        }
        try {
            TipoPagoComprobante tipo = TipoPagoComprobante.valueOf(tipoDeuda.trim().toUpperCase());
            return TipoPagoComprobante.normalizarRequest(tipo);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(Map.of("tipoDeuda", "tipoDeuda invalido"));
        }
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
        if (id == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private boolean esComprobanteCreditoActivo(ComprobanteVenta comprobante) {
        if (comprobante == null) {
            return false;
        }
        if (comprobante.getFormaPago() != FormaPagoComprobante.CREDITO) {
            return false;
        }
        if (comprobante.getEstado() == null || comprobante.getSunatEstado() == null) {
            return false;
        }
        return comprobante.getEstado() == EstadoComprobanteVenta.EMITIDA
                && comprobante.getSunatEstado() == SunatEstado.ACEPTADA;
    }

    private void aplicarEvidencias(ComprobantePago pago, List<PagoEvidenciaRequest> evidencias) {
        if (evidencias == null || evidencias.isEmpty()) {
            pago.setEvidenciaUrl(null);
            pago.setEvidenciaNombre(null);
            pago.setEvidenciaMime(null);
            return;
        }
        List<String> urls = evidencias.stream().map(PagoEvidenciaRequest::getUrl).collect(Collectors.toList());
        List<String> nombres = evidencias.stream()
                .map(ev -> ev.getNombre() != null ? ev.getNombre() : "")
                .collect(Collectors.toList());
        List<String> mimes = evidencias.stream()
                .map(ev -> ev.getMime() != null ? ev.getMime() : "")
                .collect(Collectors.toList());
        pago.setEvidenciaUrl(writeJson(urls));
        pago.setEvidenciaNombre(writeJson(nombres));
        pago.setEvidenciaMime(writeJson(mimes));
    }

    private List<PagoEvidenciaResponse> mapearEvidencias(ComprobantePago pago) {
        if (pago == null) {
            return List.of();
        }
        String urlRaw = pago.getEvidenciaUrl();
        if (urlRaw == null || urlRaw.isBlank()) {
            return List.of();
        }
        List<String> urls = readJsonList(urlRaw);
        if (urls == null) {
            urls = List.of(urlRaw);
        }
        List<String> nombres = readJsonList(pago.getEvidenciaNombre());
        if (nombres == null) {
            nombres = pago.getEvidenciaNombre() != null ? List.of(pago.getEvidenciaNombre()) : List.of();
        }
        List<String> mimes = readJsonList(pago.getEvidenciaMime());
        if (mimes == null) {
            mimes = pago.getEvidenciaMime() != null ? List.of(pago.getEvidenciaMime()) : List.of();
        }
        int total = urls.size();
        List<PagoEvidenciaResponse> evidencias = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            String url = i < urls.size() ? urls.get(i) : null;
            if (url == null || url.isBlank()) {
                continue;
            }
            PagoEvidenciaResponse evidencia = new PagoEvidenciaResponse();
            evidencia.setUrl(url);
            evidencia.setNombre(i < nombres.size() ? nombres.get(i) : null);
            evidencia.setMime(i < mimes.size() ? mimes.get(i) : null);
            evidencia.setFecha(pago.getEvidenciaFecha());
            evidencias.add(evidencia);
        }
        return evidencias;
    }

    private List<String> readJsonList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("[")) {
            return null;
        }
        try {
            return objectMapper.readValue(trimmed, new TypeReference<List<String>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception ex) {
            return null;
        }
    }

    private List<PagoEvidenciaRequest> validarEvidencias(List<PagoEvidenciaRequest> evidencias) {
        if (evidencias == null || evidencias.isEmpty()) {
            return List.of();
        }
        List<PagoEvidenciaRequest> resultado = new ArrayList<>();
        for (PagoEvidenciaRequest ev : evidencias) {
            if (ev == null) {
                continue;
            }
            String url = ev.getUrl() != null ? ev.getUrl().trim() : null;
            if (esVacio(url)) {
                throw new ValidationException(Map.of("evidencias", "La URL de evidencia es obligatoria"));
            }
            if (ev.getMime() != null && !ev.getMime().isBlank()
                    && !ev.getMime().toLowerCase().startsWith("image/")) {
                throw new ValidationException(Map.of("evidencias", "Solo se permiten imagenes"));
            }
            PagoEvidenciaRequest limpio = new PagoEvidenciaRequest();
            limpio.setUrl(url);
            limpio.setNombre(ev.getNombre());
            limpio.setMime(ev.getMime());
            resultado.add(limpio);
        }
        if (resultado.size() > MAX_EVIDENCIAS) {
            throw new ValidationException(Map.of("evidencias", "Maximo " + MAX_EVIDENCIAS + " evidencias"));
        }
        return resultado;
    }

    private boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private String buildNombreCliente(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder sb = new StringBuilder();
        if (cliente.getNombres() != null && !cliente.getNombres().isBlank()) {
            sb.append(cliente.getNombres()).append(" ");
        }
        if (cliente.getApellidoPaterno() != null && !cliente.getApellidoPaterno().isBlank()) {
            sb.append(cliente.getApellidoPaterno()).append(" ");
        }
        if (cliente.getApellidoMaterno() != null && !cliente.getApellidoMaterno().isBlank()) {
            sb.append(cliente.getApellidoMaterno());
        }
        String nombre = sb.toString().trim();
        return nombre.isEmpty() ? cliente.getNumeroDocumento() : nombre;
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

    private String obtenerDocumentoCliente(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        if (cliente.getRuc() != null && !cliente.getRuc().isBlank()) {
            return cliente.getRuc();
        }
        return cliente.getNumeroDocumento();
    }

    private static class ComprobanteDeudaAcumulado {
        private ComprobanteVenta comprobante;
        private BigDecimal saldo = ZERO;
        private BigDecimal totalPagado = ZERO;
        private boolean tieneVencidas;
        private boolean sinCuotas;
    }

}
