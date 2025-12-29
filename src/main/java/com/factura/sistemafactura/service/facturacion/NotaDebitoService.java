package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import com.factura.sistemafactura.entity.facturacion.NotaDebitoDetalle;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.ModoNota;
import com.factura.sistemafactura.entity.enums.MotivoNotaDebito;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.repository.facturacion.ComprobanteCuotaRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaDebitoRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Path;
import javax.persistence.criteria.Predicate;

@Service
public class NotaDebitoService {

    private static final Logger log = LoggerFactory.getLogger(NotaDebitoService.class);
    private static final BigDecimal IGV_PORCENTAJE = new BigDecimal("18.00");
    private static final BigDecimal MORA_TOLERANCIA = new BigDecimal("0.01");
    private static final String SERIE_NOTA_DEBITO = "FD01";
    private static final int MAX_REINTENTOS_NUMERO = 3;
    private static final String MOTIVO_MORA = "01";
    private static final String MOTIVO_AUMENTO_VALOR = "02";
    private static final String DESCRIPCION_MORA = "INTERESES POR MORA";
    private static final String DESCRIPCION_AUMENTO = "AUMENTO EN EL VALOR";
    private static final String MSG_MORA_NO_APLICA =
            "ND01 solo aplica a FACTURA CREDITO ACEPTADA con cuotas vencidas y saldo pendiente.";

    private final NotaDebitoRepository notaDebitoRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ComprobanteCuotaRepository comprobanteCuotaRepository;
    private final ProductoRepository productoRepository;
    private final SeriesService seriesService;
    private final UsuarioRepository usuarioRepository;
    private final NotaSunatService notaSunatService;

    public NotaDebitoService(NotaDebitoRepository notaDebitoRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            ComprobanteCuotaRepository comprobanteCuotaRepository,
            ProductoRepository productoRepository,
            SeriesService seriesService,
            UsuarioRepository usuarioRepository,
            NotaSunatService notaSunatService) {
        this.notaDebitoRepository = notaDebitoRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.comprobanteCuotaRepository = comprobanteCuotaRepository;
        this.productoRepository = productoRepository;
        this.seriesService = seriesService;
        this.usuarioRepository = usuarioRepository;
        this.notaSunatService = notaSunatService;
    }

