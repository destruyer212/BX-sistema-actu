package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.ClienteDeudaResponse;
import com.factura.sistemafactura.dto.ComprobanteCuotaItemResponse;
import com.factura.sistemafactura.dto.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.ComprobanteCuotasResumenResponse;
import com.factura.sistemafactura.dto.ComprobanteDeudaResponse;
import com.factura.sistemafactura.dto.ComprobantePagoDetalleResponse;
import com.factura.sistemafactura.dto.ComprobantePagoResponse;
import com.factura.sistemafactura.dto.PagoAplicacionRequest;
import com.factura.sistemafactura.dto.PagoEvidenciaRequest;
import com.factura.sistemafactura.dto.PagoEvidenciaResponse;
import com.factura.sistemafactura.dto.RegistrarPagoRequest;
import com.factura.sistemafactura.dto.RegistrarPagoResponse;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.ComprobanteCuota;
import com.factura.sistemafactura.entity.ComprobantePago;
import com.factura.sistemafactura.entity.ComprobantePagoDetalle;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.exception.ConflictException;
import com.factura.sistemafactura.exception.ValidationException;
import com.factura.sistemafactura.repository.ClienteRepository;
import com.factura.sistemafactura.repository.ComprobanteCuotaRepository;
import com.factura.sistemafactura.repository.ComprobantePagoDetalleRepository;
import com.factura.sistemafactura.repository.ComprobantePagoRepository;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal TOLERANCIA = new BigDecimal("0.01");
    private static final String EVIDENCIAS_PREFIX = "EVIDENCIAS_JSON=";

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
            ClienteDeudaResponse item = acumulado.computeIfAbsent(cliente.getId(), id -> {
                ClienteDeudaResponse resp = new ClienteDeudaResponse();
                resp.setClienteId(id);
                resp.setDocumento(obtenerDocumentoCliente(cliente));
                resp.setNombre(buildNombreCliente(cliente));
                resp.setTotalDeudaPendiente(ZERO);
                resp.setCantCuotasPendientes(0);
                resp.setCantCuotasVencidas(0);
                return resp;
            });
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
        List<ComprobanteCuota> cuotas = comprobanteCuotaRepository
                .findByComprobanteClienteIdAndComprobanteFormaPago(clienteId, FormaPagoComprobante.CREDITO);
        if (cuotas.isEmpty()) {
            return List.of();
        }
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        List<ComprobanteCuota> cuotasActualizadas = actualizarEstados(cuotas, hoy, hoy, null);

        Map<Long, ComprobanteDeudaAcumulado> acumulado = new HashMap<>();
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
                return acc;
            });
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

        ComprobanteCuotasResumenResponse resumen = construirResumen(cuotasActualizadas);
        ComprobanteCuotasResponse response = new ComprobanteCuotasResponse();
        response.setComprobanteId(comprobanteId);
        response.setCuotas(items);
        response.setResumen(resumen);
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

        List<PagoAplicacionRequest> detalle = request.getDetalle();
        if (detalle == null || detalle.isEmpty()) {
            detalle = request.getAplicaciones();
        }
        Map<Long, PagoAplicacionRequest> aplicaciones = normalizarAplicaciones(detalle);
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

        List<PagoEvidenciaRequest> evidencias = normalizarEvidencias(request.getEvidencias(),
                request.getEvidenciaUrl(), request.getEvidenciaNombre(), request.getEvidenciaMime());
        String observacion = construirObservacion(request.getObservacion(), evidencias);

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

    private ComprobantePagoResponse mapearPago(ComprobantePago pago, List<ComprobantePagoDetalle> detalles) {
        ComprobantePagoResponse resp = new ComprobantePagoResponse();
        resp.setPagoId(pago.getId());
        resp.setFechaPago(pago.getFechaPago());
        resp.setMontoTotal(normalizar(pago.getMontoTotal()));
        resp.setReferenciaBanco(pago.getReferenciaBanco());
        resp.setBanco(pago.getBanco());
        resp.setObservacion(extractObservacionTexto(pago.getObservacion()));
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
        resp.setTotal(normalizar(comprobante.getTotal()));
        resp.setTotalPagado(normalizar(acc.totalPagado));
        resp.setSaldo(normalizar(acc.saldo));
        if (acc.saldo.compareTo(ZERO) <= 0) {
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
        return comprobante.getEstado() == com.factura.sistemafactura.entity.EstadoComprobanteVenta.EMITIDA
                && comprobante.getSunatEstado() == com.factura.sistemafactura.entity.SunatEstado.ACEPTADA;
    }

    private void aplicarEvidencias(ComprobantePago pago, List<PagoEvidenciaRequest> evidencias) {
        if (evidencias == null || evidencias.isEmpty()) {
            pago.setEvidenciaUrl(null);
            pago.setEvidenciaNombre(null);
            pago.setEvidenciaMime(null);
            return;
        }
        PagoEvidenciaRequest evidencia = evidencias.get(0);
        pago.setEvidenciaUrl(evidencia.getUrl());
        pago.setEvidenciaNombre(evidencia.getNombre());
        pago.setEvidenciaMime(evidencia.getMime());
    }

    private List<PagoEvidenciaResponse> mapearEvidencias(ComprobantePago pago) {
        if (pago == null) {
            return List.of();
        }
        ObservacionEvidencias obsEvidencias = parseObservacionEvidencias(pago.getObservacion());
        String urlRaw = pago.getEvidenciaUrl();
        List<PagoEvidenciaResponse> evidencias = new ArrayList<>();
        boolean urlEsJson = false;
        if (urlRaw != null && !urlRaw.isBlank()) {
            List<String> urls = readJsonList(urlRaw);
            if (urls == null) {
                PagoEvidenciaResponse evidencia = new PagoEvidenciaResponse();
                evidencia.setUrl(urlRaw);
                evidencia.setNombre(pago.getEvidenciaNombre());
                evidencia.setMime(pago.getEvidenciaMime());
                evidencia.setFecha(pago.getEvidenciaFecha());
                evidencias.add(evidencia);
            } else if (!urls.isEmpty()) {
                urlEsJson = true;
                List<String> nombres = readJsonList(pago.getEvidenciaNombre());
                List<String> mimes = readJsonList(pago.getEvidenciaMime());
                List<String> nombresSeguro = nombres != null ? nombres : List.of();
                List<String> mimesSeguro = mimes != null ? mimes : List.of();
                int total = Math.max(urls.size(), Math.max(nombresSeguro.size(), mimesSeguro.size()));
                for (int i = 0; i < total; i++) {
                    PagoEvidenciaResponse evidencia = new PagoEvidenciaResponse();
                    evidencia.setUrl(i < urls.size() ? urls.get(i) : null);
                    evidencia.setNombre(i < nombresSeguro.size() ? nombresSeguro.get(i) : null);
                    evidencia.setMime(i < mimesSeguro.size() ? mimesSeguro.get(i) : null);
                    evidencia.setFecha(pago.getEvidenciaFecha());
                    evidencias.add(evidencia);
                }
            }
        }
        if (!urlEsJson && obsEvidencias != null && obsEvidencias.evidencias != null) {
            for (PagoEvidenciaRequest extra : obsEvidencias.evidencias) {
                if (extra == null || esVacio(extra.getUrl())) {
                    continue;
                }
                PagoEvidenciaResponse evidencia = new PagoEvidenciaResponse();
                evidencia.setUrl(extra.getUrl());
                evidencia.setNombre(extra.getNombre());
                evidencia.setMime(extra.getMime());
                evidencia.setFecha(pago.getEvidenciaFecha());
                evidencias.add(evidencia);
            }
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

    private String writeEvidenciasJson(List<PagoEvidenciaRequest> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception ex) {
            return null;
        }
    }

    private List<PagoEvidenciaRequest> readEvidenciasJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("[")) {
            return List.of();
        }
        try {
            return objectMapper.readValue(trimmed, new TypeReference<List<PagoEvidenciaRequest>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<PagoEvidenciaRequest> normalizarEvidencias(List<PagoEvidenciaRequest> evidencias,
            String evidenciaUrl, String evidenciaNombre, String evidenciaMime) {
        List<PagoEvidenciaRequest> resultado = new ArrayList<>();
        if (evidencias != null) {
            for (PagoEvidenciaRequest ev : evidencias) {
                if (ev == null) {
                    continue;
                }
                boolean tieneData = !esVacio(ev.getUrl()) || !esVacio(ev.getNombre()) || !esVacio(ev.getMime());
                if (!tieneData) {
                    continue;
                }
                if (esVacio(ev.getUrl())) {
                    throw new ValidationException(Map.of("evidencias", "La URL de evidencia es obligatoria"));
                }
                PagoEvidenciaRequest limpio = new PagoEvidenciaRequest();
                limpio.setUrl(ev.getUrl());
                limpio.setNombre(ev.getNombre());
                limpio.setMime(ev.getMime());
                resultado.add(limpio);
            }
        }
        boolean legacyData = !esVacio(evidenciaUrl) || !esVacio(evidenciaNombre) || !esVacio(evidenciaMime);
        if (resultado.isEmpty() && legacyData) {
            if (esVacio(evidenciaUrl)) {
                throw new ValidationException(Map.of("evidencias", "La URL de evidencia es obligatoria"));
            }
            PagoEvidenciaRequest ev = new PagoEvidenciaRequest();
            ev.setUrl(evidenciaUrl);
            ev.setNombre(evidenciaNombre);
            ev.setMime(evidenciaMime);
            resultado.add(ev);
        }
        return resultado;
    }

    private String construirObservacion(String observacion, List<PagoEvidenciaRequest> evidencias) {
        String base = limpiarObservacion(observacion);
        if (evidencias == null || evidencias.size() <= 1) {
            return base;
        }
        List<PagoEvidenciaRequest> extras = evidencias.subList(1, evidencias.size());
        String json = writeEvidenciasJson(extras);
        if (json == null || json.isBlank()) {
            return base;
        }
        String payload = EVIDENCIAS_PREFIX + json;
        if (base == null || base.isBlank()) {
            return payload;
        }
        return base.trim() + "\n" + payload;
    }

    private String limpiarObservacion(String observacion) {
        if (observacion == null) {
            return null;
        }
        String raw = observacion.trim();
        int idx = raw.indexOf(EVIDENCIAS_PREFIX);
        if (idx >= 0) {
            raw = raw.substring(0, idx).trim();
        }
        return raw.isBlank() ? null : raw;
    }

    private ObservacionEvidencias parseObservacionEvidencias(String observacion) {
        ObservacionEvidencias data = new ObservacionEvidencias();
        if (observacion == null || observacion.isBlank()) {
            data.texto = null;
            data.evidencias = List.of();
            return data;
        }
        String raw = observacion.trim();
        int idx = raw.indexOf(EVIDENCIAS_PREFIX);
        if (idx < 0) {
            data.texto = raw;
            data.evidencias = List.of();
            return data;
        }
        data.texto = raw.substring(0, idx).trim();
        String json = raw.substring(idx + EVIDENCIAS_PREFIX.length()).trim();
        data.evidencias = readEvidenciasJson(json);
        return data;
    }

    private String extractObservacionTexto(String observacion) {
        return limpiarObservacion(observacion);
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
    }

    private static class ObservacionEvidencias {
        private String texto;
        private List<PagoEvidenciaRequest> evidencias;
    }
}
