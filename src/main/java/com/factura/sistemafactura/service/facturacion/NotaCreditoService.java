package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoDisponibilidadResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoSunatAceptadoResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.ModoNota;
import com.factura.sistemafactura.entity.enums.MotivoNotaCredito;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoDetalleRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import com.factura.sistemafactura.sunat.util.SunatDocumentTypeResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Path;
import javax.persistence.criteria.Predicate;

@Service
public class NotaCreditoService {

    private static final Logger log = LoggerFactory.getLogger(NotaCreditoService.class);
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal IGV_PORCENTAJE = new BigDecimal("18.00");
    private static final String MOTIVO_ANULACION_OPERACION = "01";
    private static final String MOTIVO_ANULACION_RUC = "02";
    private static final String MOTIVO_CORRECCION_DESCRIPCION = "03";
    private static final String MOTIVO_DESCUENTO_GLOBAL = "04";
    private static final String MOTIVO_DESCUENTO_ITEM = "05";
    private static final String MOTIVO_DEVOLUCION_TOTAL = "06";
    private static final String MOTIVO_NOTIFICACION = "08";
    private static final String MOTIVO_DISMINUCION_VALOR = "09";
    private static final int MAX_NOTIFICACION_LEN = 250;
    private static final String DESCRIPCION_DESCUENTO_GLOBAL = "DESCUENTO GLOBAL";
    private static final Set<String> MOTIVOS_ANULACION_TOTAL = Set.of(
            MOTIVO_ANULACION_OPERACION, MOTIVO_ANULACION_RUC);
    private static final Set<String> MOTIVOS_MODO_GLOBAL = Set.of("01", "02", "04", "06", "08");
    private static final Set<String> MOTIVOS_MODO_ITEM = Set.of("03", "05", "07", "09");
    private static final Set<String> MOTIVOS_STOCK = Set.of("06", "07", "10");
    private static final int MAX_REINTENTOS_NUMERO = 3;
    private static final Long TIPO_MOVIMIENTO_SALIDA_VENTA_ID = 5L;
    private static final Long TIPO_MOVIMIENTO_ANULACION_VENTA_ID = 6L;
    private static final List<EstadoComprobanteNota> ESTADOS_NC_ANULACION_BLOQUEO = List.of(
            EstadoComprobanteNota.BORRADOR, EstadoComprobanteNota.EMITIDA);
    private static final List<SunatEstado> SUNAT_NC_ANULACION_BLOQUEO = List.of(
            SunatEstado.PENDIENTE, SunatEstado.ACEPTADA);
    private static final List<EstadoComprobanteNota> ESTADOS_NC_EMITIDA = List.of(EstadoComprobanteNota.EMITIDA);
    private static final List<SunatEstado> SUNAT_NC_ACEPTADA = List.of(SunatEstado.ACEPTADA);
    private static final String MSG_NC01_ACEPTADA = "No se puede generar nota de crédito: el comprobante ya fue anulado por NC 01 aceptada.";
    private static final String MSG_NC01_EN_PROCESO = "No se puede generar nota de crédito: existe una NC 01 en proceso para este comprobante.";
    private static final String MSG_NC02_ACEPTADA = "No se puede generar nota de crédito: el comprobante ya fue anulado por NC 02 aceptada.";
    private static final String MSG_NC02_EN_PROCESO = "No se puede generar nota de crédito: existe una NC 02 en proceso para este comprobante.";
    private static final String MSG_BAJA_EN_PROCESO = "No se puede generar nota de crédito: el comprobante tiene baja en proceso/aceptada.";
    private static final String MSG_NC01_OTRA_NC = "No se puede emitir NC01: ya existe otra NC emitida/aceptada para este comprobante.";
    private static final String MSG_NC02_OTRA_NC = "No se puede emitir NC02: ya existe otra NC emitida/aceptada para este comprobante.";
    private static final String MSG_NC_SOLO_FACTURAS = "Solo se permite Nota de Crédito para FACTURAS";

    private final NotaCreditoRepository notaCreditoRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ProductoRepository productoRepository;
    private final SeriesService seriesService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final NotaCreditoDetalleRepository notaCreditoDetalleRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlmacenRepository almacenRepository;
    private final NotaSunatService notaSunatService;

    public NotaCreditoService(NotaCreditoRepository notaCreditoRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            ProductoRepository productoRepository,
            SeriesService seriesService,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            NotaCreditoDetalleRepository notaCreditoDetalleRepository,
            TipoMovimientoRepository tipoMovimientoRepository,
            UsuarioRepository usuarioRepository,
            AlmacenRepository almacenRepository,
            NotaSunatService notaSunatService) {
        this.notaCreditoRepository = notaCreditoRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.productoRepository = productoRepository;
        this.seriesService = seriesService;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.notaCreditoDetalleRepository = notaCreditoDetalleRepository;
        this.tipoMovimientoRepository = tipoMovimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.almacenRepository = almacenRepository;
        this.notaSunatService = notaSunatService;
    }

    @Transactional(readOnly = true)
    public List<NotaListResponse> listar(String texto, String cliente, LocalDate fechaInicio, LocalDate fechaFin,
            String sunatEstado, String motivoCodigo, String estadoEnvio) {
        Specification<NotaCredito> spec = Specification.where(null);
        if (texto != null && !texto.isBlank()) {
            String term = texto.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                List<Predicate> orPredicates = new ArrayList<>();
                String like = "%" + term + "%";
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));