    @Transactional(readOnly = true)
    public List<NotaListResponse> listar(String texto, String cliente, LocalDate fechaInicio, LocalDate fechaFin,
            String sunatEstado, String motivoCodigo, String estadoEnvio) {
        Specification<NotaDebito> spec = Specification.where(null);
        if (texto != null && !texto.isBlank()) {
            String term = texto.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                List<Predicate> orPredicates = new ArrayList<>();
                String like = "%" + term + "%";
                orPredicates.add(cb.like(cb.lower(root.get("numero")), like));
                orPredicates.add(cb.like(cb.lower(root.get("serie")), like));

                Join<NotaDebito, ComprobanteVenta> comp = root.join("comprobanteVenta", JoinType.LEFT);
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

        return notaDebitoRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "fechaEmision", "id"))
                .stream()
                .map(this::mapearListado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public NotaResponse obtener(Long id) {
        NotaDebito nota = notaDebitoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de débito no encontrada"));
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse guardarBorrador(NotaRequest request) {
        NotaDebito nota = guardar(request, false);
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse emitir(NotaRequest request) {
        NotaDebito nota = guardar(request, true);
        return mapearDetalle(nota);
    }

    @Transactional
    public NotaResponse emitirPorId(Long id) {
        NotaDebito nota = notaDebitoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de débito no encontrada"));
        if (nota.getEstado() == EstadoComprobanteNota.EMITIDA) {
            throw new IllegalStateException("La nota ya fue emitida");
        }
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            var numero = siguienteNumeroNotaDebito();
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
            nota.setNumero(numero.getNumero());
        }
        NotaDebito guardada = null;
        for (int intento = 0; intento < MAX_REINTENTOS_NUMERO; intento++) {
            try {
                guardada = notaDebitoRepository.save(nota);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (intento >= MAX_REINTENTOS_NUMERO - 1) {
                    throw new ValidationException(java.util.Map.of("serie", "Número de nota de débito duplicado, intente nuevamente"));
                }
                var numero = siguienteNumeroNotaDebito();
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
                nota.setNumero(numero.getNumero());
            }
        }
        if (guardada != null) {
            log.info("[SERIES_NOTA] tipo=NOTA_DEBITO serie={} correlativo={} notaId={}",
                    guardada.getSerie(), guardada.getCorrelativo(), guardada.getId());
        }
        return mapearDetalle(guardada);
    }

    @Transactional
    public NotaResponse enviarSunat(Long id) {
        NotaDebito nota = notaDebitoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de débito no encontrada"));
        NotaSunatService.SunatNotaResultado resultado = notaSunatService.enviarNotaDebito(nota);
        nota.setSunatEstado(resultado.getSunatEstado());
        nota.setSunatMensaje(resultado.getSunatMensaje());
        nota.setSunatHash(resultado.getSunatHash());
        nota.setSunatTicket(resultado.getSunatTicket());
        nota.setFechaEnvioSunat(resultado.getFechaEnvio());
        nota.setFechaRespuestaSunat(resultado.getFechaRespuesta());
        NotaDebito guardada = notaDebitoRepository.save(nota);
        NotaResponse response = mapearDetalle(guardada);
        response.setSunatWarning(resultado.getWarning());
        return response;
    }

    private NotaDebito guardar(NotaRequest request, boolean emitir) {
        if (request == null) {
            throw new IllegalArgumentException("Solicitud inválida");
        }
        if (request.getComprobanteId() == null) {
            throw new IllegalArgumentException("Debe seleccionar un comprobante");
        }
        if (request.getMotivoCodigo() == null || request.getMotivoCodigo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un motivo");
        }
        MotivoNotaDebito motivo = MotivoNotaDebito.fromCodigo(request.getMotivoCodigo())
                .orElseThrow(() -> new IllegalArgumentException("Motivo de nota de débito inválido"));
        if (request.getMotivoDescripcion() == null || request.getMotivoDescripcion().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar la descripción del motivo");
        }
        boolean esMora = MOTIVO_MORA.equals(motivo.getCodigo());
        boolean esAumentoValor = MOTIVO_AUMENTO_VALOR.equals(motivo.getCodigo());
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            if (esMora) {
                throw new IllegalArgumentException("Debe ingresar el monto de mora");
            }
            if (esAumentoValor) {
                throw new IllegalArgumentException("Debe ingresar el monto de aumento");
            }
            throw new IllegalArgumentException("La nota requiere al menos un detalle");
        }
        ModoNota modo = request.getModo() != null ? request.getModo() : ModoNota.ITEM;
        if (esMora || esAumentoValor) {
            modo = ModoNota.GLOBAL;
        }

        if (request.getAfectaStock() != null && request.getAfectaStock()) {
            throw new IllegalArgumentException("Las notas de débito no afectan stock");
        }

        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(request.getComprobanteId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            if (esMora) {
                throw new IllegalStateException(MSG_MORA_NO_APLICA);
            }
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes emitidos");
        }
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            if (esMora) {
                throw new IllegalStateException(MSG_MORA_NO_APLICA);
            }
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes aceptados por SUNAT");
        }
        MoraResumen moraResumen = null;
        if (esMora) {
            moraResumen = validarElegibilidadMora(comprobante);
        } else if (esAumentoValor) {
            if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA) {
                throw new IllegalStateException("ND02 solo aplica a FACTURA aceptada");
            }
        } else if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA && comprobante.getTipo() != TipoComprobanteVenta.BOLETA) {
            throw new IllegalArgumentException("Tipo de comprobante no válido para nota de débito");
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        NotaDebito nota;
        if (request.getId() != null) {
            nota = notaDebitoRepository.findById(request.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Nota de débito no encontrada"));
            if (nota.getEstado() != EstadoComprobanteNota.BORRADOR) {
                throw new IllegalStateException("Solo se pueden editar notas en borrador");
            }
            nota.getDetalles().clear();
        } else {
            nota = new NotaDebito();
            nota.setUsuario(crearReferenciaUsuario(usuario.getId()));
        }

        nota.setComprobanteVenta(comprobante);
        nota.setMotivoCodigo(motivo.getCodigo());
        nota.setMotivoDescripcion(request.getMotivoDescripcion().trim());
        nota.setModo(modo);
        nota.setEstado(emitir ? EstadoComprobanteNota.EMITIDA : EstadoComprobanteNota.BORRADOR);

        if (emitir && (nota.getSerie() == null || nota.getCorrelativo() == null)) {
            var numero = siguienteNumeroNotaDebito();
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
            nota.setNumero(numero.getNumero());
        }

        if (esMora) {
            NotaDebitoDetalle det = buildDetalleMora(request, moraResumen);
            det.setNotaDebito(nota);
            nota.getDetalles().add(det);
        } else if (esAumentoValor) {
            NotaDebitoDetalle det = buildDetalleAumentoValor(request);
            det.setNotaDebito(nota);
            nota.getDetalles().add(det);
        } else {
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                NotaDebitoDetalle det = buildDetalle(detReq, modo);
                det.setNotaDebito(nota);
                nota.getDetalles().add(det);
            }
        }
        Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
        nota.setSubtotal(totales.subtotal);
        nota.setIgv(totales.igv);
        nota.setTotal(totales.total);

        NotaDebito guardada;
        if (emitir) {
            guardada = null;
            for (int intento = 0; intento < MAX_REINTENTOS_NUMERO; intento++) {
                try {
                    guardada = notaDebitoRepository.save(nota);
                    break;
                } catch (DataIntegrityViolationException ex) {
                    if (intento >= MAX_REINTENTOS_NUMERO - 1) {
                        throw new ValidationException(java.util.Map.of("serie", "Número de nota de débito duplicado, intente nuevamente"));
                    }
                    var numero = siguienteNumeroNotaDebito();
                    nota.setSerie(numero.getSerie());
                    nota.setCorrelativo(numero.getCorrelativo());
                    nota.setNumero(numero.getNumero());
                }
            }
        } else {
            guardada = notaDebitoRepository.save(nota);
        }
        if (emitir && guardada != null) {
            log.info("[SERIES_NOTA] tipo=NOTA_DEBITO serie={} correlativo={} notaId={}",
                    guardada.getSerie(), guardada.getCorrelativo(), guardada.getId());
        }

        return guardada;
    }

    private NotaDebitoDetalle buildDetalle(NotaDetalleRequest detReq, ModoNota modo) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detReq.getCantidad() == null || detReq.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        if (detReq.getPrecioUnitario() == null) {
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

        NotaDebitoDetalle det = new NotaDebitoDetalle();
        det.setProducto(producto);
        String descripcion = detReq.getDescripcion();
        if ((descripcion == null || descripcion.isBlank()) && producto != null) {
            descripcion = producto.getNombre();
        }
        det.setDescripcion(descripcion != null ? descripcion.trim() : null);
        det.setCantidad(detReq.getCantidad());
        det.setPrecioUnitario(detReq.getPrecioUnitario());
        LineaTotales linea = calcularLinea(detReq.getPrecioUnitario(), detReq.getCantidad(), det.getProducto());
        det.setSubtotalItem(linea.subtotalItem);
        det.setIgvItem(linea.igvItem);
        det.setTotalItem(linea.totalItem);
        det.setIgvPorcentaje(linea.igvPorcentaje);
        det.setPrecioIncluyeIgv(linea.precioIncluyeIgv);
        det.setTotal(linea.subtotalItem);
        return det;
    }

    private Totales calcularTotalesDesdeDetalles(List<NotaDebitoDetalle> detalles) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        for (NotaDebitoDetalle det : detalles) {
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
        boolean incluyeIgv = false;
        BigDecimal porcentaje = resolveIgvPorcentaje(producto);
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
            igvItem = base.multiply(porcentaje).divide(new BigDecimal("100.00"), 2, RoundingMode.HALF_UP);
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

    private MoraResumen validarElegibilidadMora(ComprobanteVenta comprobante) {
        if (comprobante == null) {
            throw new IllegalStateException(MSG_MORA_NO_APLICA);
        }
        if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA) {
            throw new IllegalStateException(MSG_MORA_NO_APLICA);
        }
        if (comprobante.getFormaPago() != FormaPagoComprobante.CREDITO) {
            throw new IllegalStateException(MSG_MORA_NO_APLICA);
        }
        List<EstadoComprobanteCuota> estados = List.of(EstadoComprobanteCuota.PENDIENTE, EstadoComprobanteCuota.VENCIDA);
        LocalDate hoy = LocalDate.now();
        long vencidas = comprobanteCuotaRepository.countVencidasConSaldo(comprobante.getId(), hoy, estados);
        BigDecimal saldo = comprobanteCuotaRepository.sumSaldoVencido(comprobante.getId(), hoy, estados);
        if (vencidas <= 0 || saldo == null || saldo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(MSG_MORA_NO_APLICA);
        }
        return new MoraResumen((int) vencidas, saldo);
    }

    private NotaDebitoDetalle buildDetalleMora(NotaRequest request, MoraResumen resumen) {
        if (request.getDetalles().size() > 1) {
            throw new IllegalArgumentException("ND01 requiere un solo detalle");
        }
        NotaDetalleRequest input = request.getDetalles().get(0);
        Integer cantidad = input.getCantidad() != null ? input.getCantidad() : 1;
        if (cantidad != 1) {
            throw new IllegalArgumentException("ND01 requiere cantidad 1");
        }
        BigDecimal total = input.getPrecioUnitario();
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Monto de mora inválido");
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igv = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal saldoVencido = resumen != null && resumen.saldoVencidoTotal != null
                ? resumen.saldoVencidoTotal
                : BigDecimal.ZERO;
        if (total.subtract(saldoVencido).compareTo(MORA_TOLERANCIA) > 0) {
            throw new IllegalArgumentException("El monto de mora excede el saldo vencido total");
        }
        NotaDebitoDetalle det = new NotaDebitoDetalle();
        det.setProducto(null);
        det.setDescripcion(buildDescripcionMora(resumen));
        det.setCantidad(1);
        det.setPrecioUnitario(subtotal);
        det.setSubtotalItem(subtotal);
        det.setIgvItem(igv);
        det.setTotalItem(total);
        det.setIgvPorcentaje(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(total);
        return det;
    }

    private NotaDebitoDetalle buildDetalleAumentoValor(NotaRequest request) {
        if (request.getDetalles().size() > 1) {
            throw new IllegalArgumentException("ND02 requiere un solo detalle");
        }
        NotaDetalleRequest input = request.getDetalles().get(0);
        Integer cantidad = input.getCantidad() != null ? input.getCantidad() : 1;
        if (cantidad != 1) {
            throw new IllegalArgumentException("ND02 requiere cantidad 1");
        }
        BigDecimal total = input.getPrecioUnitario();
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Monto de aumento inválido");
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(IGV_PORCENTAJE.divide(new BigDecimal("100.00"), 4, RoundingMode.HALF_UP));
        BigDecimal subtotal = total.divide(factor, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);

        NotaDebitoDetalle det = new NotaDebitoDetalle();
        det.setProducto(null);
        det.setDescripcion(buildDescripcionAumento(request.getMotivoDescripcion()));
        det.setCantidad(1);
        det.setPrecioUnitario(total);
        det.setSubtotalItem(subtotal);
        det.setIgvItem(igv);
        det.setTotalItem(total);
        det.setIgvPorcentaje(IGV_PORCENTAJE.setScale(2, RoundingMode.HALF_UP));
        det.setPrecioIncluyeIgv(true);
        det.setTotal(total);
        return det;
    }

    private String buildDescripcionMora(MoraResumen resumen) {
        if (resumen == null || resumen.cuotasVencidas < 1) {
            return DESCRIPCION_MORA;
        }
        return DESCRIPCION_MORA + " (cuotas vencidas: " + resumen.cuotasVencidas + ")";
    }

    private String buildDescripcionAumento(String motivoDescripcion) {
        if (motivoDescripcion == null || motivoDescripcion.isBlank()) {
            return DESCRIPCION_AUMENTO;
        }
        return DESCRIPCION_AUMENTO + " - " + motivoDescripcion.trim();
    }

    private NotaListResponse mapearListado(NotaDebito nota) {
        NotaListResponse resp = new NotaListResponse();
        resp.setId(nota.getId());
        resp.setTipoDocumento("NOTA_DEBITO");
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

    private NotaResponse mapearDetalle(NotaDebito nota) {
        NotaResponse resp = new NotaResponse();
        resp.setId(nota.getId());
        resp.setTipo("DEBITO");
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
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
    }

    private String buildNumeroNota(NotaDebito nota) {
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

    private String resolveEstadoEnvio(NotaDebito nota) {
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

    private SunatEstado parseSunatEstado(String estado) {
        try {
            return SunatEstado.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String normalizeEstadoEnvio(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(" ", "_");
        return normalized.isBlank() ? "" : normalized;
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

    private com.factura.sistemafactura.dto.common.NumeroDocumento siguienteNumeroNotaDebito() {
        try {
            return seriesService.siguiente(TipoSerie.NOTA_DEBITO, SERIE_NOTA_DEBITO);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Falta configurar series para NOTA_DEBITO " + SERIE_NOTA_DEBITO);
        }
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

    private static final class MoraResumen {
        private final int cuotasVencidas;
        private final BigDecimal saldoVencidoTotal;

        private MoraResumen(int cuotasVencidas, BigDecimal saldoVencidoTotal) {
            this.cuotasVencidas = cuotasVencidas;
            this.saldoVencidoTotal = saldoVencidoTotal;
        }
    }
}
