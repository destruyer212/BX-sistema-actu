package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoDisponibilidadResponse;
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
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoDetalleRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NotaCreditoService {

    private static final Logger log = LoggerFactory.getLogger(NotaCreditoService.class);
    private static final BigDecimal IGV_PORCENTAJE = new BigDecimal("18.00");
    private static final Set<String> MOTIVOS_STOCK = Set.of("01", "06", "07");
    private static final int MAX_REINTENTOS_NUMERO = 3;
    private static final Long TIPO_MOVIMIENTO_ANULACION_VENTA_ID = 6L;

    private final NotaCreditoRepository notaCreditoRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ProductoRepository productoRepository;
    private final SeriesService seriesService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final NotaCreditoDetalleRepository notaCreditoDetalleRepository;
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
        this.usuarioRepository = usuarioRepository;
        this.almacenRepository = almacenRepository;
        this.notaSunatService = notaSunatService;
    }

    @Transactional(readOnly = true)
    public List<NotaListResponse> listar(String cliente, LocalDate fechaInicio, LocalDate fechaFin,
            String sunatEstado, String motivoCodigo) {
        Specification<NotaCredito> spec = Specification.where(null);
        if (cliente != null && !cliente.isBlank()) {
            String texto = cliente.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                var comp = root.join("comprobanteVenta");
                var cli = comp.join("cliente");
                return cb.or(
                        cb.like(cb.lower(cli.get("razonSocial")), "%" + texto + "%"),
                        cb.like(cb.lower(cli.get("ruc")), "%" + texto + "%"),
                        cb.like(cb.lower(cli.get("numeroDocumento")), "%" + texto + "%"));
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
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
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
        if (Boolean.TRUE.equals(guardada.getAfectaStock()) && resultado.getSunatEstado() == SunatEstado.ACEPTADA) {
            registrarMovimientosStock(guardada);
        }
        return mapearDetalle(guardada);
    }

    @Transactional(readOnly = true)
    public List<NotaCreditoDisponibilidadResponse> obtenerDisponibilidad(Long comprobanteId) {
        if (comprobanteId == null) {
            throw new IllegalArgumentException("Debe seleccionar un comprobante");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findWithDetallesById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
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
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota requiere al menos un detalle");
        }
        ModoNota modo = request.getModo() != null ? request.getModo() : ModoNota.ITEM;

        Boolean afectaStock = request.getAfectaStock() != null ? request.getAfectaStock() : Boolean.FALSE;
        if (afectaStock && !MOTIVOS_STOCK.contains(motivo.getCodigo())) {
            throw new IllegalArgumentException("El motivo seleccionado no permite afectar stock");
        }
        Almacen almacen = null;
        if (afectaStock) {
            boolean requiereAlmacen = !("07".equals(motivo.getCodigo()) && modo == ModoNota.ITEM);
            if (requiereAlmacen && request.getAlmacenId() == null) {
                throw new IllegalArgumentException("Debe seleccionar un almacén para el retorno físico");
            }
            if (request.getAlmacenId() != null) {
                almacen = almacenRepository.findById(request.getAlmacenId())
                        .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
            }
        }

        ComprobanteVenta comprobante;
        if ("07".equals(motivo.getCodigo()) && modo == ModoNota.ITEM) {
            comprobante = comprobanteVentaRepository.findWithDetallesByIdForUpdate(request.getComprobanteId())
                    .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        } else {
            comprobante = comprobanteVentaRepository.findWithDetallesById(request.getComprobanteId())
                    .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        }
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes emitidos");
        }
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("Solo se permiten notas sobre comprobantes aceptados por SUNAT");
        }
        if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA && comprobante.getTipo() != TipoComprobanteVenta.BOLETA) {
            throw new IllegalArgumentException("Tipo de comprobante no válido para nota de crédito");
        }
        boolean esDevolucionItem = "07".equals(motivo.getCodigo()) && modo == ModoNota.ITEM;
        Map<Long, Integer> vendidosPorProducto = new HashMap<>();
        Map<Long, BigDecimal> precioOriginalPorProducto = new HashMap<>();
        if (esDevolucionItem) {
            if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
                throw new IllegalStateException("El comprobante no tiene detalles para devolución por ítem");
            }
            Map<Long, BigDecimal> preciosDuplicados = new HashMap<>();
            for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
                if (det.getProducto() == null || det.getProducto().getId() == null) {
                    continue;
                }
                Long productoId = det.getProducto().getId();
                int qty = det.getCantidad() != null ? det.getCantidad() : 0;
                vendidosPorProducto.merge(productoId, qty, Integer::sum);
                BigDecimal precio = det.getPrecioUnitario();
                if (precio != null) {
                    BigDecimal actual = precioOriginalPorProducto.get(productoId);
                    if (actual == null) {
                        precioOriginalPorProducto.put(productoId, precio);
                    } else if (actual.compareTo(precio) != 0) {
                        preciosDuplicados.put(productoId, precio);
                    }
                }
            }
            if (!preciosDuplicados.isEmpty()) {
                Long productoId = preciosDuplicados.keySet().stream().findFirst().orElse(null);
                throw new IllegalStateException("El comprobante tiene precios distintos para el producto " + productoId);
            }
            for (NotaDetalleRequest detReq : request.getDetalles()) {
                if (detReq.getProductoId() == null) {
                    throw new IllegalArgumentException("Detalle inválido: falta producto para devolución por ítem");
                }
                int vendida = vendidosPorProducto.getOrDefault(detReq.getProductoId(), 0);
                if (detReq.getCantidad() != null && detReq.getCantidad() > vendida) {
                    throw new IllegalArgumentException("Cantidad devuelta supera la cantidad vendida para el producto " + detReq.getProductoId());
                }
                BigDecimal precioOriginal = precioOriginalPorProducto.get(detReq.getProductoId());
                if (precioOriginal == null) {
                    throw new IllegalArgumentException("No se encontró precio original para el producto " + detReq.getProductoId());
                }
                if (detReq.getPrecioUnitario() != null && detReq.getPrecioUnitario().compareTo(precioOriginal) != 0) {
                    throw new IllegalArgumentException("El precio unitario no coincide con el comprobante para el producto " + detReq.getProductoId());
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

        for (NotaDetalleRequest detReq : request.getDetalles()) {
            BigDecimal precioOverride = esDevolucionItem ? precioOriginalPorProducto.get(detReq.getProductoId()) : null;
            NotaCreditoDetalle det = buildDetalle(detReq, modo, precioOverride);
            det.setNotaCredito(nota);
            nota.getDetalles().add(det);
        }
        Totales totales = calcularTotalesDesdeDetalles(nota.getDetalles());
        nota.setSubtotal(totales.subtotal);
        nota.setIgv(totales.igv);
        nota.setTotal(totales.total);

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

    private NotaCreditoDetalle buildDetalle(NotaDetalleRequest detReq, ModoNota modo, BigDecimal precioUnitarioOverride) {
        if (detReq == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (detReq.getCantidad() == null || detReq.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        BigDecimal precioUnitario = precioUnitarioOverride != null ? precioUnitarioOverride : detReq.getPrecioUnitario();
        if (precioUnitario == null || precioUnitario.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio unitario debe ser mayor a cero");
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

    private void registrarMovimientosStock(NotaCredito nota) {
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return;
        }
        boolean esDevolucionItem = "07".equals(nota.getMotivoCodigo()) && nota.getModo() == ModoNota.ITEM;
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
                .filter(mov -> mov.getTipoMovimiento() != null && Long.valueOf(5L).equals(mov.getTipoMovimiento().getId()))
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
            Long almacenId = esDevolucionItem ? almacenPorProducto.get(productoId) : null;
            if (almacenId == null) {
                almacenId = almacenFallbackId;
            }
            if (almacenId == null) {
                throw new IllegalStateException("No se pudo determinar almacén para el retorno físico");
            }
            if (nota.getId() != null
                    && movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(
                    nota.getId(), TIPO_MOVIMIENTO_ANULACION_VENTA_ID, productoId, almacenId)) {
                log.warn("[NC_STOCK] Movimiento ya registrado notaId={} prodId={} almacenId={}",
                        nota.getId(), productoId, almacenId);
                continue;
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
            var kardex = movimientoStockService.registrarMovimiento(movimiento);
            if (!"APROBADO".equalsIgnoreCase(kardex.getEstado())) {
                movimientoStockService.aprobarMovimiento(kardex.getId(), movimiento.getMotivo());
            }
            movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                ms.setNotaCredito(nota);
                ms.setComprobanteVenta(nota.getComprobanteVenta());
                movimientoStockRepository.save(ms);
            });
        }
    }

    private Long resolveTipoMovimientoDevolucion() {
        return TIPO_MOVIMIENTO_ANULACION_VENTA_ID;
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
        resp.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        resp.setSunatMensaje(nota.getSunatMensaje());
        resp.setFechaEnvioSunat(nota.getFechaEnvioSunat());
        resp.setFechaRespuestaSunat(nota.getFechaRespuestaSunat());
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
}