                Join<NotaCredito, ComprobanteVenta> comp = root.join("comprobanteVenta", JoinType.LEFT);
                orPredicates.add(cb.like(cb.lower(comp.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(comp.get("serie")), like));
                orPredicates.add(cb.like(cb.lower(comp.get("receptorNombre")), like));
                orPredicates.add(cb.like(cb.lower(comp.get("receptorNumDoc")), like));

                Join<ComprobanteVenta, Cliente> cli = comp.join("cliente", JoinType.LEFT);
                orPredicates.add(cb.like(cb.lower(cli.get("razonSocial")), like));
                orPredicates.add(cb.like(cb.lower(cli.get("ruc")), like));
                orPredicates.add(cb.like(cb.lower(cli.get("numeroDocumento")), like));

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serieValue = parts[0].trim().toUpperCase(Locale.ROOT);
                    String corrRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (corrRaw.isBlank()) {
                        corrRaw = "0";
                    }
                    try {
                        Integer corrValue = Integer.valueOf(corrRaw);
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(root.get("serie")), serieValue),
                                cb.equal(root.get("correlativo"), corrValue)
                        ));
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(comp.get("serie")), serieValue),
                                cb.equal(comp.get("correlativo"), corrValue)
                        ));
                    } catch (NumberFormatException ignored) {
                        // ignore invalid correlativo
                    }
                }

                return cb.or(orPredicates.toArray(new Predicate[0]));
            });
        }
        if (cliente != null && !cliente.isBlank()) {
            String clienteTerm = cliente.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                var comp = root.join("comprobanteVenta");
                var cli = comp.join("cliente");
                return cb.or(
                        cb.like(cb.lower(cli.get("razonSocial")), "%" + clienteTerm + "%"),
                        cb.like(cb.lower(cli.get("ruc")), "%" + clienteTerm + "%"),
                        cb.like(cb.lower(cli.get("numeroDocumento")), "%" + clienteTerm + "%"));
            });
        }
        if (sunatEstado != null && !sunatEstado.isBlank()) {
            SunatEstado estado = parseSunatEstado(sunatEstado);
            if (estado != null) {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("sunatEstado"), estado));
            }
        }
        if (motivoCodigo != null && !motivoCodigo.isBlank()) {
            String codigo = motivoCodigo.trim();
            spec = spec.and((root, query, cb) -> cb.equal(root.get("motivoCodigo"), codigo));
        }
        if (estadoEnvio != null && !estadoEnvio.isBlank()) {
            String estadoDerivado = normalizeEstadoEnvio(estadoEnvio);
            spec = spec.and((root, query, cb) -> {
                Path<EstadoComprobanteNota> estado = root.get("estado");
                Path<SunatEstado> sunat = root.get("sunatEstado");
                Path<LocalDateTime> fechaEnvio = root.get("fechaEnvioSunat");
                switch (estadoDerivado) {
                    case "BORRADOR":
                        return cb.equal(estado, EstadoComprobanteNota.BORRADOR);
                    case "ANULADA":
                        return cb.equal(estado, EstadoComprobanteNota.ANULADA);
                    case "ACEPTADA":
                        return cb.and(cb.equal(sunat, SunatEstado.ACEPTADA),
                                cb.notEqual(estado, EstadoComprobanteNota.ANULADA));
                    case "RECHAZADA":
                        return cb.and(cb.equal(sunat, SunatEstado.RECHAZADA),
                                cb.notEqual(estado, EstadoComprobanteNota.ANULADA));
                    case "ENVIADA":
                        return cb.and(cb.equal(estado, EstadoComprobanteNota.EMITIDA),
                                cb.isNotNull(fechaEnvio),
                                cb.equal(sunat, SunatEstado.PENDIENTE));
                    case "LISTA_PARA_ENVIAR":
                        return cb.and(cb.equal(estado, EstadoComprobanteNota.EMITIDA),
                                cb.isNull(fechaEnvio));
                    default:
                        return cb.conjunction();
                }
            });
        }
        if (fechaInicio != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaEmision"), fechaInicio.atStartOfDay()));
        }
        if (fechaFin != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaEmision"), fechaFin.atTime(23, 59, 59)));
        }

        return notaCreditoRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "fechaEmision", "id"))
                .stream()
                .map(this::mapearListado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<NotaCreditoSunatAceptadoResponse> listarAceptadasSunat(
            String texto,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            String serie,
            String correlativo,
            String numero,
            String receptorNumDoc,
            String receptorNombre,
            String estadoSunat,
            Pageable pageable) {
        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasFiltros = hasTexto
                || (serie != null && !serie.isBlank())
                || (correlativo != null && !correlativo.isBlank())
                || (numero != null && !numero.isBlank())
                || (receptorNumDoc != null && !receptorNumDoc.isBlank())
                || (receptorNombre != null && !receptorNombre.isBlank())
                || fechaInicio != null
                || fechaFin != null;
        if (!hasFiltros) {
            fechaInicio = LocalDate.now(ZONA_LIMA).minusDays(30);
        }

        Sort sort = Sort.by(Sort.Order.desc("fechaEnvioSunat"), Sort.Order.desc("id"));
        Pageable effective = pageable == null
                ? PageRequest.of(0, 30, sort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;
        String serieFilter = normalize(serie);
        Integer correlativoFilter = parseCorrelativo(correlativo);
        String numeroFilter = normalize(numero);
        String receptorDocFilter = normalize(receptorNumDoc);
        String receptorNombreFilter = normalize(receptorNombre);

        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;

        SunatEstado estadoFiltro = null;
        if (estadoSunat != null && !estadoSunat.isBlank()) {
            estadoFiltro = parseSunatEstado(estadoSunat);
        }
        if (estadoFiltro == null) {
            estadoFiltro = SunatEstado.ACEPTADA;
        }
        final SunatEstado estadoFiltroFinal = estadoFiltro;

        Specification<NotaCredito> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("sunatEstado"), estadoFiltroFinal));

            Path<LocalDateTime> fechaRespuesta = root.get("fechaRespuestaSunat");
            Path<LocalDateTime> fechaEnvio = root.get("fechaEnvioSunat");
            Path<LocalDateTime> fechaEmision = root.get("fechaEmision");
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = cb.coalesce(fechaRespuesta, fechaEnvio);
                fechaRef = cb.coalesce(fechaRef, fechaEmision);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }

            Join<NotaCredito, ComprobanteVenta> comp = root.join("comprobanteVenta", JoinType.LEFT);

            if (serieFilter != null) {
                predicates.add(cb.equal(cb.upper(root.get("serie")), serieFilter.toUpperCase(Locale.ROOT)));
            }
            if (correlativoFilter != null) {
                predicates.add(cb.equal(root.get("correlativo"), correlativoFilter));
            }
            if (numeroFilter != null) {
                predicates.add(cb.like(cb.lower(root.get("numero")), "%" + numeroFilter + "%"));
            }
            if (receptorDocFilter != null) {
                predicates.add(cb.like(cb.lower(comp.get("receptorNumDoc")), "%" + receptorDocFilter + "%"));
            }
            if (receptorNombreFilter != null) {
                predicates.add(cb.like(cb.lower(comp.get("receptorNombre")), "%" + receptorNombreFilter + "%"));
            }

            if (term != null && !term.isBlank()) {
                String like = "%" + term + "%";
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));
                orPredicates.add(cb.like(cb.lower(comp.get("receptorNombre")), like));
                orPredicates.add(cb.like(cb.lower(comp.get("receptorNumDoc")), like));

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serieValue = parts[0].trim().toUpperCase(Locale.ROOT);
                    String corrRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (corrRaw.isBlank()) {
                        corrRaw = "0";
                    }
                    try {
                        Integer corrValue = Integer.valueOf(corrRaw);
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(root.get("serie")), serieValue),
                                cb.equal(root.get("correlativo"), corrValue)
                        ));
                    } catch (NumberFormatException ignored) {
                        // ignore invalid correlativo
                    }
                }

                predicates.add(cb.or(orPredicates.toArray(new Predicate[0])));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<NotaCredito> page = notaCreditoRepository.findAll(spec, effective);
        List<NotaCreditoSunatAceptadoResponse> content = page.getContent().stream()
                .map(this::mapearAceptadaSunat)
                .collect(Collectors.toList());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public NotaResponse obtener(Long id) {
        NotaCredito nota = notaCreditoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de crédito no encontrada"));
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse guardarBorrador(NotaRequest request) {
        NotaCredito nota = guardar(request, false);
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse emitir(NotaRequest request) {
        NotaCredito nota = guardar(request, true);
        log.info("[NC_EMITIR] notaId={} estado={} sunatEstado={}", nota.getId(), nota.getEstado(), nota.getSunatEstado());
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse emitirPorId(Long id) {
        NotaCredito nota = notaCreditoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de crédito no encontrada"));
        if (nota.getEstado() == EstadoComprobanteNota.EMITIDA) {
            throw new IllegalStateException("La nota ya fue emitida");
        }
        ComprobanteVenta comprobante = lockComprobanteVenta(nota.getComprobanteVenta());
        validarBlindajeNcAnulacion(comprobante, nota.getId());
        validarNotaCreditoSoloFactura(comprobante);
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes emitidos");
        }
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes aceptados por SUNAT");
        }
        aplicarDerivadosNota(nota, comprobante);
        if (isMotivoAnulacionODevolucionTotal(nota.getMotivoCodigo())) {
            validarAnulacionTotal(nota.getMotivoCodigo(), comprobante,
                    nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        }
        validarEmisionNcAnulacion(comprobante, nota);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        if (MOTIVO_ANULACION_RUC.equals(nota.getMotivoCodigo())) {
            log.info("[NC02_EMITIR] notaId={} comprobanteId={}", nota.getId(), comprobante.getId());
        }
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            var numero = siguienteNumeroNotaCredito();
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
            nota.setNumero(numero.getNumero());
        }
        NotaCredito guardada = null;
        for (int intento = 0; intento < MAX_REINTENTOS_NUMERO; intento++) {
            try {
                guardada = notaCreditoRepository.save(nota);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (intento >= MAX_REINTENTOS_NUMERO - 1) {
                    throw new ValidationException(java.util.Map.of("serie", "Número de nota de crédito duplicado, intente nuevamente"));
                }
                var numero = siguienteNumeroNotaCredito();
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
                nota.setNumero(numero.getNumero());
            }
        }
        if (guardada != null) {
            log.info("[SERIES_NOTA] tipo=NOTA_CREDITO serie={} correlativo={} notaId={}",
                    guardada.getSerie(), guardada.getCorrelativo(), guardada.getId());
        }
        return mapearDetalle(guardada);
    }

    @Transactional
    public NotaResponse enviarSunat(Long id) {
        NotaCredito nota = notaCreditoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de crédito no encontrada"));
        ComprobanteVenta comprobante = lockComprobanteVenta(nota.getComprobanteVenta());
        validarBlindajeNcAnulacion(comprobante, nota.getId());
        SunatEstado estadoAnterior = nota.getSunatEstado();
        aplicarDerivadosNota(nota, comprobante);
        if (isMotivoAnulacionODevolucionTotal(nota.getMotivoCodigo())) {
            validarAnulacionTotal(nota.getMotivoCodigo(), comprobante,
                    nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        }
        log.info("[NC_SUNAT_ENVIAR] notaId={} estado={} sunatEstado={}", nota.getId(), nota.getEstado(), nota.getSunatEstado());
        NotaSunatService.SunatNotaResultado resultado = notaSunatService.enviarNotaCredito(nota);
        nota.setSunatEstado(resultado.getSunatEstado());
        nota.setSunatMensaje(resultado.getSunatMensaje());
        nota.setSunatHash(resultado.getSunatHash());
        nota.setSunatTicket(resultado.getSunatTicket());
        nota.setFechaEnvioSunat(resultado.getFechaEnvio());
        nota.setFechaRespuestaSunat(resultado.getFechaRespuesta());
        NotaCredito guardada = notaCreditoRepository.save(nota);
        log.info("[NC_SUNAT_RESULT] notaId={} sunatEstado={}", guardada.getId(), guardada.getSunatEstado());
        boolean esAnulacionSunat = isMotivoAnulacionODevolucionTotal(guardada.getMotivoCodigo());
        boolean esDevolucionItem = "07".equals(guardada.getMotivoCodigo());
        boolean transicionAceptada = estadoAnterior != SunatEstado.ACEPTADA
                && guardada.getSunatEstado() == SunatEstado.ACEPTADA;
        boolean aplicaAnulacion = transicionAceptada
                && esAnulacionSunat
                && guardada.getEstado() == EstadoComprobanteNota.EMITIDA;
        if (aplicaAnulacion) {
            if (comprobante.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA) {
                log.debug("[CV_ANULADO_POR_NC_SKIP] compId={} ncId={} motivo={} sunatEstado={} reason=estado_baja",
                        comprobante.getId(),
                        guardada.getId(),
                        guardada.getMotivoCodigo(),
                        guardada.getSunatEstado());
                throw new ConflictException("No se puede anular por NC: el comprobante ya fue anulado por baja.");
            }
            if (comprobante.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
                log.debug("[CV_ANULADO_POR_NC_SKIP] compId={} ncId={} motivo={} sunatEstado={} reason=ya_anulado",
                        comprobante.getId(),
                        guardada.getId(),
                        guardada.getMotivoCodigo(),
                        guardada.getSunatEstado());
            } else {
                comprobante.setEstado(EstadoComprobanteVenta.ANULADO_POR_NC);
                if (comprobante.getFechaAnulacion() == null) {
                    comprobante.setFechaAnulacion(guardada.getFechaRespuestaSunat() != null
                            ? guardada.getFechaRespuestaSunat()
                            : java.time.LocalDateTime.now());
                }
                Usuario usuario = obtenerUsuarioActual();
                if (comprobante.getAnuladoPor() == null && usuario != null && usuario.getId() != null) {
                    comprobante.setAnuladoPor(crearReferenciaUsuario(usuario.getId()));
                }
                comprobanteVentaRepository.save(comprobante);
                log.info("[CV_ANULADO_POR_NC] compId={} ncId={} motivo={} sunatEstado=ACEPTADA",
                        comprobante.getId(),
                        guardada.getId(),
                        guardada.getMotivoCodigo());
            }
            registrarMovimientosStock(guardada);
            if (MOTIVO_ANULACION_RUC.equals(guardada.getMotivoCodigo())) {
                log.info("[NC02_SUNAT_ACEPTADA] notaId={} comprobanteId={}",
                        guardada.getId(), comprobante.getId());
            }
        } else if (transicionAceptada
                && esDevolucionItem
                && guardada.getEstado() == EstadoComprobanteNota.EMITIDA) {
            registrarMovimientosStock(guardada);
        } else {
            String reason;
            if (!transicionAceptada) {
                reason = "sin_transicion_aceptada";
            } else if (!esAnulacionSunat) {
                reason = "motivo_no_anulacion";
            } else {
                reason = "estado_nc_no_emitida";
            }
            log.debug("[CV_ANULADO_POR_NC_SKIP] compId={} ncId={} motivo={} sunatEstado={} reason={}",
                    comprobante.getId(),
                    guardada.getId(),
                    guardada.getMotivoCodigo(),
                    guardada.getSunatEstado(),
                    reason);
        }
        NotaResponse response = mapearDetalle(guardada);
        response.setSunatWarning(resultado.getWarning());
        return response;
    }

    @Transactional(readOnly = true)
    public List<NotaCreditoDisponibilidadResponse> obtenerDisponibilidad(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Debe seleccionar un comprobante");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findWithDetallesById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        validarNotaCreditoSoloFactura(comprobante);
        if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
            return List.of();
        }
        Map<Long, Integer> vendidos = new HashMap<>();
        Map<Long, BigDecimal> precioOriginal = new HashMap<>();
        for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
            if (det.getProducto() == null || det.getProducto().getId() == null) {
                continue;
            }
            Long productoId = det.getProducto().getId();
            int qty = det.getCantidad() != null ? det.getCantidad() : 0;
            vendidos.merge(productoId, qty, Integer::sum);
            if (det.getPrecioUnitario() != null) {
                precioOriginal.putIfAbsent(productoId, det.getPrecioUnitario());
            }
        }
        Map<Long, Integer> devueltos = obtenerDevueltoAceptadoPorProducto(comprobanteId);
        List<NotaCreditoDisponibilidadResponse> response = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : vendidos.entrySet()) {
            Long productoId = entry.getKey();
            int vendido = entry.getValue();
            int devuelto = devueltos.getOrDefault(productoId, 0);
            int disponible = Math.max(0, vendido - devuelto);
            NotaCreditoDisponibilidadResponse item = new NotaCreditoDisponibilidadResponse();
            item.setProductoId(productoId);
            item.setVendido(vendido);
            item.setDevueltoAceptado(devuelto);
            item.setDisponible(disponible);
            item.setPrecioUnitarioOriginal(precioOriginal.get(productoId));
            response.add(item);
        }
        return response;
    }

    private NotaCredito guardar(NotaRequest request, boolean emitir) {
        if (request == null) {
            throw new IllegalArgumentException("Solicitud inválida");
        }
        if (request.getComprobanteId() == null) {
            throw new IllegalArgumentException("Debe seleccionar un comprobante");
        }
        if (request.getMotivoCodigo() == null || request.getMotivoCodigo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un motivo");
        }
        MotivoNotaCredito motivo = MotivoNotaCredito.fromCodigo(request.getMotivoCodigo())
                .orElseThrow(() -> new IllegalArgumentException("Motivo de nota de crédito inválido"));
        if (request.getMotivoDescripcion() == null || request.getMotivoDescripcion().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar la descripción del motivo");
        }
        boolean esAnulacion = isMotivoAnulacionTotal(motivo.getCodigo());
        boolean esDevolucionTotal = MOTIVO_DEVOLUCION_TOTAL.equals(motivo.getCodigo());
        boolean esCorreccionDescripcion = MOTIVO_CORRECCION_DESCRIPCION.equals(motivo.getCodigo());
        boolean esDescuentoGlobal = MOTIVO_DESCUENTO_GLOBAL.equals(motivo.getCodigo());
        boolean esDescuentoItem = MOTIVO_DESCUENTO_ITEM.equals(motivo.getCodigo());
        boolean esNotificacion = MOTIVO_NOTIFICACION.equals(motivo.getCodigo());
        boolean esDisminucionValor = MOTIVO_DISMINUCION_VALOR.equals(motivo.getCodigo());
        if (esNotificacion) {
            validarDescripcionNotificacion(request.getMotivoDescripcion());
            validarDetallesNotificacion(request.getDetalles());
        }
        if (!esAnulacion && !esDevolucionTotal && !esNotificacion
                && (request.getDetalles() == null || request.getDetalles().isEmpty())) {
            throw new IllegalArgumentException("La nota requiere al menos un detalle");
        }
        ModoNota modo = (esAnulacion || esDevolucionTotal)
                ? ModoNota.GLOBAL
                : deriveModo(motivo.getCodigo(), request.getDetalles());
        if (!esAnulacion && !esDevolucionTotal) {
            validarModoDerivado(motivo.getCodigo(), modo, request.getDetalles());
        }
        if (esCorreccionDescripcion && modo != ModoNota.ITEM) {
            throw new IllegalArgumentException("Motivo 03 requiere aplicación por ítem");
        }
        if (esDescuentoGlobal) {
            modo = ModoNota.GLOBAL;
        }
        if (esDescuentoItem) {
            modo = ModoNota.ITEM;
        }
        if (esDisminucionValor) {
            modo = ModoNota.ITEM;
        }
        if (esNotificacion) {
            modo = ModoNota.GLOBAL;
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findWithDetallesByIdForUpdate(request.getComprobanteId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        validarBlindajeNcAnulacion(comprobante, request.getId());
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes emitidos");
        }
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes aceptados por SUNAT");
        }
        if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA && comprobante.getTipo() != TipoComprobanteVenta.BOLETA) {
            throw new IllegalArgumentException("Tipo de comprobante no válido para nota de crédito");
        }
        validarNotaCreditoSoloFactura(comprobante);
        boolean afectaStock = (esAnulacion || esDevolucionTotal)
                ? true
                : deriveAfectaStock(motivo.getCodigo(), modo, request.getDetalles());
        if (esCorreccionDescripcion || esDescuentoGlobal || esDescuentoItem || esDisminucionValor || esNotificacion) {
            afectaStock = false;
            if (request.getAlmacenId() != null) {
                throw new IllegalArgumentException("No se requiere almacén para este motivo");
            }
        }
        Almacen almacen = null;
        if (!esAnulacion && !esDevolucionTotal && afectaStock) {
            boolean requiereAlmacen = !("07".equals(motivo.getCodigo()) && modo == ModoNota.ITEM);
            if (request.getAlmacenId() != null) {
                almacen = almacenRepository.findById(request.getAlmacenId())
                        .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
            } else if (requiereAlmacen && comprobante.getAlmacen() != null) {
                almacen = comprobante.getAlmacen();
            }
            if (requiereAlmacen && almacen == null) {
                throw new IllegalArgumentException("Debe seleccionar un almacén para el retorno físico");
            }
        }
        boolean esDevolucionItem = !esAnulacion && "07".equals(motivo.getCodigo()) && modo == ModoNota.ITEM;
        Map<Long, Integer> vendidosPorProducto = new HashMap<>();
        Map<Long, ComprobanteVentaDetalle> detalleOriginalNc07PorProducto = new HashMap<>();
        if (esDevolucionItem) {
            if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene detalles para devolución por ítem");
            }
            for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
                if (det.getProducto() == null || det.getProducto().getId() == null) {
                    continue;
                }
                Long productoId = det.getProducto().getId();
                int qty = det.getCantidad() != null ? det.getCantidad() : 0;
                vendidosPorProducto.merge(productoId, qty, Integer::sum);
                detalleOriginalNc07PorProducto.putIfAbsent(productoId, det);
            }
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto para devolución por ítem");
                }
                int vendida = vendidosPorProducto.getOrDefault(detReq.getProductoId(), 0);
                if (detReq.getCantidad() != null && detReq.getCantidad() > vendida) {
                    throw new IllegalArgumentException("Cantidad devuelta supera la cantidad vendida para el producto " + detReq.getProductoId());
                }
                ComprobanteVentaDetalle detVenta = detalleOriginalNc07PorProducto.get(detReq.getProductoId());
                if (detVenta == null || detVenta.getPrecioUnitario() == null) {
                    throw new IllegalArgumentException("Precio unitario original inválido para el producto " + detReq.getProductoId());
                }
            }
            validarDisponibilidadDevolucionItem(request.getDetalles(), vendidosPorProducto,
                    obtenerDevueltoAceptadoPorProducto(comprobante.getId()));
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        NotaCredito nota;
        if (request.getId() != null) {
            nota = notaCreditoRepository.findById(request.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Nota de crédito no encontrada"));
            if (nota.getEstado() != EstadoComprobanteNota.BORRADOR) {
                throw new IllegalStateException("Solo se pueden editar notas en borrador");
            }
            nota.getDetalles().clear();
        } else {
            nota = new NotaCredito();
            nota.setUsuario(crearReferenciaUsuario(usuario.getId()));
        }

        nota.setComprobanteVenta(comprobante);
        nota.setMotivoCodigo(motivo.getCodigo());
        nota.setMotivoDescripcion(request.getMotivoDescripcion().trim());
        nota.setModo(modo);
        nota.setAfectaStock(afectaStock);
        nota.setAlmacen(almacen);
        nota.setEstado(emitir ? EstadoComprobanteNota.EMITIDA : EstadoComprobanteNota.BORRADOR);

        if (emitir && (nota.getSerie() == null || nota.getCorrelativo() == null)) {
            var numero = siguienteNumeroNotaCredito();
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
            nota.setNumero(numero.getNumero());
        }
        if (emitir) {
            validarSerieNotaVsComprobante(nota, comprobante);
        }

        nota.getDetalles().clear();
        if (esAnulacion || esDevolucionTotal) {
            List<NotaCreditoDetalle> detalles = buildDetallesDesdeComprobante(comprobante);
            for (NotaCreditoDetalle det : detalles) {
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            nota.setSubtotal(scale2(comprobante.getSubtotal()));
            nota.setIgv(scale2(comprobante.getIgv()));
            nota.setTotal(scale2(comprobante.getTotal()));
            Totales detalleTotales = calcularTotalesDesdeDetalles(nota.getDetalles());
            validarTotalesDetalleAnulacion(motivo.getCodigo(), nota, detalleTotales);
        } else if (esCorreccionDescripcion) {
            Map<Long, ComprobanteVentaDetalle> detalleOriginalPorProducto = new HashMap<>();
            if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene detalles para la corrección de descripción");
            }
            for (ComprobanteVentaDetalle detVenta : comprobante.getDetalles()) {
                if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
                    continue;
                }
                detalleOriginalPorProducto.putIfAbsent(detVenta.getProducto().getId(), detVenta);
            }
            if (detalleOriginalPorProducto.isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene productos válidos para la corrección de descripción");
            }
            java.util.Set<Long> productosProcesados = new java.util.HashSet<>();
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq == null || detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto");
                }
                if (!productosProcesados.add(detReq.getProductoId())) {
                    throw new IllegalArgumentException("Producto duplicado en el detalle de la nota");
                }
                ComprobanteVentaDetalle detVenta = detalleOriginalPorProducto.get(detReq.getProductoId());
                if (detVenta == null) {
                    throw new IllegalArgumentException("Producto no pertenece al comprobante: " + detReq.getProductoId());
                }
                NotaCreditoDetalle det = buildDetalleCorreccionDescripcion(detReq, detVenta);
                if (det == null) {
                    continue;
                }
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            if (nota.getDetalles().isEmpty()) {
                throw new IllegalArgumentException("Debe modificar al menos una descripción.");
            }
            Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
            if (totales.subtotal.compareTo(BigDecimal.ZERO) != 0
                    || totales.igv.compareTo(BigDecimal.ZERO) != 0
                    || totales.total.compareTo(BigDecimal.ZERO) != 0) {
                throw new IllegalStateException("Motivo 03 requiere totales en cero");
            }
            nota.setSubtotal(scale2(BigDecimal.ZERO));
            nota.setIgv(scale2(BigDecimal.ZERO));
            nota.setTotal(scale2(BigDecimal.ZERO));
        } else if (esDescuentoGlobal) {
            if (request.getDetalles().size() != 1) {
                throw new IllegalArgumentException("El descuento global requiere un único detalle");
            }
            NotaDetalleRequest detReq = request.getDetalles().get(0);
            BigDecimal descuentoTotal = detReq != null ? detReq.getPrecioUnitario() : null;
            validarDetalleDescuentoGlobal(detReq);
            validarDescuentoGlobal(descuentoTotal, comprobante);
            BigDecimal igvPorcentaje = resolveIgvPorcentajeComprobante(comprobante);
            DescuentoTotales totales = calcularTotalesDescuentoGlobal(descuentoTotal, igvPorcentaje);
            NotaCreditoDetalle det = buildDetalleDescuentoGlobal(totales, igvPorcentaje);
            det.setNotaCredito(nota);
            nota.getDetalles().add(det);
            nota.setSubtotal(scale2(totales.subtotal));
            nota.setIgv(scale2(totales.igv));
            nota.setTotal(scale2(totales.total));
        } else if (esDescuentoItem) {
            if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene detalles para el descuento por ítem");
            }
            Map<Long, List<ComprobanteVentaDetalle>> detalleOriginalPorProducto = new HashMap<>();
            for (ComprobanteVentaDetalle detVenta : comprobante.getDetalles()) {
                if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
                    continue;
                }
                detalleOriginalPorProducto
                        .computeIfAbsent(detVenta.getProducto().getId(), key -> new ArrayList<>())
                        .add(detVenta);
            }
            if (detalleOriginalPorProducto.isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene productos válidos para el descuento por ítem");
            }
            Map<Long, Integer> detalleIndex = new HashMap<>();
            int descuentosAplicados = 0;
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq == null || detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto");
                }
                List<ComprobanteVentaDetalle> originales = detalleOriginalPorProducto.get(detReq.getProductoId());
                if (originales == null || originales.isEmpty()) {
                    throw new IllegalArgumentException("Producto no pertenece al comprobante: " + detReq.getProductoId());
                }
                int idx = detalleIndex.getOrDefault(detReq.getProductoId(), 0);
                if (idx >= originales.size()) {
                    throw new IllegalArgumentException("Producto duplicado en el detalle de la nota");
                }
                detalleIndex.put(detReq.getProductoId(), idx + 1);
                ComprobanteVentaDetalle detVenta = originales.get(idx);
                NotaCreditoDetalle det = buildDetalleDescuentoItem(detReq, detVenta);
                if (det == null) {
                    continue;
                }
                descuentosAplicados++;
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            if (descuentosAplicados <= 0) {
                throw new IllegalArgumentException("Debe ingresar al menos un descuento por ítem.");
            }
            Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
            nota.setSubtotal(totales.subtotal);
            nota.setIgv(totales.igv);
            nota.setTotal(totales.total);
        } else if (esDisminucionValor) {
            if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene detalles para la disminucion de valor");
            }
            Map<Long, List<ComprobanteVentaDetalle>> detalleOriginalPorProducto = new HashMap<>();
            for (ComprobanteVentaDetalle detVenta : comprobante.getDetalles()) {
                if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
                    continue;
                }
                detalleOriginalPorProducto
                        .computeIfAbsent(detVenta.getProducto().getId(), key -> new ArrayList<>())
                        .add(detVenta);
            }
            if (detalleOriginalPorProducto.isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene productos validos para la disminucion de valor");
            }
            Map<Long, Integer> detalleIndex = new HashMap<>();
            int disminucionesAplicadas = 0;
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq == null || detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto");
                }
                List<ComprobanteVentaDetalle> originales = detalleOriginalPorProducto.get(detReq.getProductoId());
                if (originales == null || originales.isEmpty()) {
                    throw new IllegalArgumentException("Producto no pertenece al comprobante: " + detReq.getProductoId());
                }
                int idx = detalleIndex.getOrDefault(detReq.getProductoId(), 0);
                if (idx >= originales.size()) {
                    throw new IllegalArgumentException("Producto duplicado en el detalle de la nota");
                }
                detalleIndex.put(detReq.getProductoId(), idx + 1);
                ComprobanteVentaDetalle detVenta = originales.get(idx);
                NotaCreditoDetalle det = buildDetalleDisminucionValor(detReq, detVenta);
                if (det == null) {
                    continue;
                }
                disminucionesAplicadas++;
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            if (disminucionesAplicadas <= 0) {
                throw new IllegalArgumentException("Debe ingresar al menos una disminucion de valor por item.");
            }
            Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
            nota.setSubtotal(totales.subtotal);
            nota.setIgv(totales.igv);
            nota.setTotal(totales.total);
        } else if (esNotificacion) {
            NotaCreditoDetalle det = buildDetalleNotificacion(nota.getMotivoDescripcion());
            det.setNotaCredito(nota);
            nota.getDetalles().add(det);
            BigDecimal cero = new BigDecimal("0.00");
            nota.setSubtotal(cero);
            nota.setIgv(cero);
            nota.setTotal(cero);
        } else if (esDevolucionItem) {
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq == null || detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto para devolución por ítem");
                }
                ComprobanteVentaDetalle detVenta = detalleOriginalNc07PorProducto.get(detReq.getProductoId());
                if (detVenta == null) {
                    throw new IllegalArgumentException("Producto no pertenece al comprobante: " + detReq.getProductoId());
                }
                NotaCreditoDetalle det = buildDetalleDevolucionItem(detReq, detVenta);
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
            nota.setSubtotal(totales.subtotal);
            nota.setIgv(totales.igv);
            nota.setTotal(totales.total);
        } else {
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                NotaCreditoDetalle det = buildDetalle(detReq, modo, null);
                det.setNotaCredito(nota);
                nota.getDetalles().add(det);
            }
            Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
            nota.setSubtotal(totales.subtotal);
            nota.setIgv(totales.igv);
            nota.setTotal(totales.total);
        }
        if (esAnulacion) {
            validarAnulacionTotal(motivo.getCodigo(), comprobante,
                    nota.getSubtotal(), nota.getIgv(), nota.getTotal());
            if (!emitir && existeOtraNcEmitidaOAceptada(comprobante.getId(), request.getId())) {
                throw new ConflictException(resolveMsgOtraNc(motivo.getCodigo()));
            }
            if (MOTIVO_ANULACION_RUC.equals(motivo.getCodigo())) {
                log.info("[NC02_GUARDAR] comprobanteId={} notaId={} emitir={}",
                        comprobante.getId(), nota.getId(), emitir);
            }
        } else if (esDevolucionTotal) {
            validarAnulacionTotal(motivo.getCodigo(), comprobante,
                    nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        }
        if (emitir) {
            validarEmisionNcAnulacion(comprobante, nota);
        }

        NotaCredito guardada;
        if (emitir) {
            guardada = null;
            for (int intento = 0; intento < MAX_REINTENTOS_NUMERO; intento++) {
                try {
                    guardada = notaCreditoRepository.save(nota);
                    break;
                } catch (DataIntegrityViolationException ex) {
                    if (intento >= MAX_REINTENTOS_NUMERO - 1) {
                        throw new ValidationException(java.util.Map.of("serie", "Número de nota de crédito duplicado, intente nuevamente"));
                    }
                    var numero = siguienteNumeroNotaCredito();
                    nota.setSerie(numero.getSerie());
                    nota.setCorrelativo(numero.getCorrelativo());
                    nota.setNumero(numero.getNumero());
                }
            }
        } else {
            guardada = notaCreditoRepository.save(nota);
        }
        if (emitir && guardada != null) {
            log.info("[SERIES_NOTA] tipo=NOTA_CREDITO serie={} correlativo={} notaId={}",
                    guardada.getSerie(), guardada.getCorrelativo(), guardada.getId());
        }

        return guardada;
    }

    private Map<Long, Integer> obtenerDevueltoAceptadoPorProducto(Long comprobanteId) {
        Map<Long, Integer> devueltos = new HashMap<>();
        for (NotaCreditoDetalleRepository.DevueltoPorProducto row : notaCreditoDetalleRepository
                .sumDevueltoAceptadoPorProducto(comprobanteId)) {
            if (row == null || row.getProductoId() == null) {
                continue;
            }
            devueltos.put(row.getProductoId(), row.getCantidad() != null ? row.getCantidad() : 0);
        }
        return devueltos;
    }

    private void validarDisponibilidadDevolucionItem(List<NotaDetalleRequest> detalles,
            Map<Long, Integer> vendidosPorProducto,
            Map<Long, Integer> devueltosAceptados) {
        Map<Long, Integer> solicitados = new HashMap<>();
        for (NotaDetalleRequest det : detalles) {
            if (det == null || det.getProductoId() == null) {
                continue;
            }
            int qty = det.getCantidad() != null ? det.getCantidad() : 0;
            solicitados.merge(det.getProductoId(), qty, Integer::sum);
        }
        boolean algunoDisponible = false;
        for (Map.Entry<Long, Integer> entry : vendidosPorProducto.entrySet()) {
            Long productoId = entry.getKey();
            int vendido = entry.getValue();
            int devuelto = devueltosAceptados.getOrDefault(productoId, 0);
            int disponible = vendido - devuelto;
            if (disponible > 0) {
                algunoDisponible = true;
                break;
            }
        }
        if (!algunoDisponible) {
            throw new IllegalStateException("No hay disponibilidad para devolución por ítem en este comprobante");
        }
        for (Map.Entry<Long, Integer> entry : solicitados.entrySet()) {
            Long productoId = entry.getKey();
            int solicitado = entry.getValue();
            int vendido = vendidosPorProducto.getOrDefault(productoId, 0);
            int devuelto = devueltosAceptados.getOrDefault(productoId, 0);
            int disponible = vendido - devuelto;
            if (disponible <= 0) {
                throw new IllegalArgumentException("No hay disponibilidad para devolver el producto " + productoId);
            }
            if (solicitado > disponible) {
                throw new IllegalArgumentException("Cantidad devuelta supera la disponibilidad para el producto " + productoId);
            }
        }
    }

    private void validarDescripcionNotificacion(String mensaje) {
        if (mensaje == null || mensaje.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar el mensaje de notificacion");
        }
        int len = mensaje.trim().length();
        if (len > MAX_NOTIFICACION_LEN) {
            throw new IllegalArgumentException("El mensaje de notificacion supera " + MAX_NOTIFICACION_LEN + " caracteres");
        }
    }

    private void validarDetallesNotificacion(List<NotaDetalleRequest> detalles) {
        if (detalles == null || detalles.isEmpty()) {
            return;
        }
        if (detalles.size() > 1) {
            throw new IllegalArgumentException("La notificacion solo admite una linea informativa");
        }
        NotaDetalleRequest det = detalles.get(0);
        if (det == null) {
            return;
        }
        if (det.getProductoId() != null) {
            throw new IllegalArgumentException("No se permite producto en una notificacion");
        }
        if (det.getCantidad() != null && det.getCantidad() != 1) {
            throw new IllegalArgumentException("La cantidad debe ser 1 en una notificacion");
        }
        if (det.getPrecioUnitario() != null && det.getPrecioUnitario().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("El precio unitario debe ser 0 en una notificacion");
        }
    }

    private NotaCreditoDetalle buildDetalle(NotaDetalleRequest detReq, ModoNota modo, BigDecimal precioUnitarioOverride) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detReq.getCantidad() == null || detReq.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        BigDecimal precioUnitario = precioUnitarioOverride != null ? precioUnitarioOverride : detReq.getPrecioUnitario();
        if (precioUnitario == null) {
            throw new IllegalArgumentException("El precio unitario es obligatorio");
        }

        Producto producto = null;
        if (detReq.getProductoId() != null) {
            producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
        }
        if (modo == ModoNota.ITEM && producto == null) {
            throw new IllegalArgumentException("El detalle debe contener un producto válido");
        }
        if (producto == null && (detReq.getDescripcion() == null || detReq.getDescripcion().isBlank())) {
            throw new IllegalArgumentException("El detalle requiere una descripción");
        }

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(producto);
        String descripcion = detReq.getDescripcion();
        if ((descripcion == null || descripcion.isBlank()) && producto != null) {
            descripcion = producto.getNombre();
        }
        det.setDescripcion(descripcion != null ? descripcion.trim() : null);
        det.setCantidad(detReq.getCantidad());
        det.setPrecioUnitario(precioUnitario);
        LineaTotales linea = calcularLinea(precioUnitario, detReq.getCantidad(), det.getProducto());
        det.setSubtotalItem(linea.subtotalItem);
        det.setIgvItem(linea.igvItem);
        det.setTotalItem(linea.totalItem);
        det.setIgvPorcentaje(linea.igvPorcentaje);
        det.setPrecioIncluyeIgv(linea.precioIncluyeIgv);
        det.setTotal(linea.subtotalItem);
        return det;
    }

    private NotaCreditoDetalle buildDetalle(NotaDetalleRequest detReq, ModoNota modo) {
        return buildDetalle(detReq, modo, null);
    }

    private NotaCreditoDetalle buildDetalleDevolucionItem(NotaDetalleRequest detReq, ComprobanteVentaDetalle detVenta) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detReq.getCantidad() == null || detReq.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
            throw new IllegalArgumentException("Detalle inválido: producto no pertenece al comprobante");
        }
        Integer cantidadOriginal = detVenta.getCantidad();
        if (cantidadOriginal == null || cantidadOriginal <= 0) {
            throw new IllegalArgumentException("Cantidad original inválida para el producto " + detVenta.getProducto().getId());
        }
        if (detReq.getCantidad() > cantidadOriginal) {
            throw new IllegalArgumentException("Cantidad devuelta supera la cantidad vendida para el producto " + detVenta.getProducto().getId());
        }
        BigDecimal precioUnitarioOriginal = detVenta.getPrecioUnitario();
        if (precioUnitarioOriginal == null) {
            throw new IllegalArgumentException("Precio unitario original inválido para el producto " + detVenta.getProducto().getId());
        }
        BigDecimal igvPorcentaje = detVenta.getIgvPorcentaje();
        if (igvPorcentaje == null) {
            igvPorcentaje = resolveIgvPorcentaje(detVenta.getProducto());
        }
        boolean incluyeIgv = Boolean.TRUE.equals(detVenta.getPrecioIncluyeIgv());

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(detVenta.getProducto());
        String descripcion = detReq.getDescripcion();
        if (descripcion == null || descripcion.isBlank()) {
            descripcion = detVenta.getProducto().getNombre();
        }
        det.setDescripcion(descripcion != null ? descripcion.trim() : null);
        det.setCantidad(detReq.getCantidad());
        det.setPrecioUnitario(precioUnitarioOriginal);
        LineaTotales linea = calcularLinea(precioUnitarioOriginal, detReq.getCantidad(), igvPorcentaje, incluyeIgv);
        det.setSubtotalItem(linea.subtotalItem);
        det.setIgvItem(linea.igvItem);
        det.setTotalItem(linea.totalItem);
        det.setIgvPorcentaje(linea.igvPorcentaje);
        det.setPrecioIncluyeIgv(linea.precioIncluyeIgv);
        det.setTotal(linea.subtotalItem);
        return det;
    }

    private NotaCreditoDetalle buildDetalleNotificacion(String mensaje) {
        NotaCreditoDetalle det = new NotaCreditoDetalle();
        BigDecimal cero = new BigDecimal("0.00");
        det.setProducto(null);
        det.setDescripcion(resolveDescripcionNotificacion(mensaje));
        det.setCantidad(1);
        det.setPrecioUnitario(cero);
        det.setSubtotalItem(cero);
        det.setIgvItem(cero);
        det.setTotalItem(cero);
        det.setIgvPorcentaje(BigDecimal.ZERO);
        det.setPrecioIncluyeIgv(Boolean.FALSE);
        det.setTotal(cero);
        return det;
    }

    private NotaCreditoDetalle buildDetalleCorreccionDescripcion(NotaDetalleRequest detReq, ComprobanteVentaDetalle detVenta) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        Long productoId = detReq.getProductoId();
        if (productoId == null) {
            throw new IllegalArgumentException("Detalle inválido: falta producto");
        }
        if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
            throw new IllegalArgumentException("Detalle inválido: producto no pertenece al comprobante");
        }
        Integer cantidadOriginal = detVenta.getCantidad();
        if (cantidadOriginal == null || cantidadOriginal <= 0) {
            throw new IllegalArgumentException("Cantidad original inválida para el producto " + productoId);
        }
        if (detReq.getCantidad() != null && !detReq.getCantidad().equals(cantidadOriginal)) {
            throw new IllegalArgumentException("No se permite modificar la cantidad del producto " + productoId);
        }
        BigDecimal precioOriginal = detVenta.getPrecioUnitario();
        if (precioOriginal == null) {
            throw new IllegalArgumentException("Precio unitario original inválido para el producto " + productoId);
        }
        if (detReq.getPrecioUnitario() != null && !equalsWithTolerance(precioOriginal, detReq.getPrecioUnitario())) {
            throw new IllegalArgumentException("No se permite modificar el precio unitario del producto " + productoId);
        }

        String descripcionNueva = detReq.getDescripcion() != null ? detReq.getDescripcion().trim() : "";
        String descripcionOriginal = resolveDescripcionOriginal(detVenta);
        if (descripcionNueva.isBlank()
                || (descripcionOriginal != null && !descripcionOriginal.isBlank()
                && descripcionOriginal.trim().equalsIgnoreCase(descripcionNueva))) {
            return null;
        }

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(detVenta.getProducto());
        det.setDescripcion(descripcionNueva);
        det.setCantidad(cantidadOriginal);
        det.setPrecioUnitario(precioOriginal);
        BigDecimal cero = new BigDecimal("0.00");
        det.setSubtotalItem(cero);
        det.setIgvItem(cero);
        det.setTotalItem(cero);
        BigDecimal igvPorcentaje = detVenta.getIgvPorcentaje();
        if (igvPorcentaje == null) {
            igvPorcentaje = resolveIgvPorcentaje(detVenta.getProducto());
        }
        det.setIgvPorcentaje(igvPorcentaje);
        Boolean precioIncluyeIgv = detVenta.getPrecioIncluyeIgv();
        det.setPrecioIncluyeIgv(precioIncluyeIgv != null ? precioIncluyeIgv : Boolean.FALSE);
        det.setTotal(cero);
        return det;
    }

    private NotaCreditoDetalle buildDetalleDescuentoItem(NotaDetalleRequest detReq, ComprobanteVentaDetalle detVenta) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
            throw new IllegalArgumentException("Detalle inválido: producto no pertenece al comprobante");
        }
        Long productoId = detVenta.getProducto().getId();
        Integer cantidadOriginal = detVenta.getCantidad();
        if (cantidadOriginal == null || cantidadOriginal <= 0) {
            throw new IllegalArgumentException("Cantidad original inválida para el producto " + productoId);
        }
        if (detReq.getCantidad() != null && !detReq.getCantidad().equals(cantidadOriginal)) {
            throw new IllegalArgumentException("No se permite modificar la cantidad del producto " + productoId);
        }
        BigDecimal totalOriginal = resolveTotalOriginalLinea(detVenta);
        if (totalOriginal == null || totalOriginal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total original inválido para el producto " + productoId);
        }
        BigDecimal descuento = detReq.getPrecioUnitario() != null ? detReq.getPrecioUnitario() : BigDecimal.ZERO;
        if (descuento.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El descuento por ítem no puede ser negativo");
        }
        BigDecimal descuentoScaled = scale2(descuento);
        BigDecimal diff = descuentoScaled.subtract(totalOriginal);
        if (diff.compareTo(new BigDecimal("0.01")) > 0) {
            throw new IllegalArgumentException("El descuento supera el total original del producto " + productoId);
        }
        if (descuentoScaled.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        BigDecimal igvPorcentaje = detVenta.getIgvPorcentaje();
        if (igvPorcentaje == null) {
            igvPorcentaje = resolveIgvPorcentaje(detVenta.getProducto());
        }
        BigDecimal subtotalDescuento;
        BigDecimal igvDescuento;
        if (igvPorcentaje.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal factor = BigDecimal.ONE.add(igvPorcentaje.divide(new BigDecimal("100.00"), 4, RoundingMode.HALF_UP));
            subtotalDescuento = descuentoScaled.divide(factor, 2, RoundingMode.HALF_UP);
            igvDescuento = descuentoScaled.subtract(subtotalDescuento).setScale(2, RoundingMode.HALF_UP);
        } else {
            subtotalDescuento = descuentoScaled;
            igvDescuento = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal precioUnitarioNuevo = subtotalDescuento
                .divide(BigDecimal.valueOf(cantidadOriginal), 2, RoundingMode.HALF_UP);

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(detVenta.getProducto());
        String descripcion = detVenta.getProducto().getNombre();
        det.setDescripcion(descripcion != null ? descripcion.trim() : null);
        det.setCantidad(cantidadOriginal);
        det.setPrecioUnitario(precioUnitarioNuevo);
        det.setSubtotalItem(subtotalDescuento);
        det.setIgvItem(igvDescuento);
        det.setTotalItem(descuentoScaled);
        det.setIgvPorcentaje(igvPorcentaje.setScale(2, RoundingMode.HALF_UP));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(descuentoScaled);
        return det;
    }

    private NotaCreditoDetalle buildDetalleDisminucionValor(NotaDetalleRequest detReq, ComprobanteVentaDetalle detVenta) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detVenta == null || detVenta.getProducto() == null || detVenta.getProducto().getId() == null) {
            throw new IllegalArgumentException("Detalle inválido: producto no pertenece al comprobante");
        }
        Long productoId = detVenta.getProducto().getId();
        Integer cantidadOriginal = detVenta.getCantidad();
        if (cantidadOriginal == null || cantidadOriginal <= 0) {
            throw new IllegalArgumentException("Cantidad original inválida para el producto " + productoId);
        }
        if (detReq.getCantidad() != null && !detReq.getCantidad().equals(cantidadOriginal)) {
            throw new IllegalArgumentException("No se permite modificar la cantidad del producto " + productoId);
        }
        BigDecimal totalOriginal = resolveTotalOriginalLinea(detVenta);
        if (totalOriginal == null || totalOriginal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total original inválido para el producto " + productoId);
        }
        BigDecimal disminucion = detReq.getPrecioUnitario() != null ? detReq.getPrecioUnitario() : BigDecimal.ZERO;
        if (disminucion.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La disminucion de valor no puede ser negativa");
        }
        BigDecimal disminucionScaled = scale2(disminucion);
        BigDecimal diff = disminucionScaled.subtract(totalOriginal);
        if (diff.compareTo(new BigDecimal("0.01")) > 0) {
            throw new IllegalArgumentException("La disminucion supera el total original del producto " + productoId);
        }
        if (disminucionScaled.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        BigDecimal igvPorcentaje = detVenta.getIgvPorcentaje();
        if (igvPorcentaje == null) {
            igvPorcentaje = resolveIgvPorcentaje(detVenta.getProducto());
        }
        BigDecimal subtotalDisminucion;
        BigDecimal igvDisminucion;
        if (igvPorcentaje.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal factor = BigDecimal.ONE.add(igvPorcentaje.divide(new BigDecimal("100.00"), 4, RoundingMode.HALF_UP));
            subtotalDisminucion = disminucionScaled.divide(factor, 2, RoundingMode.HALF_UP);
            igvDisminucion = disminucionScaled.subtract(subtotalDisminucion).setScale(2, RoundingMode.HALF_UP);
        } else {
            subtotalDisminucion = disminucionScaled;
            igvDisminucion = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal precioUnitarioNuevo = subtotalDisminucion
                .divide(BigDecimal.valueOf(cantidadOriginal), 2, RoundingMode.HALF_UP);

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(detVenta.getProducto());
        String descripcion = detVenta.getProducto().getNombre();
        det.setDescripcion(descripcion != null ? descripcion.trim() : null);
        det.setCantidad(cantidadOriginal);
        det.setPrecioUnitario(precioUnitarioNuevo);
        det.setSubtotalItem(subtotalDisminucion);
        det.setIgvItem(igvDisminucion);
        det.setTotalItem(disminucionScaled);
        det.setIgvPorcentaje(igvPorcentaje.setScale(2, RoundingMode.HALF_UP));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(disminucionScaled);
        return det;
    }

    private BigDecimal resolveTotalOriginalLinea(ComprobanteVentaDetalle detVenta) {
        if (detVenta == null) {
            return null;
        }
        if (detVenta.getTotalItem() != null) {
            return scale2(detVenta.getTotalItem());
        }
        BigDecimal subtotal = detVenta.getSubtotalItem();
        BigDecimal igv = detVenta.getIgvItem();
        if (subtotal != null && igv != null) {
            return scale2(subtotal.add(igv));
        }
        if (detVenta.getPrecioUnitario() != null && detVenta.getCantidad() != null) {
            LineaTotales linea = calcularLinea(detVenta.getPrecioUnitario(), detVenta.getCantidad(), detVenta.getProducto());
            return scale2(linea.totalItem);
        }
        return null;
    }
    private String resolveDescripcionOriginal(ComprobanteVentaDetalle detVenta) {
        if (detVenta == null) {
            return null;
        }
        Producto producto = detVenta.getProducto();
        if (producto != null && producto.getNombre() != null) {
            return producto.getNombre().trim();
        }
        return null;
    }

    private String resolveDescripcionNotificacion(String mensaje) {
        if (mensaje == null) {
            return "NOTIFICACION";
        }
        String trimmed = mensaje.trim();
        return trimmed.isEmpty() ? "NOTIFICACION" : trimmed;
    }

    private void validarDetalleDescuentoGlobal(NotaDetalleRequest detReq) {
        if (detReq == null) {
            throw new IllegalArgumentException("Debe ingresar el monto de descuento");
        }
        if (detReq.getProductoId() != null) {
            throw new IllegalArgumentException("No se permite producto en descuento global");
        }
        if (detReq.getCantidad() != null && detReq.getCantidad() != 1) {
            throw new IllegalArgumentException("Cantidad inválida para descuento global");
        }
        if (detReq.getPrecioUnitario() == null) {
            throw new IllegalArgumentException("Debe ingresar el monto de descuento");
        }
    }

    private void validarDescuentoGlobal(BigDecimal descuentoTotal, ComprobanteVenta comprobante) {
        if (descuentoTotal == null) {
            throw new IllegalArgumentException("Debe ingresar el monto de descuento");
        }
        BigDecimal descuento = scale2(descuentoTotal);
        if (descuento == null || descuento.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El descuento debe ser mayor a cero");
        }
        BigDecimal totalComp = comprobante != null ? scale2(comprobante.getTotal()) : null;
        if (totalComp == null) {
            throw new IllegalArgumentException("No se pudo validar el total del comprobante");
        }
        BigDecimal diff = descuento.subtract(totalComp);
        if (diff.compareTo(new BigDecimal("0.01")) > 0) {
            throw new IllegalArgumentException("El descuento no puede superar el total del comprobante");
        }
    }

    private BigDecimal resolveIgvPorcentajeComprobante(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getDetalles() == null) {
            return IGV_PORCENTAJE;
        }
        for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
            if (det == null) {
                continue;
            }
            BigDecimal porcentaje = det.getIgvPorcentaje();
            if (porcentaje != null) {
                return porcentaje;
            }
        }
        return IGV_PORCENTAJE;
    }

    private DescuentoTotales calcularTotalesDescuentoGlobal(BigDecimal totalDescuento, BigDecimal igvPorcentaje) {
        BigDecimal total = scale2(totalDescuento);
        BigDecimal porcentaje = igvPorcentaje != null ? igvPorcentaje : IGV_PORCENTAJE;
        if (total == null) {
            return new DescuentoTotales(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        if (porcentaje.compareTo(BigDecimal.ZERO) <= 0) {
            return new DescuentoTotales(total, BigDecimal.ZERO, total);
        }
        BigDecimal factor = BigDecimal.ONE.add(porcentaje.divide(new BigDecimal("100.00"), 4, RoundingMode.HALF_UP));
        BigDecimal subtotal = total.divide(factor, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        return new DescuentoTotales(subtotal, igv, total);
    }

    private NotaCreditoDetalle buildDetalleDescuentoGlobal(DescuentoTotales totales, BigDecimal igvPorcentaje) {
        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(null);
        det.setDescripcion(DESCRIPCION_DESCUENTO_GLOBAL);
        det.setCantidad(1);
        BigDecimal total = totales != null ? totales.total : BigDecimal.ZERO;
        det.setPrecioUnitario(scale2(total));
        det.setSubtotalItem(totales != null ? totales.subtotal : BigDecimal.ZERO);
        det.setIgvItem(totales != null ? totales.igv : BigDecimal.ZERO);
        det.setTotalItem(scale2(total));
        BigDecimal porcentaje = igvPorcentaje != null ? igvPorcentaje : IGV_PORCENTAJE;
        det.setIgvPorcentaje(porcentaje.setScale(2, RoundingMode.HALF_UP));
        det.setPrecioIncluyeIgv(true);
        det.setTotal(totales != null ? totales.subtotal : BigDecimal.ZERO);
        return det;
    }

    private List<NotaCreditoDetalle> buildDetallesDesdeComprobante(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
            throw new IllegalStateException("El comprobante no tiene detalles para la anulación total");
        }
        List<NotaCreditoDetalle> detalles = new ArrayList<>();
        for (ComprobanteVentaDetalle detVenta : comprobante.getDetalles()) {
            if (detVenta == null) {
                continue;
            }
            Producto producto = detVenta.getProducto();
            if (producto == null || producto.getId() == null) {
                throw new IllegalStateException("Detalle de comprobante sin producto válido");
            }
            NotaCreditoDetalle det = new NotaCreditoDetalle();
            det.setProducto(producto);
            String descripcion = producto.getNombre();
            det.setDescripcion(descripcion != null ? descripcion.trim() : null);
            det.setCantidad(detVenta.getCantidad());
            det.setPrecioUnitario(detVenta.getPrecioUnitario());

            BigDecimal subtotalItem = detVenta.getSubtotalItem();
            BigDecimal igvItem = detVenta.getIgvItem();
            BigDecimal totalItem = detVenta.getTotalItem();
            BigDecimal igvPorcentaje = detVenta.getIgvPorcentaje();
            Boolean precioIncluyeIgv = detVenta.getPrecioIncluyeIgv();
            if (subtotalItem == null || igvItem == null || totalItem == null || igvPorcentaje == null || precioIncluyeIgv == null) {
                LineaTotales linea = calcularLinea(detVenta.getPrecioUnitario(), detVenta.getCantidad(), producto);
                subtotalItem = linea.subtotalItem;
                igvItem = linea.igvItem;
                totalItem = linea.totalItem;
                igvPorcentaje = linea.igvPorcentaje;
                precioIncluyeIgv = linea.precioIncluyeIgv;
            }
            det.setSubtotalItem(subtotalItem);
            det.setIgvItem(igvItem);
            det.setTotalItem(totalItem);
            det.setIgvPorcentaje(igvPorcentaje);
            det.setPrecioIncluyeIgv(precioIncluyeIgv);

            BigDecimal total = detVenta.getTotal();
            det.setTotal(total != null ? total : subtotalItem);
            detalles.add(det);
        }
        return detalles;
    }

    private Totales calcularTotalesDesdeDetalles(List<NotaCreditoDetalle> detalles) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        for (NotaCreditoDetalle det : detalles) {
            if (det == null) {
                continue;
            }
            subtotal = subtotal.add(det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO);
            igv = igv.add(det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO);
        }
        BigDecimal total = subtotal.add(igv).setScale(2, RoundingMode.HALF_UP);
        return new Totales(subtotal, igv, total);
    }

    private LineaTotales calcularLinea(BigDecimal precioUnitario, Integer cantidad, Producto producto) {
        BigDecimal porcentaje = resolveIgvPorcentaje(producto);
        return calcularLinea(precioUnitario, cantidad, porcentaje, false);
    }

    private LineaTotales calcularLinea(BigDecimal precioUnitario, Integer cantidad,
                                       BigDecimal igvPorcentaje, boolean incluyeIgv) {
        BigDecimal porcentaje = igvPorcentaje != null ? igvPorcentaje : IGV_PORCENTAJE;
        BigDecimal base = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotalItem;
        BigDecimal igvItem;
        BigDecimal totalItem;
        if (incluyeIgv && porcentaje.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal factor = BigDecimal.ONE.add(porcentaje.divide(new BigDecimal("100.00"), 4, RoundingMode.HALF_UP));
            subtotalItem = base.divide(factor, 2, RoundingMode.HALF_UP);
            igvItem = base.subtract(subtotalItem).setScale(2, RoundingMode.HALF_UP);
            totalItem = base;
        } else {
            subtotalItem = base;
            if (porcentaje.compareTo(BigDecimal.ZERO) > 0) {
                igvItem = base.multiply(porcentaje).divide(new BigDecimal("100.00"), 2, RoundingMode.HALF_UP);
            } else {
                igvItem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            totalItem = subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
        }
        return new LineaTotales(subtotalItem, igvItem, totalItem, porcentaje, incluyeIgv);
    }

    private BigDecimal resolveIgvPorcentaje(Producto producto) {
        if (producto == null) {
            return IGV_PORCENTAJE;
        }
        if (producto.getTipoIgv() == TipoIgv.INAFECTO) {
            return BigDecimal.ZERO;
        }
        if (producto.getTipoIgv() == TipoIgv.EXONERADO) {
            return BigDecimal.ZERO;
        }
        Boolean afecto = producto.getAfectoIgv();
        if (afecto != null && !afecto) {
            return BigDecimal.ZERO;
        }
        return IGV_PORCENTAJE;
    }

    private void registrarMovimientosStock(NotaCredito nota) {
        if (nota == null || nota.getId() == null) {
            return;
        }
        String motivoCodigo = normalizarMotivoCodigo(nota.getMotivoCodigo());
        boolean esDevolucionItem = "07".equals(motivoCodigo) && nota.getModo() == ModoNota.ITEM;
        if (!isMotivoAnulacionODevolucionTotal(motivoCodigo) && !esDevolucionItem) {
            return;
        }
        if (!Boolean.TRUE.equals(nota.getAfectaStock())) {
            return;
        }
        validarTiposMovimientoStock();
        Long comprobanteId = nota.getComprobanteVenta() != null ? nota.getComprobanteVenta().getId() : null;
        boolean existePorNota = movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoId(
                nota.getId(), TIPO_MOVIMIENTO_ANULACION_VENTA_ID);
        boolean existePorComp = !esDevolucionItem && comprobanteId != null && movimientoStockRepository
                .existsByComprobanteVentaIdAndTipoMovimientoId(comprobanteId, TIPO_MOVIMIENTO_ANULACION_VENTA_ID);
        if (existePorNota || existePorComp) {
            log.warn("[NC_STOCK] Movimiento ya registrado notaId={} compId={} tipoMov={}",
                    nota.getId(), comprobanteId, TIPO_MOVIMIENTO_ANULACION_VENTA_ID);
            return;
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return;
        }
        boolean usarAlmacenPorProducto = esDevolucionItem || isMotivoAnulacionODevolucionTotal(motivoCodigo);
        Long almacenFallbackId = nota.getAlmacen() != null ? nota.getAlmacen().getId() : null;
        if (almacenFallbackId == null && nota.getComprobanteVenta() != null && nota.getComprobanteVenta().getAlmacen() != null) {
            almacenFallbackId = nota.getComprobanteVenta().getAlmacen().getId();
        }
        Long tipoMovimientoId = resolveTipoMovimientoDevolucion();
        String notaLabel = buildNumeroNota(nota);
        String comprobanteLabel = resolverNumeroComprobante(nota.getComprobanteVenta());
        List<com.factura.sistemafactura.entity.almacen.MovimientoStock> movimientosVenta = nota.getComprobanteVenta() != null
                ? movimientoStockRepository.findByComprobanteVentaId(nota.getComprobanteVenta().getId())
                : List.of();
        List<com.factura.sistemafactura.entity.almacen.MovimientoStock> salidasVenta = movimientosVenta.stream()
                .filter(mov -> mov.getEstado() == EstadoMovimiento.APROBADO)
                .filter(mov -> mov.getTipoMovimiento() != null
                        && TIPO_MOVIMIENTO_SALIDA_VENTA_ID.equals(mov.getTipoMovimiento().getId()))
                .sorted((a, b) -> {
                    int cmp = b.getFechaMovimiento().compareTo(a.getFechaMovimiento());
                    if (cmp != 0) return cmp;
                    Long aId = a.getId() != null ? a.getId() : 0L;
                    Long bId = b.getId() != null ? b.getId() : 0L;
                    return bId.compareTo(aId);
                })
                .collect(Collectors.toList());
        java.util.Map<Long, Integer> vendidosPorProducto = new java.util.HashMap<>();
        java.util.Map<Long, Long> almacenPorProducto = new java.util.HashMap<>();
        java.util.Map<Long, String> almacenNombrePorId = new java.util.HashMap<>();
        for (com.factura.sistemafactura.entity.almacen.MovimientoStock mov : salidasVenta) {
            Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
            if (prodId == null) continue;
            int qty = mov.getCantidad() != null ? mov.getCantidad() : 0;
            vendidosPorProducto.merge(prodId, qty, Integer::sum);
            almacenPorProducto.putIfAbsent(prodId, mov.getAlmacen().getId());
            if (mov.getAlmacen() != null && mov.getAlmacen().getId() != null) {
                String nombre = mov.getAlmacen().getNombre();
                almacenNombrePorId.putIfAbsent(mov.getAlmacen().getId(), nombre);
            }
        }
        for (NotaCreditoDetalle det : nota.getDetalles()) {
            if (det.getProducto() == null) {
                throw new IllegalStateException("Detalle sin producto para retorno físico");
            }
            Long productoId = det.getProducto().getId();
            String productoLabel = det.getProducto().getCodigoInventario() != null
                    ? det.getProducto().getCodigoInventario()
                    : det.getProducto().getNombre();
            if (esDevolucionItem) {
                int vendida = vendidosPorProducto.getOrDefault(productoId, 0);
                if (det.getCantidad() != null && det.getCantidad() > vendida) {
                    throw new IllegalStateException("Cantidad devuelta supera la cantidad vendida del producto " + productoId);
                }
            }
            Long almacenId = usarAlmacenPorProducto ? almacenPorProducto.get(productoId) : null;
            if (almacenId == null) {
                almacenId = almacenFallbackId;
            }
            if (almacenId == null) {
                if (isMotivoDevolucionTotal(motivoCodigo)) {
                    throw new IllegalStateException("No se pudo inferir almacén para devolución total (NC06): comprobante sin movimiento de venta aprobado y sin almacén.");
                }
                if (esDevolucionItem) {
                    throw new IllegalStateException("No se pudo inferir almacén para devolución por ítem (NC07): comprobante sin movimiento de venta aprobado y sin almacén.");
                }
                throw new IllegalStateException("No se pudo determinar almacén para el retorno físico");
            }
            com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest movimiento = new com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest();
            movimiento.setProductoId(productoId);
            movimiento.setAlmacenId(almacenId);
            movimiento.setTipoMovimientoId(tipoMovimientoId);
            movimiento.setCantidad(det.getCantidad());
            movimiento.setMotivo("Entrada por devolución - Nota de Crédito " + notaLabel);
            if (nota.getModo() == ModoNota.ITEM) {
                String almacenNombre = almacenNombrePorId.get(almacenId);
                if (almacenNombre == null && almacenId != null) {
                    almacenNombre = almacenRepository.findById(almacenId)
                            .map(Almacen::getNombre)
                            .orElse(null);
                    if (almacenNombre != null) {
                        almacenNombrePorId.put(almacenId, almacenNombre);
                    }
                }
                String almacenLabel = almacenId != null ? String.valueOf(almacenId) : "-";
                if (almacenNombre != null && !almacenNombre.isBlank()) {
                    almacenLabel = almacenLabel + " (" + almacenNombre + ")";
                }
                movimiento.setDetalle("NC " + notaLabel
                        + " | Devolución por Ítem | Producto=" + (productoLabel != null ? productoLabel : productoId)
                        + " | Cantidad devuelta=" + det.getCantidad()
                        + " | Comprobante=" + (comprobanteLabel != null ? comprobanteLabel : "-")
                        + " | Almacén=" + almacenLabel);
            } else {
            movimiento.setDetalle("NC " + notaLabel
                    + " | Devolución Global | Total=" + nota.getTotal()
                    + " | Comprobante=" + (comprobanteLabel != null ? comprobanteLabel : "-"));
        }
        movimiento.setSalida(false);
        try {
            var kardex = movimientoStockService.registrarMovimiento(movimiento);
            com.factura.sistemafactura.entity.almacen.MovimientoStock movStock =
                    movimientoStockRepository.findById(kardex.getId()).orElse(null);
            if (movStock == null) {
                continue;
            }
            movStock.setNotaCredito(nota);
            movStock.setComprobanteVenta(nota.getComprobanteVenta());
            movimientoStockRepository.save(movStock);
            var kardexFinal = kardex;
            if (!"APROBADO".equalsIgnoreCase(kardex.getEstado())) {
                kardexFinal = movimientoStockService.aprobarMovimiento(kardex.getId(), movimiento.getMotivo());
            }
            if (MOTIVO_ANULACION_RUC.equals(nota.getMotivoCodigo())) {
                Integer stockAnterior = kardexFinal != null ? kardexFinal.getStockAnterior() : null;
                Integer stockNuevo = kardexFinal != null ? kardexFinal.getStockResultante() : null;
                log.info("[NC02_STOCK_APPLIED] notaId={} compId={} prodId={} almacenId={} qty={} stockAnterior={} stockNuevo={}",
                        nota.getId(),
                        comprobanteId,
                        productoId,
                        almacenId,
                        det.getCantidad(),
                        stockAnterior,
                        stockNuevo);
            }
        } catch (DataIntegrityViolationException ex) {
            log.warn("[NC_STOCK] Movimiento duplicado por constraint notaId={} compId={} tipoMov={}",
                    nota.getId(), comprobanteId, TIPO_MOVIMIENTO_ANULACION_VENTA_ID);
        }
        }
    }

    private Long resolveTipoMovimientoDevolucion() {
        return TIPO_MOVIMIENTO_ANULACION_VENTA_ID;
    }

    private void validarTiposMovimientoStock() {
        if (!tipoMovimientoRepository.existsById(TIPO_MOVIMIENTO_SALIDA_VENTA_ID)) {
            throw new IllegalStateException("Tipo de movimiento de salida no existe (id=5). Revise el catálogo.");
        }
        if (!tipoMovimientoRepository.existsById(TIPO_MOVIMIENTO_ANULACION_VENTA_ID)) {
            throw new IllegalStateException("Tipo de movimiento de devolución no existe (id=6). Revise el catálogo.");
        }
    }

    private com.factura.sistemafactura.dto.common.NumeroDocumento siguienteNumeroNotaCredito() {
        try {
            return seriesService.siguienteActivo(TipoSerie.NOTA_CREDITO);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("No hay serie activa configurada para NOTA_CREDITO");
        }
    }

    private NotaListResponse mapearListado(NotaCredito nota) {
        NotaListResponse resp = new NotaListResponse();
        resp.setId(nota.getId());
        resp.setTipoDocumento("NOTA_CREDITO");
        resp.setNumero(buildNumeroNota(nota));
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setFechaEmision(nota.getFechaEmision());
        ComprobanteVenta comp = nota.getComprobanteVenta();
        Cliente cliente = comp != null ? comp.getCliente() : null;
        resp.setClienteNombre(buildNombreCliente(cliente));
        String docTipo = obtenerTipoDocumentoCliente(cliente);
        String docNro = obtenerDocumentoCliente(cliente);
        resp.setClienteDocumento(docNro);
        resp.setClienteDocTipo(docTipo);
        resp.setClienteDocNro(docNro);
        resp.setComprobanteNumero(resolverNumeroComprobante(comp));
        resp.setMotivoCodigo(nota.getMotivoCodigo());
        resp.setMotivoDescripcion(nota.getMotivoDescripcion());
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        resp.setEstadoEnvio(resolveEstadoEnvio(nota));
        resp.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        resp.setSunatMensaje(nota.getSunatMensaje());
        resp.setFechaEnvioSunat(nota.getFechaEnvioSunat());
        resp.setFechaRespuestaSunat(nota.getFechaRespuestaSunat());
        return resp;
    }

    private NotaCreditoSunatAceptadoResponse mapearAceptadaSunat(NotaCredito nota) {
        NotaCreditoSunatAceptadoResponse resp = new NotaCreditoSunatAceptadoResponse();
        resp.setId(nota.getId());
        resp.setTipo("NOTA_CREDITO");
        String numero = nota.getNumero();
        if ((numero == null || numero.isBlank()) && nota.getSerie() != null && nota.getCorrelativo() != null) {
            numero = nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
        }
        resp.setNumero(numero);
        ComprobanteVenta comp = nota.getComprobanteVenta();
        if (comp != null) {
            resp.setReceptorNombre(comp.getReceptorNombre());
            resp.setReceptorNumDoc(comp.getReceptorNumDoc());
        }
        resp.setFechaRespuestaSunat(nota.getFechaRespuestaSunat());
        resp.setFechaEnvioSunat(nota.getFechaEnvioSunat());
        resp.setTotal(nota.getTotal());
        resp.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        return resp;
    }

    private NotaResponse mapearDetalle(NotaCredito nota) {
        NotaResponse resp = new NotaResponse();
        resp.setId(nota.getId());
        resp.setTipo("CREDITO");
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(buildNumeroNota(nota));
        resp.setFechaEmision(nota.getFechaEmision());
        ComprobanteVenta comp = nota.getComprobanteVenta();
        resp.setComprobanteId(comp != null ? comp.getId() : null);
        resp.setComprobanteNumero(resolverNumeroComprobante(comp));
        resp.setComprobanteFechaEmision(comp != null
                ? (comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision())
                : null);
        resp.setComprobanteTotal(comp != null ? comp.getTotal() : null);
        Cliente cliente = comp != null ? comp.getCliente() : null;
        resp.setClienteNombre(buildNombreCliente(cliente));
        resp.setClienteDocumento(obtenerDocumentoCliente(cliente));
        resp.setMotivoCodigo(nota.getMotivoCodigo());
        resp.setMotivoDescripcion(nota.getMotivoDescripcion());
        resp.setModo(nota.getModo() != null ? nota.getModo().name() : null);
        resp.setAfectaStock(nota.getAfectaStock());
        resp.setAlmacenId(nota.getAlmacen() != null ? nota.getAlmacen().getId() : null);
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        resp.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        resp.setSunatMensaje(nota.getSunatMensaje());
        List<NotaDetalleResponse> dets = nota.getDetalles() == null ? List.of()
                : nota.getDetalles().stream().map(det -> {
                    NotaDetalleResponse d = new NotaDetalleResponse();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setProductoNombre(det.getProducto() != null ? det.getProducto().getNombre() : null);
                    d.setDescripcion(det.getDescripcion());
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setTotal(det.getTotal());
                    d.setTotalItem(det.getTotalItem());
                    d.setIgvPorcentaje(det.getIgvPorcentaje());
                    d.setPrecioIncluyeIgv(det.getPrecioIncluyeIgv());
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
    }

    private String buildNumeroNota(NotaCredito nota) {
        if (nota == null) return null;
        if (nota.getNumero() != null && !nota.getNumero().isBlank()) {
            return nota.getNumero();
        }
        if (nota.getSerie() != null && nota.getCorrelativo() != null) {
            return nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
        }
        return null;
    }

    private String resolverNumeroComprobante(ComprobanteVenta comp) {
        if (comp == null) return null;
        if (comp.getNumero() != null && !comp.getNumero().isBlank()) {
            return comp.getNumero();
        }
        if (comp.getSerie() != null && comp.getCorrelativo() != null) {
            return comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        return null;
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

    private String obtenerDocumentoCliente(Cliente cliente) {
        if (cliente == null) return null;
        if (cliente.getRuc() != null && !cliente.getRuc().isBlank()) {
            return cliente.getRuc();
        }
        return cliente.getNumeroDocumento();
    }

    private String obtenerTipoDocumentoCliente(Cliente cliente) {
        if (cliente == null || cliente.getTipoDocumento() == null) return null;
        return cliente.getTipoDocumento().getCodigo();
    }

    private SunatEstado parseSunatEstado(String estado) {
        try {
            return SunatEstado.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String resolveEstadoEnvio(NotaCredito nota) {
        if (nota == null) {
            return null;
        }
        EstadoComprobanteNota estado = nota.getEstado();
        SunatEstado sunatEstado = nota.getSunatEstado();
        if (estado == EstadoComprobanteNota.ANULADA) {
            return "ANULADA";
        }
        if (estado == EstadoComprobanteNota.BORRADOR) {
            return "BORRADOR";
        }
        if (sunatEstado == SunatEstado.ACEPTADA) {
            return "ACEPTADA";
        }
        if (sunatEstado == SunatEstado.RECHAZADA) {
            return "RECHAZADA";
        }
        if (estado == EstadoComprobanteNota.EMITIDA) {
            if (nota.getFechaEnvioSunat() != null && sunatEstado == SunatEstado.PENDIENTE) {
                return "ENVIADA";
            }
            if (nota.getFechaEnvioSunat() == null) {
                return "LISTA_PARA_ENVIAR";
            }
        }
        return sunatEstado != null ? sunatEstado.name() : null;
    }

    private String normalizeEstadoEnvio(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(" ", "_");
        return normalized.isBlank() ? "" : normalized;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? null : normalized;
    }

    private Integer parseCorrelativo(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String raw = value.trim().replaceFirst("^0+", "");
        if (raw.isBlank()) {
            raw = "0";
        }
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private ComprobanteVenta lockComprobanteVenta(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getId() == null) {
            throw new IllegalArgumentException("Comprobante no encontrado");
        }
        return comprobanteVentaRepository.findWithDetallesByIdForUpdate(comprobante.getId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
    }

    private void validarBlindajeNcAnulacion(ComprobanteVenta comprobante, Long notaId) {
        if (comprobante == null) {
            return;
        }
        if (comprobante.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA) {
            throw new ConflictException(MSG_BAJA_EN_PROCESO);
        }
        SunatEstado bajaEstado = comprobante.getSunatBajaEstado();
        if (bajaEstado == SunatEstado.PENDIENTE || bajaEstado == SunatEstado.ACEPTADA) {
            throw new ConflictException(MSG_BAJA_EN_PROCESO);
        }
        NcAnulacionStatus status01 = resolveNcAnulacionStatus(comprobante.getId(), MOTIVO_ANULACION_OPERACION, notaId);
        if (status01 == NcAnulacionStatus.ACEPTADA) {
            throw new ConflictException(MSG_NC01_ACEPTADA);
        }
        NcAnulacionStatus status02 = resolveNcAnulacionStatus(comprobante.getId(), MOTIVO_ANULACION_RUC, notaId);
        if (status02 == NcAnulacionStatus.ACEPTADA) {
            throw new ConflictException(MSG_NC02_ACEPTADA);
        }
        if (comprobante.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
            throw new ConflictException(MSG_NC01_ACEPTADA);
        }
        if (status01 == NcAnulacionStatus.EN_PROCESO) {
            throw new ConflictException(MSG_NC01_EN_PROCESO);
        }
        if (status02 == NcAnulacionStatus.EN_PROCESO) {
            throw new ConflictException(MSG_NC02_EN_PROCESO);
        }
    }

    private void validarEmisionNcAnulacion(ComprobanteVenta comprobante, NotaCredito nota) {
        if (nota == null || !isMotivoAnulacionTotal(nota.getMotivoCodigo())) {
            return;
        }
        String codigo = normalizarMotivoCodigo(nota.getMotivoCodigo());
        if (comprobante == null || comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new ConflictException("No se puede emitir NC" + codigo + ": el comprobante no está EMITIDA.");
        }
        if (existeOtraNcEmitidaOAceptada(comprobante.getId(), nota.getId())) {
            throw new ConflictException(resolveMsgOtraNc(codigo));
        }
    }

    private void validarNotaCreditoSoloFactura(ComprobanteVenta comprobante) {
        if (comprobante != null && comprobante.getTipo() == TipoComprobanteVenta.BOLETA) {
            throw new IllegalStateException(MSG_NC_SOLO_FACTURAS);
        }
    }

    private void validarSerieNotaVsComprobante(NotaCredito nota, ComprobanteVenta comprobante) {
        if (nota == null || comprobante == null) {
            return;
        }
        TipoComprobanteVenta serieTipo = SunatDocumentTypeResolver.resolveTipoFromSerie(nota.getSerie());
        TipoComprobanteVenta comprobanteTipo = comprobante.getTipo();
        if (serieTipo == null || comprobanteTipo == null) {
            return;
        }
        if (serieTipo != comprobanteTipo) {
            throw new IllegalStateException("Inconsistencia: la nota está marcada como " + serieTipo
                    + " pero el comprobante es " + comprobanteTipo + ".");
        }
    }

    private NcAnulacionStatus resolveNcAnulacionStatus(Long comprobanteId, String motivoCodigo, Long excludeNotaId) {
        if (comprobanteId == null) {
            return NcAnulacionStatus.NONE;
        }
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        boolean aceptada = notaCreditoRepository
                .existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
                        comprobanteId, codigo, EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA, excludeNotaId);
        if (aceptada) {
            return NcAnulacionStatus.ACEPTADA;
        }
        boolean enProceso = notaCreditoRepository
                .existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                        comprobanteId, codigo, ESTADOS_NC_ANULACION_BLOQUEO, SUNAT_NC_ANULACION_BLOQUEO, excludeNotaId);
        return enProceso ? NcAnulacionStatus.EN_PROCESO : NcAnulacionStatus.NONE;
    }

    private boolean existeOtraNcEmitidaOAceptada(Long comprobanteId, Long excludeNotaId) {
        if (comprobanteId == null) {
            return false;
        }
        return notaCreditoRepository.existsByComprobanteVentaIdAndEstadoInOrSunatEstadoInExcludingId(
                comprobanteId, ESTADOS_NC_EMITIDA, SUNAT_NC_ACEPTADA, excludeNotaId);
    }

    private void aplicarDerivadosNota(NotaCredito nota, ComprobanteVenta comprobante) {
        if (nota == null) {
            return;
        }
        ModoNota modo = isMotivoAnulacionTotal(nota.getMotivoCodigo())
                ? ModoNota.GLOBAL
                : deriveModoFromDetalles(nota.getMotivoCodigo(), nota.getDetalles());
        boolean afectaStock = isMotivoAnulacionTotal(nota.getMotivoCodigo())
                ? true
                : deriveAfectaStockFromDetalles(nota.getMotivoCodigo(), modo, nota.getDetalles());
        nota.setModo(modo);
        nota.setAfectaStock(afectaStock);
        if (!afectaStock) {
            return;
        }
        boolean requiereAlmacen = !("07".equals(nota.getMotivoCodigo()) && modo == ModoNota.ITEM)
                && !isMotivoAnulacionODevolucionTotal(nota.getMotivoCodigo());
        if (nota.getAlmacen() == null && comprobante != null && comprobante.getAlmacen() != null) {
            nota.setAlmacen(comprobante.getAlmacen());
        }
        if (requiereAlmacen && nota.getAlmacen() == null) {
            throw new IllegalStateException("Debe seleccionar un almacén para el retorno físico");
        }
    }

    private ModoNota deriveModo(String motivoCodigo, List<NotaDetalleRequest> detalles) {
        boolean tieneProducto = detalles != null
                && detalles.stream().anyMatch(det -> det != null && det.getProductoId() != null);
        return deriveModoFromFlags(motivoCodigo, tieneProducto);
    }

    private ModoNota deriveModoFromDetalles(String motivoCodigo, List<NotaCreditoDetalle> detalles) {
        boolean tieneProducto = detalles != null
                && detalles.stream().anyMatch(det -> det != null && det.getProducto() != null);
        return deriveModoFromFlags(motivoCodigo, tieneProducto);
    }

    private ModoNota deriveModoFromFlags(String motivoCodigo, boolean tieneProducto) {
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        if (MOTIVOS_MODO_GLOBAL.contains(codigo)) {
            return ModoNota.GLOBAL;
        }
        if (MOTIVOS_MODO_ITEM.contains(codigo)) {
            return ModoNota.ITEM;
        }
        return tieneProducto ? ModoNota.ITEM : ModoNota.GLOBAL;
    }

    private boolean deriveAfectaStock(String motivoCodigo, ModoNota modo, List<NotaDetalleRequest> detalles) {
        boolean tieneCantidadDevuelta = detalles != null
                && detalles.stream().anyMatch(det -> det != null && det.getCantidad() != null && det.getCantidad() > 0);
        return deriveAfectaStockFromFlags(motivoCodigo, modo, tieneCantidadDevuelta);
    }

    private boolean deriveAfectaStockFromDetalles(String motivoCodigo, ModoNota modo, List<NotaCreditoDetalle> detalles) {
        boolean tieneCantidadDevuelta = detalles != null
                && detalles.stream().anyMatch(det -> det != null && det.getCantidad() != null && det.getCantidad() > 0);
        return deriveAfectaStockFromFlags(motivoCodigo, modo, tieneCantidadDevuelta);
    }

    private boolean deriveAfectaStockFromFlags(String motivoCodigo, ModoNota modo, boolean tieneCantidadDevuelta) {
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        if (isMotivoAnulacionTotal(codigo)) {
            return true;
        }
        if (MOTIVOS_STOCK.contains(codigo)) {
            if ("10".equals(codigo)) {
                return modo == ModoNota.ITEM && tieneCantidadDevuelta;
            }
            return true;
        }
        return false;
    }

    private void validarModoDerivado(String motivoCodigo, ModoNota modo, List<NotaDetalleRequest> detalles) {
        if (detalles == null) {
            return;
        }
        boolean tieneProducto = detalles.stream().anyMatch(det -> det != null && det.getProductoId() != null);
        if (modo == ModoNota.GLOBAL && tieneProducto) {
            throw new IllegalArgumentException("El motivo seleccionado requiere aplicación global; no se permiten detalles por ítem");
        }
        if (modo == ModoNota.ITEM) {
            String codigo = normalizarMotivoCodigo(motivoCodigo);
            boolean tieneCambio;
            if (MOTIVO_CORRECCION_DESCRIPCION.equals(codigo)) {
                tieneCambio = detalles.stream().anyMatch(det -> det != null
                        && det.getProductoId() != null
                        && det.getDescripcion() != null
                        && !det.getDescripcion().trim().isEmpty());
            } else if (MOTIVO_DESCUENTO_ITEM.equals(codigo) || MOTIVO_DISMINUCION_VALOR.equals(codigo)) {
                tieneCambio = detalles.stream().anyMatch(det -> det != null
                        && det.getProductoId() != null
                        && det.getPrecioUnitario() != null
                        && det.getPrecioUnitario().compareTo(BigDecimal.ZERO) > 0);
            } else {
                tieneCambio = detalles.stream().anyMatch(det -> det != null && det.getCantidad() != null && det.getCantidad() > 0);
            }
            if (!tieneCambio) {
                if (MOTIVO_DESCUENTO_ITEM.equals(codigo)) {
                    throw new IllegalArgumentException("Debe ingresar al menos un descuento por ítem.");
                }
                if (MOTIVO_DISMINUCION_VALOR.equals(codigo)) {
                    throw new IllegalArgumentException("Debe ingresar al menos una disminucion de valor por item.");
                }
                throw new IllegalArgumentException("Debe indicar al menos una línea con cambio para la nota de crédito");
            }
        }
    }

    private String normalizarMotivoCodigo(String codigo) {
        return codigo != null ? codigo.trim() : "";
    }

    private boolean isMotivoAnulacionTotal(String motivoCodigo) {
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        return MOTIVOS_ANULACION_TOTAL.contains(codigo);
    }

    private boolean isMotivoDevolucionTotal(String motivoCodigo) {
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        return MOTIVO_DEVOLUCION_TOTAL.equals(codigo);
    }

    private boolean isMotivoAnulacionODevolucionTotal(String motivoCodigo) {
        return isMotivoAnulacionTotal(motivoCodigo) || isMotivoDevolucionTotal(motivoCodigo);
    }

    private String resolveMsgOtraNc(String motivoCodigo) {
        String codigo = normalizarMotivoCodigo(motivoCodigo);
        if (MOTIVO_ANULACION_RUC.equals(codigo)) {
            return MSG_NC02_OTRA_NC;
        }
        return MSG_NC01_OTRA_NC;
    }

    private void validarAnulacionTotal(String motivoCodigo, ComprobanteVenta comprobante,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
        if (comprobante == null) {
            throw new ConflictException("Motivo " + motivoCodigo + " requiere anulación total del comprobante");
        }
        if (!equalsWithTolerance(comprobante.getSubtotal(), subtotal)
                || !equalsWithTolerance(comprobante.getIgv(), igv)
                || !equalsWithTolerance(comprobante.getTotal(), total)) {
            throw new ConflictException("Motivo " + motivoCodigo + " requiere anulación total del comprobante");
        }
    }

    private void validarTotalesDetalleAnulacion(String motivoCodigo, NotaCredito nota, Totales detalleTotales) {
        if (nota == null || detalleTotales == null) {
            throw new ConflictException("Motivo " + motivoCodigo + " requiere anulación total del comprobante");
        }
        if (!equalsWithTolerance(detalleTotales.subtotal, nota.getSubtotal())
                || !equalsWithTolerance(detalleTotales.igv, nota.getIgv())
                || !equalsWithTolerance(detalleTotales.total, nota.getTotal())) {
            throw new ConflictException("Motivo " + motivoCodigo + " requiere anulación total del comprobante");
        }
    }

    private boolean equalsWithTolerance(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return false;
        }
        BigDecimal diff = scale2(a).subtract(scale2(b)).abs();
        return diff.compareTo(new BigDecimal("0.01")) <= 0;
    }

    private BigDecimal scale2(BigDecimal valor) {
        if (valor == null) {
            return null;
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
        if (id == null) return null;
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private static final class Totales {
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;

        private Totales(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
        }
    }

    private static final class DescuentoTotales {
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;

        private DescuentoTotales(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
        }
    }

    private static final class LineaTotales {
        private final BigDecimal subtotalItem;
        private final BigDecimal igvItem;
        private final BigDecimal totalItem;
        private final BigDecimal igvPorcentaje;
        private final boolean precioIncluyeIgv;

        private LineaTotales(BigDecimal subtotalItem, BigDecimal igvItem, BigDecimal totalItem,
                BigDecimal igvPorcentaje, boolean precioIncluyeIgv) {
            this.subtotalItem = subtotalItem;
            this.igvItem = igvItem;
            this.totalItem = totalItem;
            this.igvPorcentaje = igvPorcentaje;
            this.precioIncluyeIgv = precioIncluyeIgv;
        }
    }

    private enum NcAnulacionStatus {
        NONE,
        EN_PROCESO,
        ACEPTADA
    }
}
