package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorListadoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorUpdateRequest;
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
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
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
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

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

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final ZoneId ZONA_UTC = ZoneId.of("UTC");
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
        this.seriesService = seriesService;
        this.receptorSnapshotService = receptorSnapshotService;
        this.ajusteSnapshotService = ajusteSnapshotService;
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
    public ComprobanteVentaResponse obtener(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        return mapearRespuesta(comp);
    }

    public NotaCreditoPrefillResponse obtenerNotaCreditoPrefill(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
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
        resp.setFechaEmision(convertirUtcALima(comp.getFechaEmision()));
        resp.setFechaEmisionReal(convertirUtcALima(comp.getFechaEmisionReal()));
        resp.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
        resp.setFechaRespuestaSunat(convertirUtcALima(comp.getFechaRespuestaSunat()));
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
        if (notaPedido != null && notaPedido.getAjusteMonto() != null
                && notaPedido.getAjusteMonto().compareTo(BigDecimal.ZERO) != 0) {
            aplicarPrecioUnitarioNetoDesdeTotal(detalles);
        }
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
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente no encontrado");
        }
        String tipoPersona = cliente.getTipoPersona() != null ? cliente.getTipoPersona().getCodigo() : null;
        if (tipoPersona == null || tipoPersona.isBlank()) {
            throw new IllegalArgumentException("Tipo de persona del cliente inválido");
        }
        if ("JURIDICA".equalsIgnoreCase(tipoPersona)) {
            if (tipo != TipoComprobanteVenta.FACTURA) {
                throw new IllegalArgumentException("Clientes jurídicos solo pueden emitir FACTURA");
            }
            if (cliente.getNumeroDocumento() == null || !cliente.getNumeroDocumento().matches("\\d{11}")) {
                throw new IllegalArgumentException("El RUC del cliente jurídico es inválido");
            }
        } else {
            if (tipo == TipoComprobanteVenta.FACTURA) {
                String ruc = cliente.getRuc();
                if (ruc == null || !ruc.matches("\\d{11}")) {
                    throw new IllegalArgumentException("Para emitir FACTURA el cliente debe tener RUC válido");
                }
            }
        }
    }

    @Transactional
    public ComprobanteVentaResponse anular(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        boolean nc02Aceptada = notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                comp.getId(), "02", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA);
        if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
            if (nc02Aceptada) {
                throw new ConflictException("No se puede anular: el comprobante ya fue anulado por NC 02 aceptada.");
            }
            throw new ConflictException("No se puede anular: el comprobante ya fue anulado por NC 01 aceptada.");
        }
        if (notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                comp.getId(), "01", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA)) {
            throw new ConflictException("No se puede anular: el comprobante ya fue anulado por NC 01 aceptada.");
        }
        if (nc02Aceptada) {
            throw new ConflictException("No se puede anular: el comprobante ya fue anulado por NC 02 aceptada.");
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            String mensaje = comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA
                    ? "El comprobante ya está anulado"
                    : "Solo se pueden anular comprobantes emitidos";
            throw new IllegalArgumentException(mensaje);
        }
        if (movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoId(comp.getId(), 6L)) {
            throw new IllegalArgumentException("El comprobante ya está anulado");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        comp.setEstado(EstadoComprobanteVenta.ANULADO_POR_BAJA);
        comp.setFechaAnulacion(LocalDateTime.now(ZONA_LIMA));
        comp.setAnuladoPor(crearReferenciaUsuario(usuario.getId()));

        List<Long> movimientos = registrarMovimientosAnulacion(comp, usuario);
        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
        return mapearRespuesta(guardado, movimientos);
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
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        resp.setAjusteTipo(comp.getAjusteTipo() != null ? comp.getAjusteTipo().name() : null);
        resp.setAjusteForma(comp.getAjusteForma() != null ? comp.getAjusteForma().name() : null);
        resp.setAjusteValor(comp.getAjusteValor());
        resp.setAjusteMonto(comp.getAjusteMonto());
        resp.setClienteNombre(comp.getCliente() != null ? buildNombreCliente(comp.getCliente()) : null);
        resp.setClienteDocumento(obtenerDocumentoCliente(comp.getCliente()));
        resp.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        resp.setUsuarioNombre(obtenerUsuarioNombre(comp.getUsuario()));
        resp.setFechaEmision(convertirUtcALima(comp.getFechaEmision()));
        resp.setFechaBorrador(convertirUtcALima(comp.getFechaBorrador()));
        resp.setFechaEmisionReal(convertirUtcALima(comp.getFechaEmisionReal()));
        resp.setFechaAnulacion(convertirUtcALima(comp.getFechaAnulacion()));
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

    private List<Long> registrarMovimientosAnulacion(ComprobanteVenta comp, Usuario usuario) {
        List<Long> movimientoIds = new ArrayList<>();
        List<com.factura.sistemafactura.entity.almacen.MovimientoStock> movimientosVenta =
                movimientoStockRepository.findByComprobanteVentaId(comp.getId());
        if (movimientosVenta.isEmpty()) {
            throw new IllegalStateException("No se encontraron movimientos de venta para revertir");
        }
        String compLabel = (comp.getTipo() != null ? comp.getTipo().name() : "COMPROBANTE") + " " + comp.getNumero();
        for (com.factura.sistemafactura.entity.almacen.MovimientoStock mov : movimientosVenta) {
            Long tipoMovimientoId = mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getId() : null;
            if (mov.getEstado() != EstadoMovimiento.APROBADO || tipoMovimientoId == null || tipoMovimientoId != 5L) {
                continue;
            }
            com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest req = new com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest();
            req.setProductoId(mov.getProducto().getId());
            req.setAlmacenId(mov.getAlmacen().getId());
            req.setTipoMovimientoId(6L);
            req.setCantidad(mov.getCantidad());
            req.setMotivo("ANULACION - " + compLabel);
            req.setDetalle(compLabel + " anulada por " + (usuario.getPersona() != null ? usuario.getPersona() : "usuario")
                    + ". Reversa de movimiento " + mov.getId() + ".");
            req.setSalida(false);
            var kardex = movimientoStockService.registrarMovimiento(req);
            movimientoStockService.aprobarMovimiento(kardex.getId(), req.getMotivo());
            movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                ms.setComprobanteVenta(comp);
                movimientoStockRepository.save(ms);
            });
            movimientoIds.add(kardex.getId());
        }
        if (movimientoIds.isEmpty()) {
            throw new IllegalStateException("No se encontraron movimientos aprobados para revertir");
        }
        return movimientoIds;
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
        dto.setFechaEmision(convertirUtcALima(comp.getFechaEmision()));
        dto.setFechaBorrador(convertirUtcALima(comp.getFechaBorrador()));
        dto.setFechaEmisionReal(convertirUtcALima(comp.getFechaEmisionReal()));
        dto.setFechaAnulacion(convertirUtcALima(comp.getFechaAnulacion()));
        dto.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
        dto.setSunatMensaje(comp.getSunatMensaje());
        dto.setFechaEnvioSunat(convertirUtcALima(comp.getFechaEnvioSunat()));
        dto.setFechaRespuestaSunat(convertirUtcALima(comp.getFechaRespuestaSunat()));
        dto.setFormaPago(comp.getFormaPago() != null ? comp.getFormaPago().name() : null);
        dto.setTipoPago(TipoPagoComprobante.normalizarNombre(comp.getTipoPago()));
        dto.setFechaVencimiento(comp.getFechaVencimiento());
        dto.setCuotas(comp.getCuotas());
        dto.setFrecuenciaDias(comp.getFrecuenciaDias());
        dto.setSubtotal(comp.getSubtotal());
        dto.setIgv(comp.getIgv());
        dto.setTotal(comp.getTotal());
        dto.setUsuarioNombre(obtenerUsuarioNombre(comp.getUsuario()));
        dto.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        dto.setEstado(comp.getEstado() != null ? comp.getEstado().name() : null);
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
            item.det.setPrecioUnitario(resolveUnitarioConIgv(subtotalItem, item.det.getCantidad(), item.igvInfo.gravado));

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
            ultimo.det.setPrecioUnitario(resolveUnitarioConIgv(ajustado, ultimo.det.getCantidad(), ultimo.igvInfo.gravado));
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

    private void aplicarPrecioUnitarioNetoDesdeTotal(List<ComprobanteVentaDetalle> detalles) {
        if (detalles == null || detalles.isEmpty()) {
            return;
        }
        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal subtotalItem = det.getSubtotalItem();
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            if (subtotalItem != null && cantidad > 0) {
                boolean gravado = resolveIgvInfo(det).gravado;
                det.setPrecioUnitario(resolveUnitarioConIgv(subtotalItem, cantidad, gravado));
            }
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
        BigDecimal base = producto.getPrecioUnitario();
        if (base == null) {
            throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio unitario configurado");
        }
        return base;
    }

    private void validarPrecioOferta(Cliente cliente, TipoPrecioProducto tipo) {
        if (tipo != TipoPrecioProducto.OFERTA) {
            return;
        }
        Long tipoClienteId = cliente.getTipoCliente() != null ? cliente.getTipoCliente().getId() : null;
        if (tipoClienteId == null || tipoClienteId != 2L) {
            throw new IllegalArgumentException("Solo los clientes especiales pueden usar el precio oferta");
        }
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
        if (tipo == null || tipo == TipoPrecioProducto.UNITARIO) {
            if (producto.getPrecioUnitario() == null) {
                throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio unitario configurado");
            }
            return;
        }
        if (tipo == TipoPrecioProducto.MAYOR) {
            throw new IllegalArgumentException("El precio mayorista no está habilitado para ventas");
        }
        if (tipo == TipoPrecioProducto.PREFERENCIAL && producto.getPrecioPreferencial() == null) {
            throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio preferencial configurado");
        }
        if (tipo == TipoPrecioProducto.OFERTA && producto.getPrecioOferta() == null) {
            throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio oferta configurado");
        }
        if (tipo != TipoPrecioProducto.PREFERENCIAL && tipo != TipoPrecioProducto.OFERTA) {
            throw new IllegalArgumentException("Tipo de precio no soportado");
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

    private LocalDateTime convertirUtcALima(LocalDateTime fechaUtc) {
        if (fechaUtc == null) {
            return null;
        }
        return fechaUtc.atZone(ZONA_UTC).withZoneSameInstant(ZONA_LIMA).toLocalDateTime();
    }
}
