package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoDetalleRetiroRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoFacturarRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoListadoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.RetirosDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoVentaConfirmadaResponse;
import com.factura.sistemafactura.dto.almacen.stock.StockPorAlmacenResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalleAlmacen;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.Series;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoPrecioProducto;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.personas.FuncionarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.util.IgvCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class NotaPedidoService {

    private static final Logger log = LoggerFactory.getLogger(NotaPedidoService.class);
    private static final BigDecimal TRACE_UNIT_100 = new BigDecimal("100.00");
    private static final int LISTAR_THRESHOLD = 2000;
    private static final int LISTAR_DEFAULT_SIZE = 200;
    private static final int LISTAR_PAGE_DEFAULT_SIZE = 30;
    private static final int MAX_DETALLES = 38;
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Long TIPO_MOVIMIENTO_VENTA_ID = 5L;
    private static final Long TIPO_MOVIMIENTO_CANCELACION_VENTA_ID = 6L;
    private static final String DOCUMENTO_TIPO_NOTA_PEDIDO = "NOTA_PEDIDO";
    private static final List<EstadoComprobanteVenta> ESTADOS_COMPROBANTE_ACTIVO =
            List.of(EstadoComprobanteVenta.BORRADOR, EstadoComprobanteVenta.EMITIDA);
    private static final Pattern SERIE_CORRELATIVO_PATTERN =
            Pattern.compile("(?i)^([A-Z0-9]{1,4})-(\\d+)$");

    private final NotaPedidoRepository notaPedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final SeriesService seriesService;
    private final ReceptorSnapshotService receptorSnapshotService;
    private final AjusteSnapshotService ajusteSnapshotService;

    public NotaPedidoService(NotaPedidoRepository notaPedidoRepository,
            ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            AlmacenRepository almacenRepository,
            StockAlmacenRepository stockAlmacenRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            FuncionarioRepository funcionarioRepository,
            SeriesService seriesService,
            ReceptorSnapshotService receptorSnapshotService,
            AjusteSnapshotService ajusteSnapshotService) {
        this.notaPedidoRepository = notaPedidoRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.seriesService = seriesService;
        this.receptorSnapshotService = receptorSnapshotService;
        this.ajusteSnapshotService = ajusteSnapshotService;
    }

    @Transactional
    public ComprobanteVentaResponse emitirComprobanteDesdeNota(Long notaPedidoId, TipoComprobanteVenta tipo) {
        if (notaPedidoId == null) {
            throw new IllegalArgumentException("Nota de pedido inválida");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Tipo de comprobante es obligatorio");
        }
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.isVentaConfirmada()) {
            throw new IllegalStateException("La nota de pedido ya fue marcada como venta");
        }
        Usuario usuario = obtenerUsuarioActual();
        String usuarioNombre = usuario != null ? usuario.getUsuario() : "N/D";
        String rolNombre = usuario != null && usuario.getRol() != null ? usuario.getRol().getNombre() : "N/D";
        ComprobanteVenta emitida = comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(notaPedidoId, EstadoComprobanteVenta.EMITIDA)
                .orElse(null);
        ComprobanteVenta borrador = comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(notaPedidoId, EstadoComprobanteVenta.BORRADOR)
                .orElse(null);
        log.info("[NotaPedido] emitir comprobante notaId={} tipo={} estadoNota={} usuario={} rol={} emitidoId={} emitidoEstado={} borradorId={} borradorEstado={}",
                notaPedidoId,
                tipo,
                nota.getEstado(),
                usuarioNombre,
                rolNombre,
                emitida != null ? emitida.getId() : null,
                emitida != null ? emitida.getEstado() : null,
                borrador != null ? borrador.getId() : null,
                borrador != null ? borrador.getEstado() : null);

        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("La nota de pedido no está confirmada");
        }
        asegurarSerieCorrelativoNota(nota);
        if (emitida != null) {
            throw new IllegalStateException("La nota de pedido ya tiene un comprobante emitido");
        }

        NotaPedidoFacturarRequest request = new NotaPedidoFacturarRequest();
        request.setTipo(tipo);
        request.setFormaPago(FormaPagoComprobante.CONTADO);
        request.setTipoPago(TipoPagoComprobante.EFECTIVO);

        ComprobanteVentaResponse borradorResp = guardarBorrador(notaPedidoId, request);
        Long comprobanteId = borradorResp != null ? borradorResp.getId() : null;
        if (comprobanteId == null && borrador != null) {
            comprobanteId = borrador.getId();
        }
        if (comprobanteId == null) {
            throw new IllegalStateException("No se pudo preparar el comprobante para emitir");
        }
        return emitirBorrador(comprobanteId);
    }

    @Transactional(readOnly = true)
    public NumeroDocumento siguienteNumero() {
        return obtenerNumeroPreview(TipoSerie.NOTA_PEDIDO);
    }

    @Transactional
    public NotaPedidoResponse crear(NotaPedidoRequest request) {
        if (request.getId() != null) {
            return actualizar(request.getId(), request);
        }
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido requiere al menos un detalle");
        }
        if (request.getDetalles().size() > MAX_DETALLES) {
            throw new IllegalArgumentException("Máximo 38 productos por Nota de Pedido");
        }
        Cliente cliente = clienteRepository.findById(request.getClienteId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        NotaPedido nota = new NotaPedido();
        nota.setCliente(cliente);
        nota.setUsuario(crearReferenciaUsuario(usuario.getId()));
        nota.setSerie(null);
        nota.setCorrelativo(null);
        receptorSnapshotService.aplicarSnapshot(nota, cliente);
        if (request.getFuncionarioId() != null) {
            nota.setVendedor(validarVendedor(request.getFuncionarioId()));
        } else {
            throw new IllegalArgumentException("Debe seleccionar un vendedor");
        }

        List<DetalleBuildInput> detalleInputs = new ArrayList<>();
        for (NotaPedidoDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            validarRetiros(detReq, producto.getId());
            detalleInputs.add(new DetalleBuildInput(detReq, producto));
        }

        for (DetalleBuildInput input : detalleInputs) {
            NotaPedidoDetalleRequest detReq = input.request;
            Producto producto = input.producto;
            NotaPedidoDetalle det = new NotaPedidoDetalle();
            det.setNotaPedido(nota);
            det.setProducto(producto);
            TipoPrecioProducto precioTipo = resolverPrecioTipo(detReq.getPrecioTipo());
            validarPrecioOferta(cliente, precioTipo);
            validarPrecioDisponible(producto, precioTipo);
            BigDecimal precioBase = obtenerPrecioBaseProducto(producto, detReq.getPrecioUnitario());
            if (precioBase == null) {
                throw new IllegalArgumentException("Precio base no definido para producto: " + detReq.getProductoId());
            }
            int cantidadTotal = detReq.getCantidad();
            if (detReq.getRetiros() != null && !detReq.getRetiros().isEmpty()) {
                cantidadTotal = detReq.getRetiros().stream().mapToInt(r -> r.getCantidad() == null ? 0 : r.getCantidad()).sum();
            }
            det.setCantidad(cantidadTotal);
            det.setPrecioTipo(precioTipo);
            det.setPrecioBase(precioBase);
            det.setPrecioUnitario(detReq.getPrecioUnitario());
            trace100("NP_INPUT_REQUEST",
                    nota,
                    null,
                    producto,
                    cantidadTotal,
                    detReq.getPrecioUnitario(),
                    null,
                    null,
                    null,
                    null);
            BigDecimal total = detReq.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(cantidadTotal))
                    .setScale(2, RoundingMode.HALF_UP);
            det.setTotal(total);
            if (detReq.getRetiros() != null) {
                for (NotaPedidoDetalleRetiroRequest retiroReq : detReq.getRetiros()) {
                    if (retiroReq.getCantidad() != null && retiroReq.getCantidad() > 0) {
                        NotaPedidoDetalleAlmacen retiro = new NotaPedidoDetalleAlmacen();
                        retiro.setDetalle(det);
                        Almacen alm = almacenRepository.findById(retiroReq.getAlmacenId())
                                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado: " + retiroReq.getAlmacenId()));
                        retiro.setAlmacen(alm);
                        retiro.setCantidad(retiroReq.getCantidad());
                        det.getRetirosPorAlmacen().add(retiro);
                    }
                }
            }
            nota.getDetalles().add(det);
        }

        asignarAjuste(nota, request, BigDecimal.ZERO);
        TotalesNota totales = recalcularNotaPedidoConAjuste(nota, nota.getDetalles());
        logDetallesNotaPedido(nota);
        logTotalesNotaPedido(nota, "APROBAR");
        logDetallesNotaPedido(nota);
        logTotalesNotaPedido(nota, "CREAR");
        boolean aprobar = Boolean.TRUE.equals(request.getAprobar());
        EstadoNotaPedido estadoBefore = nota.getEstado();
        String serieBefore = nota.getSerie();
        Integer corrBefore = nota.getCorrelativo();
        nota.setEstado(aprobar ? EstadoNotaPedido.CONFIRMADA : EstadoNotaPedido.PENDIENTE);
        if (aprobar && nota.getFechaAprobacion() == null) {
            nota.setFechaAprobacion(LocalDateTime.now(ZONA_LIMA));
        }

        NotaPedido guardado;
        if (aprobar) {
            if (nota.getSerie() == null || nota.getCorrelativo() == null) {
                NumeroDocumento numero = obtenerNumeroNotaPedidoC001();
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
            }
            guardado = guardarNotaPedidoConReintento(nota);
            log.info("[NP_NUM] source=UI_NUEVO notaId={} beforeSerie={} beforeCorr={} afterSerie={} afterCorr={} estadoBefore={} estadoAfter={}",
                    guardado.getId(),
                    serieBefore,
                    corrBefore,
                    guardado.getSerie(),
                    guardado.getCorrelativo(),
                    estadoBefore,
                    guardado.getEstado());
        } else {
            trace100NotaDetalles("NP_BEFORE_SAVE", nota);
            guardado = notaPedidoRepository.save(nota);
        }
        log.debug("[DEV][NotaPedido] notaId={} total_bruto={} ajuste_monto={} total_final={} diff_centavos={}",
                guardado.getId(),
                totales.totalBruto,
                totales.ajusteMonto,
                totales.total,
                totales.diffCentavos);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public NotaPedidoResponse actualizar(Long id, NotaPedidoRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("Nota de pedido no encontrada");
        }
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido requiere al menos un detalle");
        }
        if (request.getDetalles().size() > MAX_DETALLES) {
            throw new IllegalArgumentException("Máximo 38 productos por Nota de Pedido");
        }
        NotaPedido nota = notaPedidoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() != EstadoNotaPedido.PENDIENTE) {
            throw new IllegalStateException("Solo se pueden editar notas pendientes");
        }
        validarNotaNoCerrada(id);
        Cliente cliente = clienteRepository.findById(request.getClienteId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));

        nota.setCliente(cliente);
        receptorSnapshotService.aplicarSnapshot(nota, cliente);
        if (request.getFuncionarioId() != null) {
            nota.setVendedor(validarVendedor(request.getFuncionarioId()));
        } else {
            throw new IllegalArgumentException("Debe seleccionar un vendedor");
        }

        List<DetalleBuildInput> detalleInputs = new ArrayList<>();
        for (NotaPedidoDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            validarRetiros(detReq, producto.getId());
            detalleInputs.add(new DetalleBuildInput(detReq, producto));
        }

        nota.getDetalles().clear();
        for (DetalleBuildInput input : detalleInputs) {
            NotaPedidoDetalleRequest detReq = input.request;
            Producto producto = input.producto;
            NotaPedidoDetalle det = new NotaPedidoDetalle();
            det.setNotaPedido(nota);
            det.setProducto(producto);
            TipoPrecioProducto precioTipo = resolverPrecioTipo(detReq.getPrecioTipo());
            validarPrecioOferta(cliente, precioTipo);
            validarPrecioDisponible(producto, precioTipo);
            BigDecimal precioBase = obtenerPrecioBaseProducto(producto, detReq.getPrecioUnitario());
            if (precioBase == null) {
                throw new IllegalArgumentException("Precio base no definido para producto: " + detReq.getProductoId());
            }
            int cantidadTotal = detReq.getCantidad();
            if (detReq.getRetiros() != null && !detReq.getRetiros().isEmpty()) {
                cantidadTotal = detReq.getRetiros().stream().mapToInt(r -> r.getCantidad() == null ? 0 : r.getCantidad()).sum();
            }
            det.setCantidad(cantidadTotal);
            det.setPrecioTipo(precioTipo);
            det.setPrecioBase(precioBase);
            det.setPrecioUnitario(detReq.getPrecioUnitario());
            trace100("NP_INPUT_REQUEST",
                    nota,
                    null,
                    producto,
                    cantidadTotal,
                    detReq.getPrecioUnitario(),
                    null,
                    null,
                    null,
                    null);
            BigDecimal total = detReq.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(cantidadTotal))
                    .setScale(2, RoundingMode.HALF_UP);
            det.setTotal(total);
            if (detReq.getRetiros() != null) {
                for (NotaPedidoDetalleRetiroRequest retiroReq : detReq.getRetiros()) {
                    if (retiroReq.getCantidad() != null && retiroReq.getCantidad() > 0) {
                        NotaPedidoDetalleAlmacen retiro = new NotaPedidoDetalleAlmacen();
                        retiro.setDetalle(det);
                        Almacen alm = almacenRepository.findById(retiroReq.getAlmacenId())
                                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado: " + retiroReq.getAlmacenId()));
                        retiro.setAlmacen(alm);
                        retiro.setCantidad(retiroReq.getCantidad());
                        det.getRetirosPorAlmacen().add(retiro);
                    }
                }
            }
            nota.getDetalles().add(det);
        }

        asignarAjuste(nota, request, BigDecimal.ZERO);
        TotalesNota totales = recalcularNotaPedidoConAjuste(nota, nota.getDetalles());
        logDetallesNotaPedido(nota);
        logTotalesNotaPedido(nota, "APROBAR");
        logDetallesNotaPedido(nota);
        logTotalesNotaPedido(nota, "ACTUALIZAR");
        boolean aprobar = Boolean.TRUE.equals(request.getAprobar());
        EstadoNotaPedido estadoBefore = nota.getEstado();
        String serieBefore = nota.getSerie();
        Integer corrBefore = nota.getCorrelativo();
        nota.setEstado(aprobar ? EstadoNotaPedido.CONFIRMADA : EstadoNotaPedido.PENDIENTE);
        if (aprobar && nota.getFechaAprobacion() == null) {
            nota.setFechaAprobacion(LocalDateTime.now(ZONA_LIMA));
        }

        NotaPedido guardado;
        if (aprobar) {
            if (nota.getSerie() == null || nota.getCorrelativo() == null) {
                NumeroDocumento numero = obtenerNumeroNotaPedidoC001();
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
            }
            guardado = guardarNotaPedidoConReintento(nota);
            log.info("[NP_NUM] source=UI_EDITAR notaId={} beforeSerie={} beforeCorr={} afterSerie={} afterCorr={} estadoBefore={} estadoAfter={}",
                    guardado.getId(),
                    serieBefore,
                    corrBefore,
                    guardado.getSerie(),
                    guardado.getCorrelativo(),
                    estadoBefore,
                    guardado.getEstado());
        } else {
            trace100NotaDetalles("NP_BEFORE_SAVE", nota);
            guardado = notaPedidoRepository.save(nota);
        }
        log.debug("[DEV][NotaPedido] notaId={} total_bruto={} ajuste_monto={} total_final={} diff_centavos={}",
                guardado.getId(),
                totales.totalBruto,
                totales.ajusteMonto,
                totales.total,
                totales.diffCentavos);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public ComprobanteVentaResponse guardarBorrador(Long notaPedidoId, NotaPedidoFacturarRequest request) {
        if (request == null || request.getTipo() == null) {
            throw new IllegalArgumentException("Tipo de comprobante es obligatorio");
        }
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.isVentaConfirmada()) {
            throw new IllegalStateException("No se puede facturar: la nota de pedido ya fue marcada como venta");
        }
        validarNotaNoCerrada(notaPedidoId);
        trace100NotaDetalles("NP_DB", nota);
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("Solo se pueden facturar notas confirmadas");
        }
        asegurarSerieCorrelativoNota(nota);
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        if (nota.getVendedor() == null) {
            throw new IllegalArgumentException("Debe seleccionar un vendedor en la Nota de Pedido");
        }
        validarTipoComprobanteCliente(nota.getCliente(), request.getTipo());
        TipoPagoComprobante tipoPago = TipoPagoComprobante.normalizarRequest(request.getTipoPago());
        request.setTipoPago(tipoPago);
        validarParametrosFacturacion(request);
        Almacen almacenPrincipal = obtenerPrimerAlmacen(nota);
        if (almacenPrincipal == null) {
            throw new IllegalArgumentException("No se pudo determinar el almacén de retiro para el comprobante");
        }

        ComprobanteVenta borrador = comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(notaPedidoId, EstadoComprobanteVenta.BORRADOR)
                .orElseGet(ComprobanteVenta::new);
        if (borrador.getId() == null) {
            borrador.setNotaPedido(nota);
            borrador.setCliente(nota.getCliente());
            Funcionario funcionarioNota = validarFuncionarioRequerido(nota.getVendedor());
            borrador.setFuncionario(funcionarioNota);
            Usuario usuario = obtenerUsuarioActual();
            if (usuario == null || usuario.getId() == null) {
                throw new IllegalStateException("No se pudo resolver el usuario autenticado");
            }
            borrador.setUsuario(crearReferenciaUsuario(usuario.getId()));
        } else {
            borrador.getDetalles().clear();
        }
        Funcionario funcionarioNota = resolverFuncionarioNota(nota, borrador);
        if (funcionarioNota != null) {
            asignarFuncionario(borrador, funcionarioNota);
        }
        borrador.setTipo(request.getTipo());
        receptorSnapshotService.aplicarSnapshot(borrador, nota.getCliente(), nota);
        borrador.setEstado(EstadoComprobanteVenta.BORRADOR);
        borrador.setSerie(null);
        borrador.setCorrelativo(null);
        borrador.setAlmacen(almacenPrincipal);
        LocalDateTime ahora = LocalDateTime.now(ZONA_LIMA);
        LocalDateTime fechaEmision = request.getFechaEmision() != null
                ? request.getFechaEmision().atTime(ahora.toLocalTime())
                : ahora;
        borrador.setFechaEmision(fechaEmision);
        borrador.setFechaEmisionReal(null);
        borrador.setFechaAnulacion(null);
        borrador.setEmitidoPor(null);
        borrador.setAnuladoPor(null);
        borrador.setFormaPago(request.getFormaPago());
        borrador.setTipoPago(tipoPago);
        borrador.setFechaVencimiento(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getFechaVencimiento() : null);
        borrador.setCuotas(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getCuotas() : null);
        borrador.setFrecuenciaDias(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getFrecuenciaDias() : null);
        borrador.setObservaciones(request.getObservaciones());
        ajusteSnapshotService.aplicarSnapshotAjuste(borrador, nota);

        validarTotalesNotaDetalle(nota);
        logDetallesNotaPedido(nota);
        logTotalesNotaPedido(nota, "BORRADOR");
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            if (det.getPrecioUnitario() == null) {
                throw new IllegalArgumentException("Precio unitario inválido para el producto " + det.getProducto().getNombre());
            }
            if (det.getPrecioTipo() == null) {
                throw new IllegalArgumentException("Tipo de precio no definido para el producto " + det.getProducto().getNombre());
            }
            ComprobanteVentaDetalle detalle = new ComprobanteVentaDetalle();
            detalle.setComprobanteVenta(borrador);
            detalle.setProducto(det.getProducto());
            detalle.setCantidad(det.getCantidad());
            BigDecimal precioFinal = det.getPrecioUnitarioFinal() != null
                    ? det.getPrecioUnitarioFinal()
                    : calcularPrecioUnitarioFinal(det);
            detalle.setPrecioUnitario(precioFinal);
            trace100("CV_MAPPED",
                    nota,
                    borrador,
                    det.getProducto(),
                    det.getCantidad(),
                    precioFinal,
                    null,
                    null,
                    null,
                    null);
            detalle.setPrecioTipo(det.getPrecioTipo());
            detalle.setPrecioBase(det.getPrecioBase());
            recalcularTotalesDetalleComprobante(detalle, det);
            borrador.getDetalles().add(detalle);
        }
        TotalesDetalle totales = aplicarTotalesComprobanteDesdeNota(borrador, borrador.getDetalles(), nota);
        borrador.setSubtotal(totales.subtotal);
        borrador.setIgv(totales.igv);
        borrador.setTotal(totales.total);
        trace100ComprobanteDetalles("CV_BEFORE_SAVE", borrador);
        logComprobanteMap(borrador, nota, "BORRADOR");

        ComprobanteVenta guardado = comprobanteVentaRepository.save(borrador);
        logComprobanteSaved(guardado, "BORRADOR");
        logTotalesComprobante(guardado, "BORRADOR");
        return mapearComprobanteRespuesta(guardado, nota, List.of());
    }

    @Transactional
    public ComprobanteVentaResponse emitirBorrador(Long comprobanteId) {
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() == EstadoComprobanteVenta.EMITIDA) {
            if (comprobante.getSerie() != null && comprobante.getCorrelativo() != null && comprobante.getNumero() != null) {
                NotaPedido nota = comprobante.getNotaPedido();
                return mapearComprobanteRespuesta(comprobante, nota, List.of());
            }
        } else if (comprobante.getEstado() != EstadoComprobanteVenta.BORRADOR) {
            throw new IllegalStateException("Solo se pueden emitir comprobantes en borrador");
        }
        if (comprobante.getTipoPago() == null) {
            throw new IllegalArgumentException("El tipo de pago es obligatorio para emitir el comprobante");
        }
        NotaPedido nota = comprobante.getNotaPedido();
        if (nota == null) {
            throw new IllegalStateException("El comprobante no tiene nota de pedido asociada");
        }
        if (nota.isVentaConfirmada()) {
            throw new IllegalStateException("No se puede emitir: la nota de pedido ya fue marcada como venta");
        }
        trace100NotaDetalles("NP_DB", nota);
        trace100ComprobanteDetalles("CV_DB", comprobante);
        if (comprobante.getDireccion() == null || comprobante.getDireccion().isBlank()) {
            comprobante.setDireccion(nota.getDireccion() != null ? nota.getDireccion() : nota.getCliente().getDireccion());
        }
        if (comprobante.getDistrito() == null) {
            comprobante.setDistrito(nota.getDistrito() != null ? nota.getDistrito() : nota.getCliente().getDistrito());
        }
        receptorSnapshotService.aplicarSnapshot(comprobante, nota.getCliente(), nota);
        ajusteSnapshotService.aplicarSnapshotAjuste(comprobante, nota);
        validarTipoComprobanteCliente(nota.getCliente(), comprobante.getTipo());
        validarNotaNoCerrada(nota.getId());
        validarTotalesNotaDetalle(nota);
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("La nota de pedido no está confirmada");
        }
        if (comprobanteVentaRepository.existsByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.EMITIDA)) {
            throw new IllegalStateException("La nota de pedido ya tiene un comprobante emitido");
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        nota.getDetalles().forEach(det -> {
            validarRetirosDetalleEntidad(det);
            det.getRetirosPorAlmacen().forEach(ret -> {
                int stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(det.getProducto().getId(), ret.getAlmacen().getId())
                        .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                        .orElse(0);
                if (ret.getCantidad() > stock) {
                    String productoLabel = buildProductoLabel(det.getProducto());
                    throw new IllegalArgumentException("Stock insuficiente en almacén " + ret.getAlmacen().getNombre()
                            + " para el producto " + productoLabel);
                }
            });
        });

        if (comprobante.getAlmacen() == null) {
            Almacen almacen = obtenerPrimerAlmacen(nota);
            if (almacen == null) {
                throw new IllegalArgumentException("No se pudo determinar el almacén para el comprobante");
            }
            comprobante.setAlmacen(almacen);
        }

        if (comprobante.getSerie() == null || comprobante.getCorrelativo() == null || comprobante.getNumero() == null) {
            NumeroDocumento numero = obtenerNumeroEmision(comprobante.getTipo());
            comprobante.setSerie(numero.getSerie());
            comprobante.setCorrelativo(numero.getCorrelativo());
            comprobante.setNumero(numero.getNumero());
        }
        comprobante.setEstado(EstadoComprobanteVenta.EMITIDA);
        comprobante.setSunatEstado(SunatEstado.PENDIENTE);
        comprobante.setSunatMensaje(null);
        if (comprobante.getFechaEmision() == null) {
            comprobante.setFechaEmision(LocalDate.now(ZONA_LIMA).atStartOfDay());
        }
        comprobante.setFechaEmisionReal(LocalDateTime.now(ZONA_LIMA));
        Usuario usuarioActual = obtenerUsuarioActual();
        if (usuarioActual == null || usuarioActual.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        comprobante.setEmitidoPor(crearReferenciaUsuario(usuarioActual.getId()));
        Funcionario funcionarioNota = validarFuncionarioRequerido(resolverFuncionarioNota(nota, comprobante));
        asignarFuncionario(comprobante, funcionarioNota);
        TotalesDetalle totales = calcularTotalesDetalle(comprobante.getDetalles());
        comprobante.setSubtotal(totales.subtotal);
        comprobante.setIgv(totales.igv);
        comprobante.setTotal(totales.total);
        trace100ComprobanteDetalles("CV_BEFORE_SAVE_EMITIR", comprobante);
        logComprobanteMap(comprobante, nota, "EMITIR");

        ComprobanteVenta guardado = null;
        for (int intento = 0; intento < 2; intento++) {
            try {
                guardado = comprobanteVentaRepository.save(comprobante);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (intento >= 1) {
                    throw new ValidationException(Map.of("serie", "Número de comprobante duplicado, intente nuevamente"));
                }
                NumeroDocumento numero = obtenerNumeroEmision(comprobante.getTipo());
                comprobante.setSerie(numero.getSerie());
                comprobante.setCorrelativo(numero.getCorrelativo());
                comprobante.setNumero(numero.getNumero());
            }
        }
        logComprobanteSaved(guardado, "EMITIR");
        List<Long> movimientoIds = registrarMovimientosVenta(guardado, nota);
        logTotalesComprobante(guardado, "EMITIDA");
        return mapearComprobanteRespuesta(guardado, nota, movimientoIds);
    }

    @Transactional
    public NotaPedidoResponse aprobar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        validarNotaNoCerrada(id);
        if (nota.getEstado() == EstadoNotaPedido.CANCELADA) {
            throw new IllegalStateException("La nota de pedido está cancelada");
        }
        if (nota.getEstado() == EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("La nota de pedido ya se encuentra confirmada");
        }
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            NumeroDocumento numero = obtenerNumeroNotaPedidoC001();
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
        }
        TotalesNota totales = recalcularNotaPedidoConAjuste(nota, nota.getDetalles());
        nota.setEstado(EstadoNotaPedido.CONFIRMADA);
        if (nota.getFechaAprobacion() == null) {
            nota.setFechaAprobacion(LocalDateTime.now(ZONA_LIMA));
        }
        NotaPedido guardado = guardarNotaPedidoConReintento(nota);
        if (guardado.getSerie() != null && guardado.getCorrelativo() != null) {
            log.info("[NP_SERIE_CORRELATIVO] notaPedidoId={} estado={} serie={} correlativo={}",
                    guardado.getId(),
                    guardado.getEstado(),
                    guardado.getSerie(),
                    guardado.getCorrelativo());
        }
        log.debug("[DEV][NotaPedido] notaId={} total_bruto={} ajuste_monto={} total_final={} diff_centavos={}",
                guardado.getId(),
                totales.totalBruto,
                totales.ajusteMonto,
                totales.total,
                totales.diffCentavos);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public NotaPedidoVentaConfirmadaResponse confirmarVenta(Long id, String motivo) {
        if (id == null) {
            throw new IllegalArgumentException("Nota de pedido inválida");
        }
        NotaPedido nota = notaPedidoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() == EstadoNotaPedido.CANCELADA) {
            throw new IllegalStateException("La nota de pedido está cancelada");
        }
        if (nota.isVentaConfirmada()) {
            throw new IllegalStateException("La nota de pedido ya fue marcada como venta");
        }
        if (existeComprobanteActivoParaNotaPedido(id)) {
            throw new IllegalStateException("No se puede marcar como venta: existe factura activa asociada");
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        String motivoFinal = motivo != null ? motivo.trim() : "";
        String notaLabel = buildLabelNotaPedido(nota);
        MovimientoResumen resumen = registrarMovimientosVentaNota(nota, notaLabel, motivoFinal, usuario);
        nota.setVentaConfirmada(true);
        nota.setFechaVentaConfirmada(LocalDateTime.now(ZONA_LIMA));
        nota.setVentaConfirmadaPor(crearReferenciaUsuario(usuario.getId()));
        nota.setMotivoVentaConfirmada(motivoFinal.isBlank() ? null : motivoFinal);
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            nota.setEstado(EstadoNotaPedido.CONFIRMADA);
            if (nota.getFechaAprobacion() == null) {
                nota.setFechaAprobacion(LocalDateTime.now(ZONA_LIMA));
            }
        }
        notaPedidoRepository.save(nota);
        String resumenTxt = "Se registraron " + resumen.movimientosCreados
                + " movimientos de salida (" + resumen.totalUnidades + " unidades).";
        NotaPedidoVentaConfirmadaResponse resp = new NotaPedidoVentaConfirmadaResponse();
        resp.setNotaPedidoId(nota.getId());
        resp.setVentaConfirmada(nota.isVentaConfirmada());
        resp.setFechaVentaConfirmada(nota.getFechaVentaConfirmada());
        resp.setVentaConfirmadaPorId(usuario.getId());
        resp.setVentaConfirmadaPorNombre(resolveUsuarioNombre(usuario));
        resp.setMotivoVentaConfirmada(nota.getMotivoVentaConfirmada());
        resp.setMovimientosCreados(resumen.movimientosCreados);
        resp.setTotalUnidades(resumen.totalUnidades);
        resp.setMovimientoStockIds(resumen.movimientoIds);
        resp.setResumen(resumenTxt);
        return resp;
    }

    @Transactional
    public NotaPedidoResponse cancelar(Long id) {
        return cancelar(id, null);
    }

    @Transactional
    public NotaPedidoResponse cancelar(Long id, String motivo) {
        NotaPedido nota = notaPedidoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() == EstadoNotaPedido.CANCELADA) {
            return mapearRespuesta(nota);
        }
        if (existeComprobanteActivoParaNotaPedido(id)) {
            throw new IllegalStateException("No se puede cancelar: existe factura activa asociada");
        }
        String motivoFinal = motivo != null ? motivo.trim() : "";
        if (motivoFinal.isBlank()) {
            throw new IllegalArgumentException("Motivo de cancelación es obligatorio");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (nota.isVentaConfirmada()) {
            registrarMovimientosCancelacionVenta(nota, motivoFinal, usuario);
        }
        nota.setEstado(EstadoNotaPedido.CANCELADA);
        nota.setFechaCancelacion(LocalDateTime.now(ZONA_LIMA));
        nota.setCanceladoPor(usuario != null ? crearReferenciaUsuario(usuario.getId()) : null);
        nota.setMotivoCancelacion(motivoFinal);
        log.info("[NP_CANCEL] notaId={} usuarioId={} fechaCancelacion={} ventaConfirmada={}",
                nota.getId(),
                usuario != null ? usuario.getId() : null,
                nota.getFechaCancelacion(),
                nota.isVentaConfirmada());
        trace100NotaDetalles("NP_BEFORE_SAVE", nota);
        return mapearRespuesta(notaPedidoRepository.save(nota));
    }

    private void validarNotaNoCerrada(Long notaPedidoId) {
        if (notaPedidoId == null) {
            return;
        }
        if (comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(notaPedidoId,
                List.of(EstadoComprobanteVenta.EMITIDA, EstadoComprobanteVenta.ANULADO_POR_BAJA,
                        EstadoComprobanteVenta.ANULADO_POR_NC))) {
            throw new ConflictException("Nota de Pedido cerrada: ya tiene comprobante EMITIDA/ANULADO");
        }
    }

    private boolean existeComprobanteActivoParaNotaPedido(Long notaPedidoId) {
        if (notaPedidoId == null) {
            return false;
        }
        return comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(
                notaPedidoId,
                ESTADOS_COMPROBANTE_ACTIVO);
    }

    private NotaPedidoResponse mapearRespuesta(NotaPedido nota) {
        NotaPedidoResponse resp = new NotaPedidoResponse();
        resp.setId(nota.getId());
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(buildNumeroNota(nota));
        if (nota.getCliente() != null) {
            resp.setClienteId(nota.getCliente().getId());
            resp.setClienteNombre(buildNombreCliente(nota.getCliente()));
            resp.setClienteTipoId(nota.getCliente().getTipoCliente() != null ? nota.getCliente().getTipoCliente().getId() : null);
            resp.setClienteTipoPersonaCodigo(nota.getCliente().getTipoPersona() != null
                    ? nota.getCliente().getTipoPersona().getCodigo()
                    : null);
            resp.setClienteDocumento(nota.getCliente().getNumeroDocumento());
            String rucCliente = nota.getCliente().getTipoPersona() != null
                    && "JURIDICA".equalsIgnoreCase(nota.getCliente().getTipoPersona().getCodigo())
                    ? nota.getCliente().getNumeroDocumento()
                    : nota.getCliente().getRuc();
            resp.setClienteRuc(rucCliente);
            resp.setClienteDireccion(nota.getCliente().getDireccion());
        }
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        log.info("[NP_TIME] dbLocal fechaCreacion={} fechaAprobacion={} zone={}",
                nota.getFechaCreacion(),
                nota.getFechaAprobacion(),
                ZoneId.systemDefault());
        resp.setFechaCreacion(nota.getFechaCreacion());
        resp.setCreadoPorNombre(resolveUsuarioNombre(nota.getUsuario()));
        resp.setVentaConfirmada(nota.isVentaConfirmada());
        resp.setFechaVentaConfirmada(nota.getFechaVentaConfirmada());
        resp.setVentaConfirmadaPorId(nota.getVentaConfirmadaPor() != null ? nota.getVentaConfirmadaPor().getId() : null);
        resp.setVentaConfirmadaPorNombre(resolveUsuarioNombre(nota.getVentaConfirmadaPor()));
        resp.setMotivoVentaConfirmada(nota.getMotivoVentaConfirmada());
        if (nota.getAjusteTipo() != null) {
            resp.setAjusteTipo(nota.getAjusteTipo().name());
        }
        if (nota.getAjusteForma() != null) {
            resp.setAjusteForma(nota.getAjusteForma().name());
        }
        resp.setAjusteValor(nota.getAjusteValor());
        resp.setAjusteMonto(nota.getAjusteMonto());
        if (nota.getVendedor() != null) {
            resp.setFuncionarioId(nota.getVendedor().getId());
            resp.setVendedorNombre(buildNombreCompleto(nota.getVendedor().getApellidoPaterno(),
                    nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres()));
        }
        Map<Long, List<StockPorAlmacenResponse>> stockCache = new HashMap<>();
        List<NotaPedidoDetalleResponse> dets = nota.getDetalles() == null ? List.of()
                : nota.getDetalles().stream().map(det -> {
                    NotaPedidoDetalleResponse d = new NotaPedidoDetalleResponse();
                    Long productoId = det.getProducto() != null ? det.getProducto().getId() : null;
                    d.setProductoId(productoId);
                    if (det.getProducto() != null) {
                        d.setProductoNombre(det.getProducto().getNombre());
                        d.setProductoSku(det.getProducto().getCodigoInventario());
                    }
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setPrecioUnitarioFinal(det.getPrecioUnitarioFinal());
                    d.setPrecioBase(det.getPrecioBase());
                    d.setPrecioTipo(det.getPrecioTipo() != null ? det.getPrecioTipo().name() : null);
                    d.setTotal(det.getTotalItem() != null ? det.getTotalItem() : det.getTotal());
                    d.setSubtotalItem(det.getSubtotalItem());
                    d.setIgvItem(det.getIgvItem());
                    d.setTotalItem(det.getTotalItem());
                    d.setIgvPorcentaje(det.getIgvPorcentaje());
                    d.setPrecioIncluyeIgv(det.getPrecioIncluyeIgv());
                    d.setDescuentoTipo(det.getDescuentoTipo() != null ? det.getDescuentoTipo().name() : null);
                    d.setDescuentoValor(det.getDescuentoValor());
                    d.setIncrementoTipo(det.getIncrementoTipo() != null ? det.getIncrementoTipo().name() : null);
                    d.setIncrementoValor(det.getIncrementoValor());
                    d.setAjusteMonto(null);
                    d.setTotalAjustado(null);
                    if (productoId != null) {
                        d.setStockPorAlmacen(stockCache.computeIfAbsent(productoId, this::obtenerStockProducto));
                    }
                    if (det.getRetirosPorAlmacen() != null) {
                        d.setRetiros(det.getRetirosPorAlmacen().stream().map(r -> {
                            RetirosDetalleResponse rr = new RetirosDetalleResponse();
                            rr.setAlmacenId(r.getAlmacen() != null ? r.getAlmacen().getId() : null);
                            rr.setCantidad(r.getCantidad());
                            return rr;
                        }).collect(Collectors.toList()));
                    }
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        if (nota.getId() != null) {
            resp.setTieneComprobanteActivo(existeComprobanteActivoParaNotaPedido(nota.getId()));
            comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.EMITIDA).ifPresent(comp -> {
                resp.setTieneComprobante(true);
                resp.setComprobanteNumero(comp.getNumero());
                resp.setComprobanteEmitidoId(comp.getId());
                resp.setComprobanteEstado(EstadoComprobanteVenta.EMITIDA.name());
                resp.setComprobanteId(comp.getId());
            });
            if (resp.getComprobanteEstado() == null) {
                comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.ANULADO_POR_NC).ifPresent(comp -> {
                    resp.setTieneComprobante(true);
                    resp.setComprobanteNumero(comp.getNumero());
                    resp.setComprobanteEstado(EstadoComprobanteVenta.ANULADO_POR_NC.name());
                    resp.setComprobanteId(comp.getId());
                });
            }
            if (resp.getComprobanteEstado() == null) {
                comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.ANULADO_POR_BAJA).ifPresent(comp -> {
                    resp.setTieneComprobante(true);
                    resp.setComprobanteNumero(comp.getNumero());
                    resp.setComprobanteEstado(EstadoComprobanteVenta.ANULADO_POR_BAJA.name());
                    resp.setComprobanteId(comp.getId());
                });
            }
            comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.BORRADOR).ifPresent(comp -> {
                resp.setComprobanteBorradorId(comp.getId());
                resp.setComprobanteBorrador(mapearComprobanteRespuesta(comp, nota, List.of()));
            });
        }
        return resp;
    }

    private void calcularTotalesNotaConAjuste(NotaPedido nota, List<NotaPedidoDetalleResponse> dets) {
        if (dets == null || dets.isEmpty()) {
            return;
        }
        BigDecimal ajusteSubtotal = nota != null && nota.getAjusteMonto() != null ? nota.getAjusteMonto() : BigDecimal.ZERO;
        List<ItemAjusteNota> items = new ArrayList<>();
        BigDecimal subtotalBase = BigDecimal.ZERO;
        for (NotaPedidoDetalleResponse det : dets) {
            BigDecimal base = resolverTotalBaseDetalle(det);
            items.add(new ItemAjusteNota(det, base));
            subtotalBase = subtotalBase.add(base);
        }
        if (subtotalBase.signum() == 0) {
            for (ItemAjusteNota item : items) {
                item.det.setAjusteMonto(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                item.det.setTotalAjustado(item.totalBase);
            }
            return;
        }
        if (ajusteSubtotal.signum() == 0) {
            for (ItemAjusteNota item : items) {
                item.det.setAjusteMonto(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                item.det.setTotalAjustado(item.totalBase);
            }
            return;
        }
        BigDecimal ajusteAcumulado = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            ItemAjusteNota item = items.get(i);
            BigDecimal ajusteItem;
            if (i == items.size() - 1) {
                ajusteItem = ajusteSubtotal.subtract(ajusteAcumulado);
            } else {
                ajusteItem = ajusteSubtotal.multiply(item.totalBase)
                        .divide(subtotalBase, 6, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP);
                ajusteAcumulado = ajusteAcumulado.add(ajusteItem);
            }
            BigDecimal totalAjustado = item.totalBase.add(ajusteItem).setScale(2, RoundingMode.HALF_UP);
            item.det.setAjusteMonto(ajusteItem);
            item.det.setTotalAjustado(totalAjustado);
        }
    }

    private BigDecimal resolverTotalBaseDetalle(NotaPedidoDetalleResponse det) {
        BigDecimal base = det.getTotal();
        if (base == null) {
            BigDecimal precio = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            base = precio.multiply(BigDecimal.valueOf(cantidad));
        }
        return base.setScale(2, RoundingMode.HALF_UP);
    }

    private static final class ItemAjusteNota {
        private final NotaPedidoDetalleResponse det;
        private final BigDecimal totalBase;

        private ItemAjusteNota(NotaPedidoDetalleResponse det, BigDecimal totalBase) {
            this.det = det;
            this.totalBase = totalBase;
        }
    }

    private static final class DetalleBuildInput {
        private final NotaPedidoDetalleRequest request;
        private final Producto producto;

        private DetalleBuildInput(NotaPedidoDetalleRequest request, Producto producto) {
            this.request = request;
            this.producto = producto;
        }
    }

    private List<StockPorAlmacenResponse> obtenerStockProducto(Long productoId) {
        if (productoId == null) {
            return List.of();
        }
        return stockAlmacenRepository.findByProductoId(productoId).stream().map(sa -> {
            StockPorAlmacenResponse stock = new StockPorAlmacenResponse();
            stock.setAlmacenId(sa.getAlmacen() != null ? sa.getAlmacen().getId() : null);
            stock.setAlmacen(sa.getAlmacen() != null ? sa.getAlmacen().getNombre() : null);
            stock.setStock(sa.getStock());
            return stock;
        }).collect(Collectors.toList());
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

    private BigDecimal obtenerPrecioBaseProducto(Producto producto, BigDecimal precioFallback) {
        BigDecimal base = producto != null ? producto.getPrecioUnitario() : null;
        return base != null ? base : precioFallback;
    }

    private void validarPrecioDisponible(Producto producto, TipoPrecioProducto tipo) {
        return;
    }

    private void validarPrecioOferta(Cliente cliente, TipoPrecioProducto tipo) {
        return;
    }

    private void validarParametrosFacturacion(NotaPedidoFacturarRequest request) {
        if (request.getFormaPago() == null) {
            throw new IllegalArgumentException("La forma de pago es obligatoria");
        }
        if (request.getTipoPago() == null) {
            throw new IllegalArgumentException("El tipo de pago es obligatorio");
        }
        if (request.getFormaPago() == FormaPagoComprobante.CONTADO) {
            if (TipoPagoComprobante.esAbonos(request.getTipoPago())) {
                throw new IllegalArgumentException("Las letras/abonos requieren forma de pago crédito");
            }
        } else {
            if (!TipoPagoComprobante.esAbonos(request.getTipoPago())) {
                throw new IllegalArgumentException("El tipo de pago para crédito debe ser LETRAS o ABONOS");
            }
            if (request.getFechaVencimiento() == null) {
                throw new IllegalArgumentException("La fecha de vencimiento es obligatoria para crédito");
            }
            if (TipoPagoComprobante.esAbonos(request.getTipoPago())) {
                if (request.getCuotas() == null || request.getCuotas() < 1) {
                    throw new IllegalArgumentException("El número de letras/abonos debe ser mayor a cero");
                }
                if (request.getFrecuenciaDias() == null || request.getFrecuenciaDias() < 1) {
                    throw new IllegalArgumentException("La frecuencia en días debe ser mayor a cero");
                }
            }
        }
    }

    private void validarTipoComprobanteCliente(Cliente cliente, TipoComprobanteVenta tipo) {
        ClienteReceptorMapper.map(cliente, tipo);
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

    private NumeroDocumento obtenerNumeroEmision(TipoComprobanteVenta tipo) {
        TipoSerie tipoSerie = tipo == TipoComprobanteVenta.FACTURA ? TipoSerie.FACTURA : TipoSerie.BOLETA;
        try {
            return seriesService.siguienteActivo(tipoSerie);
        } catch (IllegalArgumentException ex) {
            String etiqueta = tipo == TipoComprobanteVenta.FACTURA ? "FACTURA" : "BOLETA";
            throw new ValidationException(Map.of("serie", "No hay serie activa para " + etiqueta));
        }
    }

    private Funcionario resolverFuncionarioNota(NotaPedido nota, ComprobanteVenta comprobante) {
        Funcionario funcionario = nota != null ? nota.getVendedor() : null;
        if (funcionario == null && comprobante != null) {
            funcionario = comprobante.getFuncionario();
            if (funcionario == null) {
                funcionario = comprobante.getFuncionario();
            }
        }
        return funcionario;
    }

    private Funcionario validarFuncionarioRequerido(Funcionario funcionario) {
        if (funcionario == null) {
            throw new ValidationException(Map.of("funcionario_id", "funcionario_id requerido"));
        }
        return funcionario;
    }

    private void asignarFuncionario(ComprobanteVenta comprobante, Funcionario funcionario) {
        if (comprobante == null || funcionario == null) {
            return;
        }
        comprobante.setFuncionario(funcionario);
        comprobante.setFuncionario(funcionario);
    }

    private Funcionario validarVendedor(Long id) {
        Funcionario func = funcionarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vendedor no encontrado"));
        if (func.getEstado() != EstadoRegistro.ACTIVO) {
            throw new IllegalArgumentException("El vendedor no está activo");
        }
        if (func.getTipoFuncionario() == null || func.getTipoFuncionario().getId() == null
                || func.getTipoFuncionario().getId() != 4L) {
            throw new IllegalArgumentException("El funcionario seleccionado no es vendedor");
        }
        return func;
    }

    private String normalizarFiltroLike(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim().toLowerCase(Locale.ROOT);
        if (limpio.isEmpty()) {
            return null;
        }
        return "%" + limpio + "%";
    }

    private List<EstadoNotaPedido> parsearEstados(List<String> estadosRaw) {
        if (estadosRaw == null || estadosRaw.isEmpty()) {
            return Collections.emptyList();
        }
        List<EstadoNotaPedido> estados = new ArrayList<>();
        for (String raw : estadosRaw) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                estados.add(EstadoNotaPedido.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                // ignorar estados desconocidos
            }
        }
        return estados;
    }

    private NumeroDocumento obtenerNumeroEmision(TipoSerie tipoSerie, String etiqueta) {
        try {
            return seriesService.siguienteActivo(tipoSerie);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(Map.of("serie", "No hay serie activa para " + etiqueta));
        }
    }

    private NumeroDocumento obtenerNumeroPreview(TipoSerie tipoSerie) {
        try {
            Series serie = seriesService.obtenerSerieActiva(tipoSerie);
            int siguiente = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
            String numero = serie.getSerie() + "-" + String.format("%08d", siguiente);
            return new NumeroDocumento(serie.getSerie(), siguiente, numero);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(Map.of("serie", "No hay serie activa para " + tipoSerie));
        }
    }

    private NotaPedido guardarNotaPedidoConReintento(NotaPedido nota) {
        for (int intento = 0; intento < 3; intento++) {
            try {
                trace100NotaDetalles("NP_BEFORE_SAVE", nota);
                return notaPedidoRepository.save(nota);
            } catch (DataIntegrityViolationException ex) {
                if (intento >= 2) {
                    throw new ValidationException(Map.of("serie", "Número de nota de pedido duplicado, intente nuevamente"));
                }
                NumeroDocumento numero = obtenerNumeroNotaPedidoC001();
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
            }
        }
        trace100NotaDetalles("NP_BEFORE_SAVE", nota);
        return notaPedidoRepository.save(nota);
    }

    private NumeroDocumento obtenerNumeroNotaPedidoC001() {
        try {
            return seriesService.siguiente(TipoSerie.NOTA_PEDIDO, "C001");
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(Map.of("serie", "No hay serie activa para NOTA_PEDIDO C001"));
        }
    }

    private void asegurarSerieCorrelativoNota(NotaPedido nota) {
        if (nota == null) {
            return;
        }
        if (nota.getSerie() != null && nota.getCorrelativo() != null) {
            return;
        }
        NumeroDocumento numero = obtenerNumeroNotaPedidoC001();
        nota.setSerie(numero.getSerie());
        nota.setCorrelativo(numero.getCorrelativo());
        NotaPedido guardado = guardarNotaPedidoConReintento(nota);
        if (guardado.getSerie() != null) {
            nota.setSerie(guardado.getSerie());
        }
        if (guardado.getCorrelativo() != null) {
            nota.setCorrelativo(guardado.getCorrelativo());
        }
    }

    private String buildNombreCompleto(String apPat, String apMat, String nombres) {
        StringBuilder sb = new StringBuilder();
        if (apPat != null && !apPat.isBlank()) sb.append(apPat.trim()).append(" ");
        if (apMat != null && !apMat.isBlank()) sb.append(apMat.trim()).append(" ");
        if (nombres != null && !nombres.isBlank()) sb.append(nombres.trim());
        String res = sb.toString().trim();
        return res.isEmpty() ? nombres : res;
    }

    private String resolveUsuarioNombre(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        if (usuario.getPersona() != null && !usuario.getPersona().isBlank()) {
            return usuario.getPersona();
        }
        return usuario.getUsuario();
    }

    private String buildProductoLabel(Producto producto) {
        if (producto == null) {
            return "producto";
        }
        String codigo = producto.getCodigoInventario() != null ? producto.getCodigoInventario().trim() : "";
        String nombre = producto.getNombre() != null ? producto.getNombre().trim() : "";
        if (!codigo.isEmpty() && !nombre.isEmpty()) {
            return codigo + " - " + nombre;
        }
        if (!codigo.isEmpty()) {
            return codigo;
        }
        if (!nombre.isEmpty()) {
            return nombre;
        }
        if (producto.getId() != null) {
            return "producto " + producto.getId();
        }
        return "producto";
    }

    private String resolveProductoLabel(Long productoId) {
        if (productoId == null) {
            return "producto";
        }
        return productoRepository.findById(productoId)
                .map(this::buildProductoLabel)
                .orElse("producto " + productoId);
    }

    private void validarRetiros(NotaPedidoDetalleRequest detReq, Long productoId) {
        List<NotaPedidoDetalleRetiroRequest> retiros = detReq.getRetiros();
        if (retiros == null || retiros.isEmpty()) {
            if (detReq.getCantidad() == null || detReq.getCantidad() < 1) {
                throw new IllegalArgumentException("Cantidad inválida para el producto " + productoId);
            }
            return;
        }
        int total = 0;
        Map<Long, Integer> stockMap = new HashMap<>();
        for (NotaPedidoDetalleRetiroRequest r : retiros) {
            if (r.getCantidad() == null || r.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cantidad inválida en retiro de almacén " + r.getAlmacenId());
            }
            total += r.getCantidad();
            Almacen alm = almacenRepository.findById(r.getAlmacenId())
                    .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado: " + r.getAlmacenId()));
            if (!alm.isActivo()) {
                throw new IllegalArgumentException("Almacén inactivo: " + r.getAlmacenId());
            }
            int stockDisponible = stockMap.computeIfAbsent(r.getAlmacenId(), almId ->
                    stockAlmacenRepository.findByProductoIdAndAlmacenId(productoId, almId)
                            .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                            .orElse(0));
            if (r.getCantidad() > stockDisponible) {
                String productoLabel = resolveProductoLabel(productoId);
                throw new IllegalArgumentException("Stock insuficiente en almacén " + r.getAlmacenId() + " para el producto " + productoLabel);
            }
        }
        if (total <= 0) {
            throw new IllegalArgumentException("La suma de retiros debe ser mayor a cero para el producto " + productoId);
        }
        if (detReq.getCantidad() != null && detReq.getCantidad() > 0 && !detReq.getCantidad().equals(total)) {
            throw new IllegalArgumentException("La suma de retiros debe coincidir con la cantidad del detalle para el producto " + productoId);
        }
        detReq.setCantidad(detReq.getCantidad() == null || detReq.getCantidad() < 1 ? total : detReq.getCantidad());
    }

    @Transactional(readOnly = true)
    public NotaPedidoResponse obtener(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        return mapearRespuesta(nota);
    }

    @Transactional(readOnly = true)
    public List<NotaPedidoListadoResponse> listar() {
        long totalStart = System.nanoTime();
        long count = notaPedidoRepository.count();
        Pageable pageable = null;
        boolean paged = false;
        if (count > LISTAR_THRESHOLD) {
            pageable = PageRequest.of(0, LISTAR_DEFAULT_SIZE, Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"));
            paged = true;
            log.warn("[NP_PERF] paged=true reason=THRESHOLD total={} size={}", count, LISTAR_DEFAULT_SIZE);
        }
        long findStart = System.nanoTime();
        List<NotaPedido> lista;
        if (pageable == null) {
            lista = notaPedidoRepository.findAll(
                    Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"));
        } else {
            lista = notaPedidoRepository.findAll(pageable).getContent();
        }
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<Long> ids = lista.stream().map(NotaPedido::getId).collect(Collectors.toList());
        List<ComprobanteVenta> comps = ids.isEmpty()
                ? Collections.emptyList()
                : comprobanteVentaRepository.findByNotaPedidoIdIn(ids);
        int compsFetched = comps.size();
        Map<Long, List<ComprobanteVenta>> compsByNota = comps.stream()
                .filter(comp -> comp.getNotaPedido() != null)
                .collect(Collectors.groupingBy(comp -> comp.getNotaPedido().getId()));
        List<NotaPedidoListadoResponse> resp = mapearListadoConComprobantes(lista, compsByNota);
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[NP_PERF] step=findAll_ms={}", findMs);
        log.info("[NP_PERF] step=map_ms={}", mapMs);
        log.info("[NP_PERF] rowsReturned={}", resp.size());
        log.info("[NP_PERF] idsCount={}", ids.size());
        log.info("[NP_PERF] comprobantesFetched={}", compsFetched);
        log.info("[NP_PERF] total_ms={}", totalMs);
        if (paged) {
            log.info("[NP_PERF] paged=true page=0 size={}", LISTAR_DEFAULT_SIZE);
        }
        return resp;
    }

    @Transactional(readOnly = true)
    public Page<NotaPedidoListadoResponse> listar(Pageable pageable) {
        long totalStart = System.nanoTime();
        Pageable effective = pageable == null
                ? PageRequest.of(0, LISTAR_DEFAULT_SIZE, Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"))
                : pageable;
        long findStart = System.nanoTime();
        Page<NotaPedido> page = notaPedidoRepository.findAll(effective);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<Long> ids = page.getContent().stream().map(NotaPedido::getId).collect(Collectors.toList());
        List<ComprobanteVenta> comps = ids.isEmpty()
                ? Collections.emptyList()
                : comprobanteVentaRepository.findByNotaPedidoIdIn(ids);
        int compsFetched = comps.size();
        Map<Long, List<ComprobanteVenta>> compsByNota = comps.stream()
                .filter(comp -> comp.getNotaPedido() != null)
                .collect(Collectors.groupingBy(comp -> comp.getNotaPedido().getId()));
        List<NotaPedidoListadoResponse> content = mapearListadoConComprobantes(page.getContent(), compsByNota);
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[NP_PERF] step=findAll_ms={}", findMs);
        log.info("[NP_PERF] step=map_ms={}", mapMs);
        log.info("[NP_PERF] rowsReturned={}", content.size());
        log.info("[NP_PERF] idsCount={}", ids.size());
        log.info("[NP_PERF] comprobantesFetched={}", compsFetched);
        log.info("[NP_PERF] total_ms={}", totalMs);
        log.info("[NP_PERF] paged=true page={} size={} total={}",
                effective.getPageNumber(), effective.getPageSize(), page.getTotalElements());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<NotaPedidoListadoResponse> listar(Pageable pageable,
                                                  String texto,
                                                  List<String> estadosRaw,
                                                  Long clienteId,
                                                  Boolean ventaConfirmada,
                                                  LocalDate fechaInicio,
                                                  LocalDate fechaFin) {
        long totalStart = System.nanoTime();
        Pageable effective = pageable == null
                ? PageRequest.of(0, LISTAR_PAGE_DEFAULT_SIZE, Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"))
                : pageable;

        LocalDate inicio = fechaInicio;
        LocalDate fin = fechaFin;
        if (inicio == null && fin == null) {
            LocalDate hoy = LocalDate.now(ZONA_LIMA);
            fin = hoy;
            inicio = hoy.minusDays(30);
        }
        LocalDateTime inicioDt = inicio != null ? inicio.atStartOfDay() : null;
        LocalDateTime finDt = fin != null ? fin.plusDays(1).atStartOfDay().minusNanos(1) : null;

        String textoLike = null;
        Integer correlativoExacto = null;
        String serieFiltro = null;
        if (texto != null) {
            String limpio = texto.trim();
            if (!limpio.isBlank()) {
                Matcher matcher = SERIE_CORRELATIVO_PATTERN.matcher(limpio);
                if (matcher.matches()) {
                    serieFiltro = matcher.group(1).toUpperCase(Locale.ROOT);
                    String correlativoRaw = matcher.group(2);
                    try {
                        correlativoExacto = Integer.valueOf(correlativoRaw);
                    } catch (NumberFormatException ex) {
                        correlativoExacto = -1;
                    }
                } else if (limpio.matches("\\d+")) {
                    try {
                        correlativoExacto = Integer.valueOf(limpio);
                    } catch (NumberFormatException ex) {
                        correlativoExacto = -1;
                    }
                } else {
                    textoLike = normalizarFiltroLike(limpio);
                }
            }
        }
        List<EstadoNotaPedido> estados = parsearEstados(estadosRaw);
        boolean estadoVacio = estados.isEmpty();
        if (estadoVacio) {
            estados = Arrays.asList(EstadoNotaPedido.values());
        }

        long findStart = System.nanoTime();
        Page<NotaPedido> page = notaPedidoRepository.buscarListado(
                textoLike,
                correlativoExacto,
                serieFiltro,
                ventaConfirmada,
                estadoVacio,
                estados,
                clienteId,
                inicioDt,
                finDt,
                effective);
        long findMs = (System.nanoTime() - findStart) / 1_000_000;
        long mapStart = System.nanoTime();
        List<Long> ids = page.getContent().stream().map(NotaPedido::getId).collect(Collectors.toList());
        List<ComprobanteVenta> comps = ids.isEmpty()
                ? Collections.emptyList()
                : comprobanteVentaRepository.findByNotaPedidoIdIn(ids);
        Map<Long, List<ComprobanteVenta>> compsByNota = comps.stream()
                .filter(comp -> comp.getNotaPedido() != null)
                .collect(Collectors.groupingBy(comp -> comp.getNotaPedido().getId()));
        List<NotaPedidoListadoResponse> content = mapearListadoConComprobantes(page.getContent(), compsByNota);
        long mapMs = (System.nanoTime() - mapStart) / 1_000_000;
        long totalMs = (System.nanoTime() - totalStart) / 1_000_000;
        log.info("[NP_PERF] step=findFiltered_ms={}", findMs);
        log.info("[NP_PERF] step=map_ms={}", mapMs);
        log.info("[NP_PERF] rowsReturned={}", content.size());
        log.info("[NP_PERF] total_ms={}", totalMs);
        log.info("[NP_PERF] paged=true page={} size={} total={}",
                effective.getPageNumber(), effective.getPageSize(), page.getTotalElements());
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    private List<NotaPedidoListadoResponse> mapearListadoConComprobantes(List<NotaPedido> notas,
                                                                         Map<Long, List<ComprobanteVenta>> compsByNota) {
        if (notas == null || notas.isEmpty()) {
            return Collections.emptyList();
        }
        List<NotaPedidoListadoResponse> resp = new ArrayList<>(notas.size());
        for (NotaPedido nota : notas) {
            NotaPedidoListadoResponse dto = mapearListadoBase(nota);
            List<ComprobanteVenta> comps = compsByNota.getOrDefault(nota.getId(), Collections.emptyList());
            boolean activo = comps.stream()
                    .anyMatch(comp -> comp.getEstado() == EstadoComprobanteVenta.BORRADOR
                            || comp.getEstado() == EstadoComprobanteVenta.EMITIDA);
            dto.setTieneComprobanteActivo(activo);
            ComprobanteVenta borrador = buscarPorEstadoMayorId(comps, EstadoComprobanteVenta.BORRADOR);
            if (borrador != null) {
                dto.setComprobanteBorradorId(borrador.getId());
            }
            ComprobanteVenta mejor = seleccionarComprobante(comps);
            if (mejor != null) {
                dto.setTieneComprobante(true);
                dto.setComprobanteNumero(mejor.getNumero());
                dto.setComprobanteEstado(mejor.getEstado() != null ? mejor.getEstado().name() : null);
                dto.setComprobanteId(mejor.getId());
            }
            if (dto.getNumero() == null || dto.getNumero().isBlank()) {
                String fallback = buildNumeroComprobante(mejor);
                if (fallback != null && !fallback.isBlank()) {
                    dto.setNumero(fallback);
                }
            }
            resp.add(dto);
        }
        return resp;
    }

    private NotaPedidoListadoResponse mapearListadoBase(NotaPedido nota) {
        NotaPedidoListadoResponse dto = new NotaPedidoListadoResponse();
        dto.setId(nota.getId());
        dto.setNumero(buildNumeroNota(nota));
        log.info("[NP_TIME] dbLocal fechaCreacion={} fechaAprobacion={} zone={}",
                nota.getFechaCreacion(),
                nota.getFechaAprobacion(),
                ZoneId.systemDefault());
        dto.setFechaCreacion(nota.getFechaCreacion());
        dto.setFechaAprobacion(nota.getFechaAprobacion());
        dto.setClienteNombre(nota.getCliente() != null ? buildNombreCliente(nota.getCliente()) : null);
        dto.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        dto.setTotal(nota.getTotal());
        dto.setVentaConfirmada(nota.isVentaConfirmada());
        dto.setFechaVentaConfirmada(nota.getFechaVentaConfirmada());
        dto.setVentaConfirmadaPorNombre(resolveUsuarioNombre(nota.getVentaConfirmadaPor()));
        if (nota.getVendedor() != null) {
            dto.setVendedorNombre(buildNombreCompleto(nota.getVendedor().getApellidoPaterno(),
                    nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres()));
        }
        dto.setCreadoPorNombre(resolveUsuarioNombre(nota.getUsuario()));
        return dto;
    }

    private ComprobanteVenta seleccionarComprobante(List<ComprobanteVenta> comps) {
        if (comps == null || comps.isEmpty()) {
            return null;
        }
        ComprobanteVenta mejor = null;
        for (ComprobanteVenta comp : comps) {
            if (mejor == null) {
                mejor = comp;
                continue;
            }
            int currentPriority = estadoPrioridad(comp.getEstado());
            int bestPriority = estadoPrioridad(mejor.getEstado());
            if (currentPriority > bestPriority) {
                mejor = comp;
                continue;
            }
            if (currentPriority == bestPriority && comp.getId() != null && mejor.getId() != null
                    && comp.getId() > mejor.getId()) {
                mejor = comp;
            }
        }
        return mejor;
    }

    private ComprobanteVenta buscarPorEstadoMayorId(List<ComprobanteVenta> comps, EstadoComprobanteVenta estado) {
        if (comps == null || comps.isEmpty()) {
            return null;
        }
        ComprobanteVenta mejor = null;
        for (ComprobanteVenta comp : comps) {
            if (comp.getEstado() != estado) {
                continue;
            }
            if (mejor == null) {
                mejor = comp;
                continue;
            }
            if (comp.getId() != null && mejor.getId() != null && comp.getId() > mejor.getId()) {
                mejor = comp;
            }
        }
        return mejor;
    }

    private String buildNumeroComprobante(ComprobanteVenta comp) {
        if (comp == null) {
            return null;
        }
        if (comp.getNumero() != null && !comp.getNumero().isBlank()) {
            return comp.getNumero();
        }
        if (comp.getSerie() == null || comp.getCorrelativo() == null) {
            return null;
        }
        return comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
    }

    private int estadoPrioridad(EstadoComprobanteVenta estado) {
        if (estado == EstadoComprobanteVenta.EMITIDA) return 3;
        if (estado == EstadoComprobanteVenta.BORRADOR) return 2;
        if (estado == EstadoComprobanteVenta.ANULADO_POR_BAJA || estado == EstadoComprobanteVenta.ANULADO_POR_NC) return 1;
        return 0;
    }

    private String buildNumeroNota(NotaPedido nota) {
        if (nota == null) return null;
        if (nota.getNumero() != null && !nota.getNumero().isBlank()) {
            return nota.getNumero();
        }
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            return null;
        }
        return nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
    }

    private String buildNombreCliente(Cliente c) {
        String razon = c.getRazonSocial();
        if (razon != null && !razon.isBlank()) return razon;
        StringBuilder sb = new StringBuilder();
        if (c.getNombres() != null) sb.append(c.getNombres()).append(" ");
        if (c.getApellidoPaterno() != null) sb.append(c.getApellidoPaterno()).append(" ");
        if (c.getApellidoMaterno() != null) sb.append(c.getApellidoMaterno());
        return sb.toString().trim();
    }

    private BigDecimal calcularAjuste(NotaPedidoRequest request, BigDecimal totalBruto) {
        if (request.getAjusteTipo() == null || request.getAjusteForma() == null) {
            return BigDecimal.ZERO;
        }
        TipoAjusteNotaPedido tipo;
        FormaAjuste forma;
        try {
            tipo = TipoAjusteNotaPedido.valueOf(request.getAjusteTipo());
            forma = FormaAjuste.valueOf(request.getAjusteForma());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Tipo o forma de ajuste inválido");
        }
        BigDecimal valor = request.getAjusteValor() == null ? BigDecimal.ZERO : request.getAjusteValor();
        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor de ajuste debe ser mayor a cero");
        }
        BigDecimal monto;
        if (forma == FormaAjuste.PORCENTAJE) {
            if (valor.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("El porcentaje de ajuste no puede ser mayor a 100");
            }
            monto = totalBruto.multiply(valor).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        } else {
            monto = valor;
        }
        if (tipo == TipoAjusteNotaPedido.DESCUENTO && monto.compareTo(totalBruto) > 0) {
            throw new IllegalArgumentException("El descuento no puede superar el total bruto");
        }
        // descuento se envía como monto negativo
        return tipo == TipoAjusteNotaPedido.DESCUENTO ? monto.negate().setScale(2, RoundingMode.HALF_UP)
                : monto.setScale(2, RoundingMode.HALF_UP);
    }

    private void asignarAjuste(NotaPedido nota, NotaPedidoRequest request, BigDecimal ajusteMonto) {
        if (request.getAjusteTipo() == null || request.getAjusteForma() == null) {
            nota.setAjusteTipo(null);
            nota.setAjusteForma(null);
            nota.setAjusteValor(null);
            nota.setAjusteMonto(BigDecimal.ZERO);
            return;
        }
        try {
            nota.setAjusteTipo(TipoAjusteNotaPedido.valueOf(request.getAjusteTipo()));
            nota.setAjusteForma(FormaAjuste.valueOf(request.getAjusteForma()));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Tipo o forma de ajuste inválido");
        }
        nota.setAjusteValor(request.getAjusteValor());
        nota.setAjusteMonto(ajusteMonto != null ? ajusteMonto : BigDecimal.ZERO);
    }

    private BigDecimal calcularTotalBrutoNota(NotaPedido nota) {
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            BigDecimal precio = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal totalLinea = precio
                    .multiply(BigDecimal.valueOf(cantidad))
                    .setScale(2, RoundingMode.HALF_UP);
            det.setTotal(totalLinea);
            total = total.add(totalLinea);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularAjusteDesdeNota(NotaPedido nota, BigDecimal totalBruto) {
        if (nota.getAjusteTipo() == null || nota.getAjusteForma() == null || nota.getAjusteValor() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal valor = nota.getAjusteValor();
        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal monto;
        if (nota.getAjusteForma() == FormaAjuste.PORCENTAJE) {
            if (valor.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("El porcentaje de ajuste no puede ser mayor a 100");
            }
            monto = totalBruto.multiply(valor).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        } else {
            monto = valor;
        }
        monto = monto.setScale(2, RoundingMode.HALF_UP);
        if (nota.getAjusteTipo() == TipoAjusteNotaPedido.DESCUENTO) {
            if (monto.compareTo(totalBruto) > 0) {
                throw new IllegalArgumentException("El descuento no puede superar el total bruto");
            }
            return monto.negate();
        }
        return monto;
    }

    private TotalesNota recalcularNotaPedidoConAjuste(NotaPedido nota, List<NotaPedidoDetalle> dets) {
        if (nota == null) {
            return new TotalesNota(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        List<NotaPedidoDetalle> detalles = dets != null ? dets : (nota.getDetalles() != null ? nota.getDetalles() : List.of());
        List<ItemAjusteNotaDetalle> items = new ArrayList<>();
        BigDecimal totalBruto = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : detalles) {
            BigDecimal precio = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal bruto = precio.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
            items.add(new ItemAjusteNotaDetalle(det, bruto));
            totalBruto = totalBruto.add(bruto);
        }
        totalBruto = totalBruto.setScale(2, RoundingMode.HALF_UP);
        BigDecimal ajusteMonto = calcularAjusteDesdeNota(nota, totalBruto);
        BigDecimal totalFinal = totalBruto.add(ajusteMonto).setScale(2, RoundingMode.HALF_UP);
        if (totalFinal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El total final no puede ser negativo");
        }
        BigDecimal ajusteAcumulado = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            ItemAjusteNotaDetalle item = items.get(i);
            BigDecimal ajusteItem = BigDecimal.ZERO;
            if (nota.getAjusteForma() == FormaAjuste.MONTO
                    && totalBruto.signum() != 0
                    && ajusteMonto.signum() != 0) {
                if (i == items.size() - 1) {
                    ajusteItem = ajusteMonto.subtract(ajusteAcumulado);
                } else {
                    ajusteItem = ajusteMonto.multiply(item.bruto)
                            .divide(totalBruto, 6, RoundingMode.HALF_UP)
                            .setScale(2, RoundingMode.HALF_UP);
                    ajusteAcumulado = ajusteAcumulado.add(ajusteItem);
                }
            }
            aplicarAjusteDetalle(item.det, nota, ajusteItem);
            recalcularTotalesDetalleNota(item.det);
        }
        nota.setAjusteMonto(ajusteMonto);
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : detalles) {
            subtotal = subtotal.add(det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO);
            igv = igv.add(det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO);
            total = total.add(det.getTotalItem() != null ? det.getTotalItem() : BigDecimal.ZERO);
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        igv = igv.setScale(2, RoundingMode.HALF_UP);
        total = total.setScale(2, RoundingMode.HALF_UP);
        nota.setSubtotal(subtotal);
        nota.setIgv(igv);
        nota.setTotal(total);
        BigDecimal diffCentavos = totalFinal.subtract(total).setScale(2, RoundingMode.HALF_UP);
        return new TotalesNota(totalBruto, ajusteMonto, subtotal, igv, total, diffCentavos);
    }

    private void aplicarAjusteDetalle(NotaPedidoDetalle det, NotaPedido nota, BigDecimal ajusteItem) {
        if (det == null) {
            return;
        }
        det.setDescuentoTipo(null);
        det.setDescuentoValor(BigDecimal.ZERO);
        det.setIncrementoTipo(null);
        det.setIncrementoValor(BigDecimal.ZERO);
        if (nota == null || nota.getAjusteTipo() == null || nota.getAjusteForma() == null) {
            return;
        }
        BigDecimal valor;
        if (nota.getAjusteForma() == FormaAjuste.PORCENTAJE) {
            valor = nota.getAjusteValor() != null ? nota.getAjusteValor().abs() : BigDecimal.ZERO;
        } else {
            valor = ajusteItem != null ? ajusteItem.abs() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            if (cantidad > 0) {
                valor = valor.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP);
            } else {
                valor = BigDecimal.ZERO;
            }
        }
        valor = valor.setScale(6, RoundingMode.HALF_UP);
        if (nota.getAjusteTipo() == TipoAjusteNotaPedido.DESCUENTO) {
            det.setDescuentoTipo(nota.getAjusteForma());
            det.setDescuentoValor(valor);
        } else if (nota.getAjusteTipo() == TipoAjusteNotaPedido.INCREMENTO) {
            det.setIncrementoTipo(nota.getAjusteForma());
            det.setIncrementoValor(valor);
        }
    }

    private void recalcularTotalesDetalleNota(NotaPedidoDetalle det) {
        if (det == null) {
            return;
        }
        BigDecimal precioFinal = calcularPrecioUnitarioFinal(det);
        det.setPrecioUnitarioFinal(precioFinal);
        int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
        IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioFinal, cantidad, IgvCalculator.DEFAULT_RATE);
        BigDecimal subtotalItem = calc.getBaseLinea();
        BigDecimal igvItem = calc.getIgvLinea();
        BigDecimal totalItem = calc.getTotalLinea();
        if (isPreciof(det.getProducto())) {
            log.debug("[NP_PRECIOF_PRE] prodId={} nombre={} qty={} unitConIgv={} incluyeIgv=true igvPorcentaje={}",
                    det.getProducto() != null ? det.getProducto().getId() : null,
                    det.getProducto() != null ? det.getProducto().getNombre() : null,
                    cantidad,
                    IgvCalculator.toPlain(precioFinal),
                    resolveIgvPorcentaje().toPlainString());
            log.debug("[NP_PRECIOF_POST] prodId={} unitSinIgv={} subtotal={} igv={} total={}",
                    det.getProducto() != null ? det.getProducto().getId() : null,
                    IgvCalculator.toPlain(calc.getUnitSinIgv()),
                    IgvCalculator.toPlain(subtotalItem),
                    IgvCalculator.toPlain(igvItem),
                    IgvCalculator.toPlain(totalItem));
        }
        det.setSubtotalItem(subtotalItem);
        det.setIgvItem(igvItem);
        det.setTotalItem(totalItem);
        det.setTotal(totalItem);
        det.setIgvPorcentaje(resolveIgvPorcentaje());
        det.setPrecioIncluyeIgv(Boolean.TRUE);
        trace100("NP_CALC_DETAIL",
                det.getNotaPedido(),
                null,
                det.getProducto(),
                cantidad,
                precioFinal,
                det.getPrecioUnitarioFinal(),
                subtotalItem,
                igvItem,
                totalItem);
        assertTotals("NP_CALC_DETAIL", det.getProducto(), cantidad, precioFinal, subtotalItem, igvItem, totalItem);
        log.debug("[NP_CALC] prodId={} qty={} unitConIgv={} unitSinIgv={} baseLinea={} igvLinea={} totalLinea={}",
                det.getProducto() != null ? det.getProducto().getId() : null,
                cantidad,
                IgvCalculator.toPlain(precioFinal),
                IgvCalculator.toPlain(calc.getUnitSinIgv()),
                IgvCalculator.toPlain(subtotalItem),
                IgvCalculator.toPlain(igvItem),
                IgvCalculator.toPlain(totalItem));
        BigDecimal diff = subtotalItem.add(igvItem).subtract(totalItem).abs();
        if (diff.compareTo(new BigDecimal("0.01")) > 0) {
            log.warn("[NP_CALC_DIFF] prodId={} diff={} subtotal={} igv={} total={}",
                    det.getProducto() != null ? det.getProducto().getId() : null,
                    IgvCalculator.toPlain(diff),
                    IgvCalculator.toPlain(subtotalItem),
                    IgvCalculator.toPlain(igvItem),
                    IgvCalculator.toPlain(totalItem));
        }
    }

    private BigDecimal calcularPrecioUnitarioFinal(NotaPedidoDetalle det) {
        BigDecimal base = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
        BigDecimal descuento = calcularAjusteUnitario(det.getDescuentoTipo(), det.getDescuentoValor(), base);
        BigDecimal incremento = calcularAjusteUnitario(det.getIncrementoTipo(), det.getIncrementoValor(), base);
        BigDecimal finalUnit = base.subtract(descuento).add(incremento).setScale(2, RoundingMode.HALF_UP);
        trace100("NP_UNIT_FINAL",
                det.getNotaPedido(),
                null,
                det.getProducto(),
                det.getCantidad(),
                det.getPrecioUnitario(),
                finalUnit,
                null,
                null,
                null);
        if (finalUnit.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return finalUnit;
    }

    private BigDecimal calcularAjusteUnitario(FormaAjuste tipo, BigDecimal valor, BigDecimal base) {
        if (tipo == null || valor == null) {
            return BigDecimal.ZERO.setScale(6, RoundingMode.HALF_UP);
        }
        if (tipo == FormaAjuste.PORCENTAJE) {
            return base.multiply(valor).divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP)
                    .setScale(6, RoundingMode.HALF_UP);
        }
        return valor.setScale(6, RoundingMode.HALF_UP);
    }

    private void recalcularTotalesDetalleComprobante(ComprobanteVentaDetalle detalle, NotaPedidoDetalle notaDetalle) {
        if (detalle == null || notaDetalle == null) {
            return;
        }
        BigDecimal precioFinal = detalle.getPrecioUnitario() != null
                ? detalle.getPrecioUnitario()
                : (notaDetalle.getPrecioUnitarioFinal() != null
                        ? notaDetalle.getPrecioUnitarioFinal()
                        : calcularPrecioUnitarioFinal(notaDetalle));
        detalle.setPrecioUnitario(precioFinal);
        int cantidad = detalle.getCantidad() != null
                ? detalle.getCantidad()
                : (notaDetalle.getCantidad() != null ? notaDetalle.getCantidad() : 0);
        IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioFinal, cantidad, IgvCalculator.DEFAULT_RATE);
        BigDecimal subtotalItem = calc.getBaseLinea();
        BigDecimal igvItem = calc.getIgvLinea();
        BigDecimal totalItem = calc.getTotalLinea();
        if (isPreciof(notaDetalle.getProducto())) {
            log.debug("[CV_FROM_NP_PRECIOF] prodId={} nombre={} qty={} unitConIgv={} unitSinIgv={} subtotal={} igv={} total={}",
                    notaDetalle.getProducto() != null ? notaDetalle.getProducto().getId() : null,
                    notaDetalle.getProducto() != null ? notaDetalle.getProducto().getNombre() : null,
                    cantidad,
                    IgvCalculator.toPlain(precioFinal),
                    IgvCalculator.toPlain(calc.getUnitSinIgv()),
                    IgvCalculator.toPlain(subtotalItem),
                    IgvCalculator.toPlain(igvItem),
                    IgvCalculator.toPlain(totalItem));
        }
        detalle.setSubtotalItem(subtotalItem);
        detalle.setIgvItem(igvItem);
        detalle.setTotalItem(totalItem);
        detalle.setIgvPorcentaje(resolveIgvPorcentaje());
        detalle.setPrecioIncluyeIgv(Boolean.TRUE);
        detalle.setTotal(totalItem);
        trace100("CV_CALC_DETAIL",
                notaDetalle.getNotaPedido(),
                detalle.getComprobanteVenta(),
                notaDetalle.getProducto(),
                cantidad,
                detalle.getPrecioUnitario(),
                null,
                subtotalItem,
                igvItem,
                totalItem);
        assertTotals("CV_CALC_DETAIL", notaDetalle.getProducto(), cantidad, detalle.getPrecioUnitario(), subtotalItem, igvItem, totalItem);
        log.debug("[CV_CALC] prodId={} qty={} unitConIgv={} unitSinIgv={} baseLinea={} igvLinea={} totalLinea={}",
                notaDetalle.getProducto() != null ? notaDetalle.getProducto().getId() : null,
                cantidad,
                IgvCalculator.toPlain(precioFinal),
                IgvCalculator.toPlain(calc.getUnitSinIgv()),
                IgvCalculator.toPlain(subtotalItem),
                IgvCalculator.toPlain(igvItem),
                IgvCalculator.toPlain(totalItem));
        BigDecimal diff = subtotalItem.add(igvItem).subtract(totalItem).abs();
        if (diff.compareTo(new BigDecimal("0.01")) > 0) {
            log.warn("[CV_CALC_DIFF] prodId={} diff={} subtotal={} igv={} total={}",
                    notaDetalle.getProducto() != null ? notaDetalle.getProducto().getId() : null,
                    IgvCalculator.toPlain(diff),
                    IgvCalculator.toPlain(subtotalItem),
                    IgvCalculator.toPlain(igvItem),
                    IgvCalculator.toPlain(totalItem));
        }
    }

    private void logDetallesNotaPedido(NotaPedido nota) {
        if (nota == null || nota.getDetalles() == null) {
            return;
        }
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            log.debug("[NP_DET] producto_id={} cantidad={} precio_unitario={} descuento_tipo={} descuento_valor={} incremento_tipo={} incremento_valor={} precio_unitario_final={} subtotal_item={} igv_item={} total_item={}",
                    det.getProducto() != null ? det.getProducto().getId() : null,
                    det.getCantidad(),
                    det.getPrecioUnitario(),
                    det.getDescuentoTipo() != null ? det.getDescuentoTipo().name() : null,
                    det.getDescuentoValor(),
                    det.getIncrementoTipo() != null ? det.getIncrementoTipo().name() : null,
                    det.getIncrementoValor(),
                    det.getPrecioUnitarioFinal(),
                    det.getSubtotalItem(),
                    det.getIgvItem(),
                    det.getTotalItem());
        }
    }

    private void logTotalesNotaPedido(NotaPedido nota, String etapa) {
        if (nota == null) {
            return;
        }
        log.debug("[NP_TOT] notaId={} etapa={} subtotal={} igv={} total={} ajuste_tipo={} ajuste_forma={} ajuste_valor={} ajuste_monto={}",
                nota.getId(),
                etapa,
                nota.getSubtotal(),
                nota.getIgv(),
                nota.getTotal(),
                nota.getAjusteTipo() != null ? nota.getAjusteTipo().name() : null,
                nota.getAjusteForma() != null ? nota.getAjusteForma().name() : null,
                nota.getAjusteValor(),
                nota.getAjusteMonto());
    }

    private void logComprobanteMap(ComprobanteVenta comprobante, NotaPedido nota, String etapa) {
        if (comprobante == null) {
            return;
        }
        int items = comprobante.getDetalles() != null ? comprobante.getDetalles().size() : 0;
        log.debug("[CV_MAP] etapa={} npId={} cvId={} cvSerie={} subtotal={} igv={} total={} ajuste={} items={}",
                etapa,
                nota != null ? nota.getId() : null,
                comprobante.getId(),
                comprobante.getSerie(),
                comprobante.getSubtotal(),
                comprobante.getIgv(),
                comprobante.getTotal(),
                comprobante.getAjusteMonto(),
                items);
        if (comprobante.getDetalles() == null) {
            return;
        }
        for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
            log.debug("[CV_ITEM] etapa={} prodId={} cantidad={} precio_unitario={} subtotal_item={} igv_item={} total_item={} precio_incluye_igv={} igv_porcentaje={}",
                    etapa,
                    det.getProducto() != null ? det.getProducto().getId() : null,
                    det.getCantidad(),
                    det.getPrecioUnitario(),
                    det.getSubtotalItem(),
                    det.getIgvItem(),
                    det.getTotalItem(),
                    det.getPrecioIncluyeIgv(),
                    det.getIgvPorcentaje());
        }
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
            NotaPedido nota,
            ComprobanteVenta comprobante,
            Producto producto,
            Integer qty,
            BigDecimal unit,
            BigDecimal unitFinal,
            BigDecimal subtotalItem,
            BigDecimal igvItem,
            BigDecimal totalItem) {
        BigDecimal unitRef = unit != null ? unit : unitFinal;
        if (!isTrace100(unitRef, qty)) {
            return;
        }
        BigDecimal subtotal = subtotalItem != null ? subtotalItem : BigDecimal.ZERO;
        BigDecimal igv = igvItem != null ? igvItem : BigDecimal.ZERO;
        BigDecimal sum = subtotal.add(igv).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = totalItem != null ? totalItem.setScale(2, RoundingMode.HALF_UP) : null;
        BigDecimal diff = total != null ? sum.subtract(total).setScale(2, RoundingMode.HALF_UP) : null;
        log.info("[TRACE_100] stage={} npId={} cvId={} prodId={} qty={} unit={} unitFinal={} subtotalItem={} igvItem={} totalItem={} sum={} diff={}",
                stage,
                nota != null ? nota.getId() : null,
                comprobante != null ? comprobante.getId() : null,
                producto != null ? producto.getId() : null,
                qty,
                fmt(unit),
                fmt(unitFinal),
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

    private void trace100NotaDetalles(String stage, NotaPedido nota) {
        if (nota == null || nota.getDetalles() == null) {
            return;
        }
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            trace100(stage,
                    nota,
                    null,
                    det.getProducto(),
                    det.getCantidad(),
                    det.getPrecioUnitario(),
                    det.getPrecioUnitarioFinal(),
                    det.getSubtotalItem(),
                    det.getIgvItem(),
                    det.getTotalItem());
        }
    }

    private void trace100ComprobanteDetalles(String stage, ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getDetalles() == null) {
            return;
        }
        for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
            trace100(stage,
                    comprobante.getNotaPedido(),
                    comprobante,
                    det.getProducto(),
                    det.getCantidad(),
                    det.getPrecioUnitario(),
                    null,
                    det.getSubtotalItem(),
                    det.getIgvItem(),
                    det.getTotalItem());
        }
    }

    private boolean isPreciof(Producto producto) {
        if (producto == null || producto.getNombre() == null) {
            return false;
        }
        return "PRECIOF".equalsIgnoreCase(producto.getNombre().trim());
    }

    private void logComprobanteSaved(ComprobanteVenta comprobante, String etapa) {
        if (comprobante == null) {
            return;
        }
        int items = comprobante.getDetalles() != null ? comprobante.getDetalles().size() : 0;
        log.debug("[CV_SAVED] etapa={} cvId={} subtotal={} igv={} total={} items={}",
                etapa,
                comprobante.getId(),
                comprobante.getSubtotal(),
                comprobante.getIgv(),
                comprobante.getTotal(),
                items);
    }

    private TotalesDetalle aplicarTotalesComprobanteDesdeNota(ComprobanteVenta comprobante,
            List<ComprobanteVentaDetalle> detalles,
            NotaPedido nota) {
        if (detalles == null || detalles.isEmpty()) {
            return new TotalesDetalle(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal subtotalItem = det.getSubtotalItem();
            BigDecimal igvItem = det.getIgvItem();
            BigDecimal totalItem = det.getTotalItem();
            if (subtotalItem == null || igvItem == null || totalItem == null) {
                int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
                BigDecimal precioUnitario = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioUnitario, cantidad, IgvCalculator.DEFAULT_RATE);
                subtotalItem = calc.getBaseLinea();
                igvItem = calc.getIgvLinea();
                totalItem = calc.getTotalLinea();
                det.setSubtotalItem(subtotalItem);
                det.setIgvItem(igvItem);
                det.setTotalItem(totalItem);
                det.setIgvPorcentaje(resolveIgvPorcentaje());
                det.setPrecioIncluyeIgv(Boolean.TRUE);
                det.setTotal(totalItem);
            } else {
                totalItem = subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
                det.setTotalItem(totalItem);
                det.setTotal(totalItem);
            }

            subtotal = subtotal.add(subtotalItem);
            igv = igv.add(igvItem);
            total = total.add(totalItem);
        }

        return new TotalesDetalle(
                subtotal.setScale(2, RoundingMode.HALF_UP),
                igv.setScale(2, RoundingMode.HALF_UP),
                total.setScale(2, RoundingMode.HALF_UP)
        );
    }

    private void validarTotalesNotaDetalle(NotaPedido nota) {
        if (nota == null || nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return;
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            if (det.getTotalItem() == null) {
                throw new ConflictException("Detalle sin total_item en Nota Pedido " + nota.getId());
            }
            if (det.getSubtotalItem() == null || det.getIgvItem() == null) {
                throw new ConflictException("Detalle sin subtotal_item/igv_item en Nota Pedido " + nota.getId());
            }
            subtotal = subtotal.add(det.getSubtotalItem());
            igv = igv.add(det.getIgvItem());
            total = total.add(det.getTotalItem());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        igv = igv.setScale(2, RoundingMode.HALF_UP);
        total = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCabecera = nota.getTotal() != null ? nota.getTotal() : BigDecimal.ZERO;
        BigDecimal diffTotal = totalCabecera.subtract(total).setScale(2, RoundingMode.HALF_UP);
        if (diffTotal.abs().compareTo(new BigDecimal("0.01")) > 0) {
            throw new ConflictException("Totales inconsistentes entre cabecera y detalle (NotaPedido)");
        }
        if (nota.getSubtotal() != null) {
            BigDecimal diffSub = nota.getSubtotal().subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
            if (diffSub.abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new ConflictException("Subtotal inconsistente en NotaPedido");
            }
        }
        if (nota.getIgv() != null) {
            BigDecimal diffIgv = nota.getIgv().subtract(igv).setScale(2, RoundingMode.HALF_UP);
            if (diffIgv.abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new ConflictException("IGV inconsistente en NotaPedido");
            }
        }
        BigDecimal diffSubtotal = nota.getSubtotal() != null
                ? nota.getSubtotal().subtract(subtotal).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal diffIgv = nota.getIgv() != null
                ? nota.getIgv().subtract(igv).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (diffSubtotal.abs().compareTo(new BigDecimal("0.01")) > 0
                || diffIgv.abs().compareTo(new BigDecimal("0.01")) > 0) {
            log.warn("[DEV][NotaPedido] id={} subtotal_sum={} igv_sum={} subtotal_hdr={} igv_hdr={} diff_sub={} diff_igv={}",
                    nota.getId(),
                    subtotal,
                    igv,
                    nota.getSubtotal(),
                    nota.getIgv(),
                    diffSubtotal,
                    diffIgv);
        }
    }

    private void validarDiferenciasTotales(String origen,
            Long id,
            BigDecimal subtotal,
            BigDecimal igv,
            BigDecimal total,
            BigDecimal targetSubtotal,
            BigDecimal targetIgv,
            BigDecimal targetTotal) {
        BigDecimal diffSubtotal = targetSubtotal != null
                ? targetSubtotal.subtract(subtotal).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal diffIgv = targetIgv != null
                ? targetIgv.subtract(igv).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal diffTotal = targetTotal != null
                ? targetTotal.subtract(total).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (targetSubtotal != null && targetIgv != null && targetTotal != null) {
            BigDecimal sumHeader = targetSubtotal.add(targetIgv).setScale(2, RoundingMode.HALF_UP);
            BigDecimal diffHeader = targetTotal.subtract(sumHeader).setScale(2, RoundingMode.HALF_UP);
            if (diffHeader.abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new ConflictException("Totales inconsistentes en cabecera (" + origen + ")");
            }
        }
        if (diffTotal.abs().compareTo(new BigDecimal("0.01")) > 0) {
            log.warn("[DEV][{}] id={} total_sum={} total_hdr={} diff_total={}",
                    origen,
                    id,
                    total,
                    targetTotal,
                    diffTotal);
            throw new ConflictException("Totales inconsistentes entre cabecera y detalle (" + origen + ")");
        }
        if (diffSubtotal.abs().compareTo(new BigDecimal("0.01")) > 0
                || diffIgv.abs().compareTo(new BigDecimal("0.01")) > 0) {
            log.warn("[DEV][{}] id={} subtotal_sum={} igv_sum={} subtotal_hdr={} igv_hdr={} diff_sub={} diff_igv={}",
                    origen,
                    id,
                    subtotal,
                    igv,
                    targetSubtotal,
                    targetIgv,
                    diffSubtotal,
                    diffIgv);
        }
    }

    private static final class ItemAjusteNotaDetalle {
        private final NotaPedidoDetalle det;
        private final BigDecimal bruto;

        private ItemAjusteNotaDetalle(NotaPedidoDetalle det, BigDecimal bruto) {
            this.det = det;
            this.bruto = bruto;
        }
    }

    private void logTotalesComprobante(ComprobanteVenta comprobante, String etapa) {
        if (comprobante == null) {
            return;
        }
        BigDecimal sumaDetalles = BigDecimal.ZERO;
        if (comprobante.getDetalles() != null) {
            for (ComprobanteVentaDetalle det : comprobante.getDetalles()) {
                BigDecimal totalItem = det.getTotalItem();
                if (totalItem == null) {
                    totalItem = det.getTotal();
                }
                if (totalItem != null) {
                    sumaDetalles = sumaDetalles.add(totalItem);
                }
            }
        }
        log.debug("[DEV][ComprobanteVenta] comprobanteId={} etapa={} total_cabecera={} total_detalle_sum={}",
                comprobante.getId(),
                etapa,
                comprobante.getTotal(),
                sumaDetalles.setScale(2, RoundingMode.HALF_UP));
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

                trace100("CV_CALC_LIST",
                        det.getComprobanteVenta() != null ? det.getComprobanteVenta().getNotaPedido() : null,
                        det.getComprobanteVenta(),
                        det.getProducto(),
                        cantidad,
                        precioUnitario,
                        null,
                        subtotalItem,
                        igvItem,
                        totalItem);
                assertTotals("CV_CALC_LIST", det.getProducto(), cantidad, precioUnitario, subtotalItem, igvItem, totalItem);

                subtotal = subtotal.add(subtotalItem);
                igv = igv.add(igvItem);
                total = total.add(totalItem);
                totalBruto = totalBruto.add(totalItem);
                ultimo = det;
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

                trace100("CV_CALC_LIST",
                        det.getComprobanteVenta() != null ? det.getComprobanteVenta().getNotaPedido() : null,
                        det.getComprobanteVenta(),
                        det.getProducto(),
                        cantidad,
                        precioUnitario,
                        null,
                        subtotalItem,
                        igvItem,
                        totalItem);
                assertTotals("CV_CALC_LIST", det.getProducto(), cantidad, precioUnitario, subtotalItem, igvItem, totalItem);

                subtotal = subtotal.add(subtotalItem);
                igv = igv.add(igvItem);
                total = total.add(totalItem);
                totalBruto = totalBruto.add(totalItem);
                ultimo = det;
            }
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
        BigDecimal ajusteSubtotal = nota != null && nota.getAjusteMonto() != null ? nota.getAjusteMonto() : BigDecimal.ZERO;
        if (ajusteSubtotal.signum() == 0) {
            return calcularTotalesDetalle(detalles);
        }
        List<ItemAjuste> items = new ArrayList<>();
        BigDecimal totalBruto = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            IgvInfo igvInfo = resolveIgvInfo(det);
            BigDecimal precioUnitario = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal totalItem;
            if (igvInfo.gravado) {
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(precioUnitario, cantidad, IgvCalculator.DEFAULT_RATE);
                totalItem = calc.getTotalLinea();
            } else {
                totalItem = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
            }
            items.add(new ItemAjuste(det, igvInfo, totalItem));
            totalBruto = totalBruto.add(totalItem);
        }
        if (totalBruto.signum() == 0) {
            return calcularTotalesDetalle(detalles);
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal ajusteAcumulado = BigDecimal.ZERO;
        ItemAjuste ultimo = null;
        ItemAjuste ultimoGravado = null;

        for (int i = 0; i < items.size(); i++) {
            ItemAjuste item = items.get(i);
            BigDecimal ajusteItem;
            if (i == items.size() - 1) {
                ajusteItem = ajusteSubtotal.subtract(ajusteAcumulado);
            } else {
                ajusteItem = ajusteSubtotal.multiply(item.totalBase)
                        .divide(totalBruto, 6, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP);
                ajusteAcumulado = ajusteAcumulado.add(ajusteItem);
            }
            BigDecimal totalItem = item.totalBase.add(ajusteItem).setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotalItem;
            BigDecimal igvItem;
            if (item.igvInfo.gravado) {
                int cantidad = item.det.getCantidad() != null ? item.det.getCantidad() : 0;
                BigDecimal unitConIgv = cantidad > 0
                        ? totalItem.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(unitConIgv, cantidad, IgvCalculator.DEFAULT_RATE);
                subtotalItem = calc.getBaseLinea();
                igvItem = calc.getIgvLinea();
                totalItem = calc.getTotalLinea();
            } else {
                subtotalItem = totalItem;
                igvItem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }

            item.det.setSubtotalItem(subtotalItem);
            item.det.setIgvItem(igvItem);
            item.det.setTotalItem(totalItem);
            item.det.setIgvPorcentaje(item.igvInfo.porcentaje);
            item.det.setPrecioIncluyeIgv(Boolean.TRUE);
            item.det.setTotal(totalItem);

            subtotal = subtotal.add(subtotalItem);
            igv = igv.add(igvItem);
            total = total.add(totalItem);
            ultimo = item;
            if (item.igvInfo.gravado) {
                ultimoGravado = item;
            }
        }

        BigDecimal targetTotal = nota != null && nota.getTotal() != null ? nota.getTotal() : total;
        BigDecimal diffTotal = targetTotal.subtract(total).setScale(2, RoundingMode.HALF_UP);
        if (ultimo != null && diffTotal.abs().compareTo(new BigDecimal("0.02")) <= 0 && diffTotal.signum() != 0) {
            BigDecimal baseTotal = ultimo.det.getTotalItem() != null ? ultimo.det.getTotalItem() : BigDecimal.ZERO;
            BigDecimal totalAjustado = baseTotal.add(diffTotal).setScale(2, RoundingMode.HALF_UP);
            ultimo.det.setTotalItem(totalAjustado);
            ultimo.det.setTotal(totalAjustado);
            if (ultimo.igvInfo.gravado) {
                int cantidad = ultimo.det.getCantidad() != null ? ultimo.det.getCantidad() : 0;
                BigDecimal unitConIgv = cantidad > 0
                        ? totalAjustado.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                IgvCalculator.Result calc = IgvCalculator.calcIncluyeIgv(unitConIgv, cantidad, IgvCalculator.DEFAULT_RATE);
                ultimo.det.setSubtotalItem(calc.getBaseLinea());
                ultimo.det.setIgvItem(calc.getIgvLinea());
                ultimo.det.setTotalItem(calc.getTotalLinea());
                ultimo.det.setTotal(calc.getTotalLinea());
            } else {
                ultimo.det.setSubtotalItem(totalAjustado);
                ultimo.det.setIgvItem(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }

        subtotal = BigDecimal.ZERO;
        igv = BigDecimal.ZERO;
        total = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal subtotalItem = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal igvItem = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
            BigDecimal totalItem = det.getTotalItem() != null
                    ? det.getTotalItem()
                    : subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
            det.setTotalItem(totalItem);
            det.setTotal(totalItem);
            assertTotals("CV_CALC_AJUSTE", det.getProducto(), det.getCantidad(), det.getPrecioUnitario(), subtotalItem, igvItem, totalItem);
            subtotal = subtotal.add(subtotalItem);
            igv = igv.add(igvItem);
            total = total.add(totalItem);
        }

        BigDecimal targetSubtotal = nota != null && nota.getSubtotal() != null ? nota.getSubtotal() : subtotal;
        BigDecimal diffSub = targetSubtotal.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        if (ultimoGravado != null && diffSub.abs().compareTo(new BigDecimal("0.02")) <= 0 && diffSub.signum() != 0) {
            BigDecimal baseSubtotal = ultimoGravado.det.getSubtotalItem() != null ? ultimoGravado.det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal subtotalAjustado = baseSubtotal.add(diffSub).setScale(2, RoundingMode.HALF_UP);
            if (subtotalAjustado.compareTo(BigDecimal.ZERO) < 0) {
                subtotalAjustado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            BigDecimal totalItem = ultimoGravado.det.getTotalItem() != null ? ultimoGravado.det.getTotalItem() : BigDecimal.ZERO;
            BigDecimal igvItem = totalItem.subtract(subtotalAjustado).setScale(2, RoundingMode.HALF_UP);
            if (igvItem.compareTo(BigDecimal.ZERO) < 0) {
                igvItem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                subtotalAjustado = totalItem;
            }
            ultimoGravado.det.setSubtotalItem(subtotalAjustado);
            ultimoGravado.det.setIgvItem(igvItem);
        }

        subtotal = BigDecimal.ZERO;
        igv = BigDecimal.ZERO;
        total = BigDecimal.ZERO;
        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal subtotalItem = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal igvItem = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
            BigDecimal totalItem = det.getTotalItem() != null
                    ? det.getTotalItem()
                    : subtotalItem.add(igvItem).setScale(2, RoundingMode.HALF_UP);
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
        private final BigDecimal totalBase;

        private ItemAjuste(ComprobanteVentaDetalle det, IgvInfo igvInfo, BigDecimal totalBase) {
            this.det = det;
            this.igvInfo = igvInfo;
            this.totalBase = totalBase;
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
        log.warn("[TRACE_RESIDUAL] stage=NP_CV_APLICAR_RESIDUAL prodId={} diff={} igv_before={} igv_after={} total_before={} total_after={}",
                ultimo.getProducto() != null ? ultimo.getProducto().getId() : null,
                fmt(diff),
                fmt(igvBase),
                fmt(igvAjustado),
                fmt(totalBase),
                fmt(totalItemAjustado));
        return diff;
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

    private static final class TotalesNota {
        private final BigDecimal totalBruto;
        private final BigDecimal ajusteMonto;
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;
        private final BigDecimal diffCentavos;

        private TotalesNota(BigDecimal totalBruto,
                BigDecimal ajusteMonto,
                BigDecimal subtotal,
                BigDecimal igv,
                BigDecimal total,
                BigDecimal diffCentavos) {
            this.totalBruto = totalBruto;
            this.ajusteMonto = ajusteMonto;
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
            this.diffCentavos = diffCentavos;
        }
    }

    private Almacen obtenerPrimerAlmacen(NotaPedido nota) {
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            if (det.getRetirosPorAlmacen() != null) {
                for (NotaPedidoDetalleAlmacen ret : det.getRetirosPorAlmacen()) {
                    if (ret.getAlmacen() != null) {
                        return ret.getAlmacen();
                    }
                }
            }
        }
        return null;
    }

    private void validarRetirosDetalleEntidad(NotaPedidoDetalle det) {
        if (det.getRetirosPorAlmacen() == null || det.getRetirosPorAlmacen().isEmpty()) {
            throw new IllegalArgumentException("Faltan retiros por almacén para descontar stock en el producto " + det.getProducto().getId());
        }
        int suma = 0;
        for (NotaPedidoDetalleAlmacen ret : det.getRetirosPorAlmacen()) {
            if (ret.getCantidad() == null || ret.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cantidad de retiro inválida para el producto " + det.getProducto().getId());
            }
            Almacen alm = ret.getAlmacen();
            if (alm == null || !alm.isActivo()) {
                throw new IllegalArgumentException("Almacén inválido/inactivo en retiro para el producto " + det.getProducto().getId());
            }
            suma += ret.getCantidad();
        }
        if (suma != det.getCantidad()) {
            throw new IllegalArgumentException("La suma de retiros debe coincidir con la cantidad del detalle para el producto " + det.getProducto().getId());
        }
    }

    private List<Long> registrarMovimientosVenta(ComprobanteVenta comp, NotaPedido nota) {
        List<Long> movimientoIds = new java.util.ArrayList<>();
        String motivo = "Venta " + comp.getNumero();
        String detalleMov = "Nota Pedido " + nota.getNumero();
        String persona = null;
        Usuario usuarioActual = obtenerUsuarioActual();
        if (usuarioActual != null && usuarioActual.getPersona() != null) {
            persona = usuarioActual.getPersona();
        }
        final String autor = persona != null ? persona : "usuario";
        final String compLabel = (comp.getTipo() != null ? comp.getTipo().name() : "COMPROBANTE") + " " + comp.getNumero();
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            validarRetirosDetalleEntidad(det);
            for (NotaPedidoDetalleAlmacen ret : det.getRetirosPorAlmacen()) {
                MovimientoRequest movReq = new MovimientoRequest();
                movReq.setProductoId(det.getProducto().getId());
                movReq.setAlmacenId(ret.getAlmacen().getId());
                movReq.setTipoMovimientoId(5L);
                movReq.setCantidad(ret.getCantidad());
                movReq.setMotivo("VENTA - " + compLabel);
                movReq.setDetalle(compLabel + " creada por " + autor + ". Origen Nota Pedido " + nota.getNumero()
                        + ". Retiro de almacén " + ret.getAlmacen().getId()
                        + ", producto " + det.getProducto().getId()
                        + ", cantidad " + ret.getCantidad() + ".");
                movReq.setSalida(true);
                KardexMovimientoResponse kardex = movimientoStockService.registrarMovimiento(movReq);
                movimientoStockService.aprobarMovimiento(kardex.getId(), movReq.getMotivo());
                movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                    ms.setComprobanteVenta(comp);
                    movimientoStockRepository.save(ms);
                });
                movimientoIds.add(kardex.getId());
            }
        }
        return movimientoIds;
    }

    private MovimientoResumen registrarMovimientosVentaNota(NotaPedido nota, String notaLabel, String motivoExtra, Usuario usuario) {
        MovimientoResumen resumen = new MovimientoResumen();
        String motivoMovimiento = buildMotivoMovimiento("VENTA", notaLabel, motivoExtra);
        String autor = resolveUsuarioNombre(usuario);
        if (autor == null || autor.isBlank()) {
            autor = "usuario";
        }
        Almacen almacenFallback = null;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            if (det.getProducto() == null || det.getProducto().getId() == null) {
                throw new IllegalArgumentException("Detalle sin producto para venta");
            }
            if (det.getCantidad() == null || det.getCantidad() < 1) {
                throw new IllegalArgumentException("Cantidad inválida para producto " + det.getProducto().getId());
            }
            if (det.getRetirosPorAlmacen() != null && !det.getRetirosPorAlmacen().isEmpty()) {
                validarRetirosDetalleEntidad(det);
                for (NotaPedidoDetalleAlmacen ret : det.getRetirosPorAlmacen()) {
                    Almacen almacen = ret.getAlmacen();
                    if (almacen == null || almacen.getId() == null) {
                        throw new IllegalArgumentException("Almacén inválido para producto " + det.getProducto().getId());
                    }
                    int cantidad = ret.getCantidad() == null ? 0 : ret.getCantidad();
                    if (cantidad < 1) {
                        throw new IllegalArgumentException("Cantidad de retiro inválida para producto " + det.getProducto().getId());
                    }
                    String detalle = "Nota Pedido " + notaLabel + " marcada como venta por " + autor
                            + ". Retiro almacén " + almacen.getId()
                            + ", producto " + det.getProducto().getId()
                            + ", cantidad " + cantidad + ".";
                    Long movId = registrarMovimientoNotaPedido(nota, det.getProducto().getId(), almacen.getId(),
                            TIPO_MOVIMIENTO_VENTA_ID, cantidad, true, motivoMovimiento, detalle);
                    resumen.agregar(movId, cantidad);
                }
            } else {
                if (almacenFallback == null) {
                    almacenFallback = resolverAlmacenFallback(nota);
                }
                if (almacenFallback == null || almacenFallback.getId() == null) {
                    throw new IllegalArgumentException("No se pudo determinar almacén para venta");
                }
                int cantidad = det.getCantidad();
                String detalle = "Nota Pedido " + notaLabel + " marcada como venta por " + autor
                        + ". Retiro almacén " + almacenFallback.getId()
                        + ", producto " + det.getProducto().getId()
                        + ", cantidad " + cantidad + ".";
                Long movId = registrarMovimientoNotaPedido(nota, det.getProducto().getId(), almacenFallback.getId(),
                        TIPO_MOVIMIENTO_VENTA_ID, cantidad, true, motivoMovimiento, detalle);
                resumen.agregar(movId, cantidad);
            }
        }
        return resumen;
    }

    private MovimientoResumen registrarMovimientosCancelacionVenta(NotaPedido nota, String motivoCancelacion, Usuario usuario) {
        MovimientoResumen resumen = new MovimientoResumen();
        if (movimientoStockRepository.existsByDocumentoTipoAndDocumentoIdAndTipoMovimientoId(
                DOCUMENTO_TIPO_NOTA_PEDIDO,
                nota.getId(),
                TIPO_MOVIMIENTO_CANCELACION_VENTA_ID)) {
            return resumen;
        }
        String notaLabel = buildLabelNotaPedido(nota);
        String motivoMovimiento = buildMotivoMovimiento("CANCELACIÓN VENTA", notaLabel, motivoCancelacion);
        String autor = resolveUsuarioNombre(usuario);
        if (autor == null || autor.isBlank()) {
            autor = "usuario";
        }
        List<MovimientoStock> salidas = movimientoStockRepository
                .findByDocumentoTipoAndDocumentoIdAndTipoMovimientoIdAndEstado(
                        DOCUMENTO_TIPO_NOTA_PEDIDO,
                        nota.getId(),
                        TIPO_MOVIMIENTO_VENTA_ID,
                        EstadoMovimiento.APROBADO);
        if (salidas.isEmpty()) {
            if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
                throw new IllegalArgumentException("No se encontraron detalles para revertir stock");
            }
            Almacen almacenFallback = null;
            for (NotaPedidoDetalle det : nota.getDetalles()) {
                if (det.getProducto() == null || det.getProducto().getId() == null) {
                    throw new IllegalArgumentException("Detalle sin producto para cancelación");
                }
                if (det.getCantidad() == null || det.getCantidad() < 1) {
                    throw new IllegalArgumentException("Cantidad inválida para producto " + det.getProducto().getId());
                }
                if (det.getRetirosPorAlmacen() != null && !det.getRetirosPorAlmacen().isEmpty()) {
                    validarRetirosDetalleEntidad(det);
                    for (NotaPedidoDetalleAlmacen ret : det.getRetirosPorAlmacen()) {
                        Almacen almacen = ret.getAlmacen();
                        if (almacen == null || almacen.getId() == null) {
                            throw new IllegalArgumentException("Almacén inválido para producto " + det.getProducto().getId());
                        }
                        int cantidad = ret.getCantidad() == null ? 0 : ret.getCantidad();
                        if (cantidad < 1) {
                            throw new IllegalArgumentException("Cantidad de retiro inválida para producto " + det.getProducto().getId());
                        }
                        String detalle = "Cancelación venta Nota Pedido " + notaLabel + " por " + autor
                                + ". Retorno almacén " + almacen.getId()
                                + ", producto " + det.getProducto().getId()
                                + ", cantidad " + cantidad + ".";
                        Long movId = registrarMovimientoNotaPedido(nota, det.getProducto().getId(), almacen.getId(),
                                TIPO_MOVIMIENTO_CANCELACION_VENTA_ID, cantidad, false, motivoMovimiento, detalle);
                        resumen.agregar(movId, cantidad);
                    }
                } else {
                    if (almacenFallback == null) {
                        almacenFallback = resolverAlmacenFallback(nota);
                    }
                    if (almacenFallback == null || almacenFallback.getId() == null) {
                        throw new IllegalArgumentException("No se pudo determinar almacén para cancelación");
                    }
                    int cantidad = det.getCantidad();
                    String detalle = "Cancelación venta Nota Pedido " + notaLabel + " por " + autor
                            + ". Retorno almacén " + almacenFallback.getId()
                            + ", producto " + det.getProducto().getId()
                            + ", cantidad " + cantidad + ".";
                    Long movId = registrarMovimientoNotaPedido(nota, det.getProducto().getId(), almacenFallback.getId(),
                            TIPO_MOVIMIENTO_CANCELACION_VENTA_ID, cantidad, false, motivoMovimiento, detalle);
                    resumen.agregar(movId, cantidad);
                }
            }
            return resumen;
        }
        for (MovimientoStock mov : salidas) {
            if (mov.getProducto() == null || mov.getProducto().getId() == null) {
                continue;
            }
            if (mov.getAlmacen() == null || mov.getAlmacen().getId() == null) {
                continue;
            }
            int cantidad = mov.getCantidad() == null ? 0 : mov.getCantidad();
            if (cantidad < 1) {
                continue;
            }
            String detalle = "Cancelación venta Nota Pedido " + notaLabel + " por " + autor
                    + ". Retorno almacén " + mov.getAlmacen().getId()
                    + ", producto " + mov.getProducto().getId()
                    + ", cantidad " + cantidad + ".";
            Long movId = registrarMovimientoNotaPedido(nota, mov.getProducto().getId(), mov.getAlmacen().getId(),
                    TIPO_MOVIMIENTO_CANCELACION_VENTA_ID, cantidad, false, motivoMovimiento, detalle);
            resumen.agregar(movId, cantidad);
        }
        return resumen;
    }

    private Long registrarMovimientoNotaPedido(NotaPedido nota, Long productoId, Long almacenId, Long tipoMovimientoId,
                                               int cantidad, boolean salida, String motivo, String detalle) {
        MovimientoRequest movReq = new MovimientoRequest();
        movReq.setProductoId(productoId);
        movReq.setAlmacenId(almacenId);
        movReq.setTipoMovimientoId(tipoMovimientoId);
        movReq.setCantidad(cantidad);
        movReq.setMotivo(motivo);
        movReq.setDetalle(detalle);
        movReq.setSalida(salida);
        KardexMovimientoResponse kardex = movimientoStockService.registrarMovimiento(movReq);
        movimientoStockService.aprobarMovimiento(kardex.getId(), movReq.getMotivo());
        movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
            ms.setDocumentoTipo(DOCUMENTO_TIPO_NOTA_PEDIDO);
            ms.setDocumentoId(nota.getId());
            movimientoStockRepository.save(ms);
        });
        return kardex.getId();
    }

    private String buildMotivoMovimiento(String base, String notaLabel, String motivoExtra) {
        String motivo = base + " - Nota Pedido " + notaLabel;
        if (motivoExtra != null && !motivoExtra.isBlank()) {
            motivo = motivo + " - " + motivoExtra.trim();
        }
        return motivo;
    }

    private String buildLabelNotaPedido(NotaPedido nota) {
        String numero = buildNumeroNota(nota);
        if (numero != null && !numero.isBlank()) {
            return numero;
        }
        if (nota != null && nota.getId() != null) {
            return "NP " + nota.getId();
        }
        return "Nota Pedido";
    }

    private Almacen resolverAlmacenFallback(NotaPedido nota) {
        Almacen almacen = obtenerPrimerAlmacen(nota);
        if (almacen != null) {
            return almacen;
        }
        List<Almacen> activos = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        if (activos != null && !activos.isEmpty()) {
            return activos.get(0);
        }
        List<Almacen> todos = almacenRepository.findAll();
        return todos.isEmpty() ? null : todos.get(0);
    }

    private static class MovimientoResumen {
        private final List<Long> movimientoIds = new java.util.ArrayList<>();
        private int totalUnidades;
        private int movimientosCreados;

        private void agregar(Long movimientoId, int cantidad) {
            movimientoIds.add(movimientoId);
            movimientosCreados = movimientoIds.size();
            totalUnidades += cantidad;
        }
    }

    private ComprobanteVentaResponse mapearComprobanteRespuesta(ComprobanteVenta comp, NotaPedido nota, List<Long> movimientoIds) {
        ComprobanteVentaResponse resp = new ComprobanteVentaResponse();
        resp.setId(comp.getId());
        resp.setTipo(comp.getTipo());
        resp.setSerie(comp.getSerie());
        resp.setCorrelativo(comp.getCorrelativo());
        resp.setNumero(comp.getNumero());
        resp.setClienteId(comp.getCliente() != null ? comp.getCliente().getId() : null);
        if (comp.getCliente() != null) {
            resp.setClienteNombre(buildNombreCliente(comp.getCliente()));
            String doc = comp.getCliente().getRuc();
            if (doc == null || doc.isBlank()) {
                doc = comp.getCliente().getNumeroDocumento();
            }
            resp.setClienteDocumento(doc);
        }
        resp.setReceptorNombre(comp.getReceptorNombre());
        resp.setReceptorNumDoc(comp.getReceptorNumDoc());
        resp.setAlmacenId(comp.getAlmacen() != null ? comp.getAlmacen().getId() : null);
        resp.setNotaPedidoId(comp.getNotaPedido() != null ? comp.getNotaPedido().getId() : null);
        resp.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        resp.setEstado(comp.getEstado());
        resp.setSunatEstado(comp.getSunatEstado());
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        if (comp.getAjusteTipo() != null) {
            resp.setAjusteTipo(comp.getAjusteTipo().name());
        } else if (nota != null && nota.getAjusteTipo() != null) {
            resp.setAjusteTipo(nota.getAjusteTipo().name());
        }
        if (comp.getAjusteForma() != null) {
            resp.setAjusteForma(comp.getAjusteForma().name());
        } else if (nota != null && nota.getAjusteForma() != null) {
            resp.setAjusteForma(nota.getAjusteForma().name());
        }
        resp.setAjusteValor(comp.getAjusteValor() != null ? comp.getAjusteValor() : (nota != null ? nota.getAjusteValor() : null));
        resp.setAjusteMonto(comp.getAjusteMonto() != null ? comp.getAjusteMonto() : (nota != null ? nota.getAjusteMonto() : null));
        resp.setFuncionarioId(nota != null && nota.getVendedor() != null ? nota.getVendedor().getId() : null);
        if (nota != null && nota.getVendedor() != null) {
            String nombreVend = buildNombreCompleto(nota.getVendedor().getApellidoPaterno(), nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres());
            resp.setFuncionarioNombre(nombreVend);
        }
        resp.setFechaEmision(comp.getFechaEmision());
        resp.setFechaBorrador(comp.getFechaBorrador());
        resp.setFechaEmisionReal(comp.getFechaEmisionReal());
        resp.setFechaAnulacion(comp.getFechaAnulacion());
        resp.setMovimientoStockIds(movimientoIds);
        resp.setUsuarioNombre(comp.getUsuario() != null ? comp.getUsuario().getPersona() : null);
        resp.setCreadoPorNombre(resolveUsuarioNombre(comp.getUsuario()));
        resp.setFormaPago(comp.getFormaPago() != null ? comp.getFormaPago().name() : null);
        resp.setTipoPago(TipoPagoComprobante.normalizarNombre(comp.getTipoPago()));
        resp.setFechaVencimiento(comp.getFechaVencimiento());
        resp.setCuotas(comp.getCuotas());
        resp.setFrecuenciaDias(comp.getFrecuenciaDias());
        resp.setObservaciones(comp.getObservaciones());
        List<ComprobanteVentaDetalleResponse> dets = comp.getDetalles() == null ? List.of()
                : comp.getDetalles().stream()
                    .map(this::mapearDetalleRespuesta)
                    .collect(Collectors.toList());
        resp.setDetalles(dets);
        resp.setFuncionarioId(comp.getFuncionario() != null ? comp.getFuncionario().getId() : null);
        if (comp.getFuncionario() != null) {
            String nombre = buildNombreCompleto(comp.getFuncionario().getApellidoPaterno(), comp.getFuncionario().getApellidoMaterno(), comp.getFuncionario().getNombres());
            resp.setFuncionarioNombre(nombre);
        }
        if (comp.getEmitidoPor() != null) {
            resp.setEmitidoPorId(comp.getEmitidoPor().getId());
            resp.setEmitidoPorNombre(comp.getEmitidoPor().getPersona());
        }
        resp.setAprobadoPorNombre(resolveUsuarioNombre(comp.getEmitidoPor()));
        if (comp.getAnuladoPor() != null) {
            resp.setAnuladoPorId(comp.getAnuladoPor().getId());
            resp.setAnuladoPorNombre(comp.getAnuladoPor().getPersona());
        }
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

}
