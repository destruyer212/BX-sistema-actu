package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.ComprobanteVentaDetalleResponse;
import com.factura.sistemafactura.dto.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.dto.NotaPedidoDetalleRequest;
import com.factura.sistemafactura.dto.NotaPedidoDetalleResponse;
import com.factura.sistemafactura.dto.NotaPedidoRequest;
import com.factura.sistemafactura.dto.NotaPedidoResponse;
import com.factura.sistemafactura.dto.NotaPedidoDetalleRetiroRequest;
import com.factura.sistemafactura.dto.NotaPedidoFacturarRequest;
import com.factura.sistemafactura.dto.NotaPedidoListadoResponse;
import com.factura.sistemafactura.dto.RetirosDetalleResponse;
import com.factura.sistemafactura.dto.StockPorAlmacenResponse;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.EstadoNotaPedido;
import com.factura.sistemafactura.entity.NotaPedido;
import com.factura.sistemafactura.entity.NotaPedidoDetalle;
import com.factura.sistemafactura.entity.NotaPedidoDetalleAlmacen;
import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.MovimientoStock;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.Series;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoPrecioProducto;
import com.factura.sistemafactura.entity.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.Funcionario;
import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.exception.ConflictException;
import com.factura.sistemafactura.exception.ValidationException;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.repository.ClienteRepository;
import com.factura.sistemafactura.repository.AlmacenRepository;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.NotaPedidoRepository;
import com.factura.sistemafactura.repository.ProductoRepository;
import com.factura.sistemafactura.repository.StockAlmacenRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import com.factura.sistemafactura.repository.MovimientoStockRepository;
import com.factura.sistemafactura.repository.FuncionarioRepository;
import com.factura.sistemafactura.service.MovimientoStockService;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class NotaPedidoService {

    private static final Logger log = LoggerFactory.getLogger(NotaPedidoService.class);
    private static final BigDecimal IGV_RATE = new BigDecimal("0.18");
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final ZoneId ZONA_UTC = ZoneId.of("UTC");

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
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido requiere al menos un detalle");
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

        BigDecimal subtotalCalculado = BigDecimal.ZERO;
        for (NotaPedidoDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            validarRetiros(detReq, producto.getId());
            NotaPedidoDetalle det = new NotaPedidoDetalle();
            det.setNotaPedido(nota);
            det.setProducto(producto);
            TipoPrecioProducto precioTipo = resolverPrecioTipo(detReq.getPrecioTipo());
            validarPrecioOferta(cliente, precioTipo);
            validarPrecioDisponible(producto, precioTipo);
            BigDecimal precioBase = obtenerPrecioBaseProducto(producto);
            int cantidadTotal = detReq.getCantidad();
            if (detReq.getRetiros() != null && !detReq.getRetiros().isEmpty()) {
                cantidadTotal = detReq.getRetiros().stream().mapToInt(r -> r.getCantidad() == null ? 0 : r.getCantidad()).sum();
            }
            det.setCantidad(cantidadTotal);
            det.setPrecioTipo(precioTipo);
            det.setPrecioBase(precioBase);
            det.setPrecioUnitario(detReq.getPrecioUnitario());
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
            subtotalCalculado = subtotalCalculado.add(total);
            nota.getDetalles().add(det);
        }

        subtotalCalculado = subtotalCalculado.setScale(2, RoundingMode.HALF_UP);
        BigDecimal ajusteMonto = calcularAjuste(request, subtotalCalculado);
        BigDecimal subtotalAjustado = subtotalCalculado.add(ajusteMonto).setScale(2, RoundingMode.HALF_UP);
        BigDecimal igvCalculado = subtotalAjustado.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = subtotalAjustado.add(igvCalculado).setScale(2, RoundingMode.HALF_UP);

        asignarAjuste(nota, request, ajusteMonto);
        nota.setSubtotal(subtotalAjustado);
        nota.setIgv(igvCalculado);
        nota.setTotal(totalCalculado);
        nota.setEstado(Boolean.TRUE.equals(request.getAprobar()) ? EstadoNotaPedido.CONFIRMADA : EstadoNotaPedido.PENDIENTE);

        NotaPedido guardado = notaPedidoRepository.save(nota);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public ComprobanteVentaResponse guardarBorrador(Long notaPedidoId, NotaPedidoFacturarRequest request) {
        if (request == null || request.getTipo() == null) {
            throw new IllegalArgumentException("Tipo de comprobante es obligatorio");
        }
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        validarNotaNoCerrada(notaPedidoId);
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("Solo se pueden facturar notas confirmadas");
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        if (nota.getVendedor() == null) {
            throw new IllegalArgumentException("Debe seleccionar un vendedor en la Nota de Pedido");
        }
        validarTipoComprobanteCliente(nota.getCliente(), request.getTipo());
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
            receptorSnapshotService.aplicarSnapshot(borrador, nota.getCliente(), nota);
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
        borrador.setEstado(EstadoComprobanteVenta.BORRADOR);
        borrador.setSerie(null);
        borrador.setCorrelativo(null);
        borrador.setAlmacen(almacenPrincipal);
        LocalDateTime fechaEmision = request.getFechaEmision() != null
                ? request.getFechaEmision().atStartOfDay(ZONA_LIMA).toLocalDateTime()
                : LocalDate.now(ZONA_LIMA).atStartOfDay();
        borrador.setFechaEmision(fechaEmision);
        borrador.setFechaEmisionReal(null);
        borrador.setFechaAnulacion(null);
        borrador.setEmitidoPor(null);
        borrador.setAnuladoPor(null);
        borrador.setFormaPago(request.getFormaPago());
        borrador.setTipoPago(request.getTipoPago());
        borrador.setFechaVencimiento(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getFechaVencimiento() : null);
        borrador.setCuotas(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getCuotas() : null);
        borrador.setFrecuenciaDias(request.getFormaPago() == FormaPagoComprobante.CREDITO ? request.getFrecuenciaDias() : null);
        borrador.setObservaciones(request.getObservaciones());

        BigDecimal subtotalBase = calcularSubtotalDesdeNota(nota);
        BigDecimal ajusteMonto = calcularAjusteDesdeNota(nota, subtotalBase);
        BigDecimal subtotalAjustado = subtotalBase.add(ajusteMonto).setScale(2, RoundingMode.HALF_UP);
        BigDecimal igvCalculado = subtotalAjustado.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = subtotalAjustado.add(igvCalculado).setScale(2, RoundingMode.HALF_UP);
        borrador.setSubtotal(subtotalAjustado);
        borrador.setIgv(igvCalculado);
        borrador.setTotal(totalCalculado);

        for (NotaPedidoDetalle det : nota.getDetalles()) {
            if (det.getPrecioUnitario() == null || det.getPrecioUnitario().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Precio unitario inválido para el producto " + det.getProducto().getNombre());
            }
            if (det.getPrecioTipo() == null) {
                throw new IllegalArgumentException("Tipo de precio no definido para el producto " + det.getProducto().getNombre());
            }
            if (det.getPrecioBase() == null) {
                throw new IllegalArgumentException("Precio base no definido para el producto " + det.getProducto().getNombre());
            }
            ComprobanteVentaDetalle detalle = new ComprobanteVentaDetalle();
            detalle.setComprobanteVenta(borrador);
            detalle.setProducto(det.getProducto());
            detalle.setCantidad(det.getCantidad());
            detalle.setPrecioUnitario(det.getPrecioUnitario());
            detalle.setPrecioTipo(det.getPrecioTipo());
            detalle.setPrecioBase(det.getPrecioBase());
            BigDecimal totalLinea = det.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(det.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            detalle.setTotal(totalLinea);
            borrador.getDetalles().add(detalle);
        }

        ComprobanteVenta guardado = comprobanteVentaRepository.save(borrador);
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
                    throw new IllegalArgumentException("Stock insuficiente en almacén " + ret.getAlmacen().getNombre()
                            + " para el producto " + det.getProducto().getNombre());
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
        List<Long> movimientoIds = registrarMovimientosVenta(guardado, nota);
        return mapearComprobanteRespuesta(guardado, nota, movimientoIds);
    }

    @Transactional
    public NotaPedidoResponse aprobar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        validarNotaNoCerrada(id);
        if (nota.getEstado() == EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("La nota de pedido ya se encuentra confirmada");
        }
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            NumeroDocumento numero = obtenerNumeroEmision(TipoSerie.NOTA_PEDIDO, "NOTA_PEDIDO");
            nota.setSerie(numero.getSerie());
            nota.setCorrelativo(numero.getCorrelativo());
        }
        nota.setEstado(EstadoNotaPedido.CONFIRMADA);
        NotaPedido guardado = guardarNotaPedidoConReintento(nota);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public NotaPedidoResponse cancelar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        validarNotaNoCerrada(id);
        nota.setEstado(EstadoNotaPedido.CANCELADA);
        return mapearRespuesta(notaPedidoRepository.save(nota));
    }

    private void validarNotaNoCerrada(Long notaPedidoId) {
        if (notaPedidoId == null) {
            return;
        }
        if (comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(notaPedidoId,
                List.of(EstadoComprobanteVenta.EMITIDA, EstadoComprobanteVenta.ANULADA))) {
            throw new ConflictException("Nota de Pedido cerrada: ya tiene comprobante EMITIDA/ANULADA");
        }
    }

    private NotaPedidoResponse mapearRespuesta(NotaPedido nota) {
        NotaPedidoResponse resp = new NotaPedidoResponse();
        resp.setId(nota.getId());
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(nota.getNumero());
        if (nota.getCliente() != null) {
            resp.setClienteId(nota.getCliente().getId());
            resp.setClienteNombre(buildNombreCliente(nota.getCliente()));
            resp.setClienteTipoId(nota.getCliente().getTipoCliente() != null ? nota.getCliente().getTipoCliente().getId() : null);
            resp.setClienteTipoPersonaCodigo(nota.getCliente().getTipoPersona() != null
                    ? nota.getCliente().getTipoPersona().getCodigo()
                    : null);
            String doc = nota.getCliente().getRuc();
            if (doc == null || doc.isBlank()) {
                doc = nota.getCliente().getNumeroDocumento();
            }
            resp.setClienteDocumento(doc);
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
        resp.setFechaCreacion(convertirUtcALima(nota.getFechaCreacion()));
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
                    d.setPrecioBase(det.getPrecioBase());
                    d.setPrecioTipo(det.getPrecioTipo() != null ? det.getPrecioTipo().name() : null);
                    d.setTotal(det.getTotal());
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
            comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.EMITIDA).ifPresent(comp -> {
                resp.setTieneComprobante(true);
                resp.setComprobanteNumero(comp.getNumero());
                resp.setComprobanteEmitidoId(comp.getId());
                resp.setComprobanteEstado(EstadoComprobanteVenta.EMITIDA.name());
                resp.setComprobanteId(comp.getId());
            });
            if (resp.getComprobanteEstado() == null) {
                comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.ANULADA).ifPresent(comp -> {
                    resp.setTieneComprobante(true);
                    resp.setComprobanteNumero(comp.getNumero());
                    resp.setComprobanteEstado(EstadoComprobanteVenta.ANULADA.name());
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

    private BigDecimal obtenerPrecioBaseProducto(Producto producto) {
        BigDecimal base = producto.getPrecioUnitario();
        if (base == null) {
            throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio unitario configurado");
        }
        return base;
    }

    private void validarPrecioDisponible(Producto producto, TipoPrecioProducto tipo) {
        if (tipo == null || tipo == TipoPrecioProducto.UNITARIO) {
            if (producto.getPrecioUnitario() == null) {
                throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio unitario configurado");
            }
            return;
        }
        if (tipo == TipoPrecioProducto.MAYOR && producto.getPrecioMayor() == null) {
            throw new IllegalArgumentException("El producto " + producto.getId() + " no tiene precio mayorista configurado");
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

    private void validarPrecioOferta(Cliente cliente, TipoPrecioProducto tipo) {
        if (tipo != TipoPrecioProducto.OFERTA) {
            return;
        }
        Long tipoClienteId = cliente.getTipoCliente() != null ? cliente.getTipoCliente().getId() : null;
        if (tipoClienteId == null || tipoClienteId != 2L) {
            throw new IllegalArgumentException("Solo los clientes especiales pueden usar el precio oferta");
        }
    }

    private void validarParametrosFacturacion(NotaPedidoFacturarRequest request) {
        if (request.getFormaPago() == null) {
            throw new IllegalArgumentException("La forma de pago es obligatoria");
        }
        if (request.getTipoPago() == null) {
            throw new IllegalArgumentException("El tipo de pago es obligatorio");
        }
        if (request.getFormaPago() == FormaPagoComprobante.CONTADO) {
            if (request.getTipoPago() == TipoPagoComprobante.LETRAS || request.getTipoPago() == TipoPagoComprobante.CUOTAS) {
                throw new IllegalArgumentException("Las letras/cuotas requieren forma de pago crédito");
            }
        } else {
            if (request.getFechaVencimiento() == null) {
                throw new IllegalArgumentException("La fecha de vencimiento es obligatoria para crédito");
            }
            if (request.getTipoPago() == TipoPagoComprobante.LETRAS || request.getTipoPago() == TipoPagoComprobante.CUOTAS) {
                if (request.getCuotas() == null || request.getCuotas() < 1) {
                    throw new IllegalArgumentException("Las cuotas deben ser un número mayor a cero");
                }
                if (request.getFrecuenciaDias() == null || request.getFrecuenciaDias() < 1) {
                    throw new IllegalArgumentException("La frecuencia en días debe ser mayor a cero");
                }
            }
        }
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
        for (int intento = 0; intento < 2; intento++) {
            try {
                return notaPedidoRepository.save(nota);
            } catch (DataIntegrityViolationException ex) {
                if (intento >= 1) {
                    throw new ValidationException(Map.of("serie", "Número de nota de pedido duplicado, intente nuevamente"));
                }
                NumeroDocumento numero = obtenerNumeroEmision(TipoSerie.NOTA_PEDIDO, "NOTA_PEDIDO");
                nota.setSerie(numero.getSerie());
                nota.setCorrelativo(numero.getCorrelativo());
            }
        }
        return notaPedidoRepository.save(nota);
    }

    private String buildNombreCompleto(String apPat, String apMat, String nombres) {
        StringBuilder sb = new StringBuilder();
        if (apPat != null && !apPat.isBlank()) sb.append(apPat.trim()).append(" ");
        if (apMat != null && !apMat.isBlank()) sb.append(apMat.trim()).append(" ");
        if (nombres != null && !nombres.isBlank()) sb.append(nombres.trim());
        String res = sb.toString().trim();
        return res.isEmpty() ? nombres : res;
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
                throw new IllegalArgumentException("Stock insuficiente en almacén " + r.getAlmacenId() + " para el producto " + productoId);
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
        List<NotaPedido> lista = notaPedidoRepository.findAll(
                Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"));
        return lista.stream().map(this::mapearListado).collect(Collectors.toList());
    }

    private NotaPedidoListadoResponse mapearListado(NotaPedido nota) {
        NotaPedidoListadoResponse dto = new NotaPedidoListadoResponse();
        dto.setId(nota.getId());
        dto.setNumero(nota.getNumero());
        dto.setFechaCreacion(convertirUtcALima(nota.getFechaCreacion()));
        dto.setClienteNombre(nota.getCliente() != null ? buildNombreCliente(nota.getCliente()) : null);
        dto.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        dto.setTotal(nota.getTotal());
        if (nota.getVendedor() != null) {
            dto.setVendedorNombre(buildNombreCompleto(nota.getVendedor().getApellidoPaterno(), nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres()));
        }
        comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.EMITIDA).ifPresent(comp -> {
            dto.setTieneComprobante(true);
            dto.setComprobanteNumero(comp.getNumero());
            dto.setComprobanteEstado(EstadoComprobanteVenta.EMITIDA.name());
            dto.setComprobanteId(comp.getId());
        });
        if (dto.getComprobanteEstado() == null) {
            comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.ANULADA).ifPresent(comp -> {
                dto.setTieneComprobante(true);
                dto.setComprobanteNumero(comp.getNumero());
                dto.setComprobanteEstado(EstadoComprobanteVenta.ANULADA.name());
                dto.setComprobanteId(comp.getId());
            });
        }
        comprobanteVentaRepository.findFirstByNotaPedidoIdAndEstado(nota.getId(), EstadoComprobanteVenta.BORRADOR)
                .ifPresent(comp -> dto.setComprobanteBorradorId(comp.getId()));
        return dto;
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

    private BigDecimal calcularAjuste(NotaPedidoRequest request, BigDecimal subtotalBase) {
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
            monto = subtotalBase.multiply(valor).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        } else {
            monto = valor;
        }
        if (tipo == TipoAjusteNotaPedido.DESCUENTO && monto.compareTo(subtotalBase) > 0) {
            throw new IllegalArgumentException("El descuento no puede superar el subtotal");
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

    private BigDecimal calcularSubtotalDesdeNota(NotaPedido nota) {
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            BigDecimal totalLinea = det.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(det.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(totalLinea);
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularAjusteDesdeNota(NotaPedido nota, BigDecimal subtotalBase) {
        if (nota.getAjusteTipo() == null || nota.getAjusteForma() == null || nota.getAjusteValor() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal valor = nota.getAjusteValor();
        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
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
        resp.setAlmacenId(comp.getAlmacen() != null ? comp.getAlmacen().getId() : null);
        resp.setNotaPedidoId(comp.getNotaPedido() != null ? comp.getNotaPedido().getId() : null);
        resp.setNotaPedidoNumero(comp.getNotaPedido() != null ? comp.getNotaPedido().getNumero() : null);
        resp.setEstado(comp.getEstado());
        resp.setSunatEstado(comp.getSunatEstado());
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        resp.setAjusteMonto(nota != null ? nota.getAjusteMonto() : null);
        resp.setFuncionarioId(nota != null && nota.getVendedor() != null ? nota.getVendedor().getId() : null);
        if (nota != null && nota.getVendedor() != null) {
            String nombreVend = buildNombreCompleto(nota.getVendedor().getApellidoPaterno(), nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres());
            resp.setFuncionarioNombre(nombreVend);
        }
        resp.setFechaEmision(convertirUtcALima(comp.getFechaEmision()));
        resp.setFechaBorrador(convertirUtcALima(comp.getFechaBorrador()));
        resp.setFechaEmisionReal(convertirUtcALima(comp.getFechaEmisionReal()));
        resp.setFechaAnulacion(convertirUtcALima(comp.getFechaAnulacion()));
        resp.setMovimientoStockIds(movimientoIds);
        resp.setUsuarioNombre(comp.getUsuario() != null ? comp.getUsuario().getPersona() : null);
        resp.setFormaPago(comp.getFormaPago() != null ? comp.getFormaPago().name() : null);
        resp.setTipoPago(comp.getTipoPago() != null ? comp.getTipoPago().name() : null);
        resp.setFechaVencimiento(comp.getFechaVencimiento());
        resp.setCuotas(comp.getCuotas());
        resp.setFrecuenciaDias(comp.getFrecuenciaDias());
        resp.setObservaciones(comp.getObservaciones());
        List<ComprobanteVentaDetalleResponse> dets = comp.getDetalles() == null ? List.of()
                : comp.getDetalles().stream().map(det -> {
                    ComprobanteVentaDetalleResponse d = new ComprobanteVentaDetalleResponse();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setPrecioBase(det.getPrecioBase());
                    d.setPrecioTipo(det.getPrecioTipo() != null ? det.getPrecioTipo().name() : null);
                    d.setTotal(det.getTotal());
                    return d;
                }).collect(Collectors.toList());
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
        if (comp.getAnuladoPor() != null) {
            resp.setAnuladoPorId(comp.getAnuladoPor().getId());
            resp.setAnuladoPorNombre(comp.getAnuladoPor().getPersona());
        }
        return resp;
    }

    private LocalDateTime convertirUtcALima(LocalDateTime fechaUtc) {
        if (fechaUtc == null) {
            return null;
        }
        return fechaUtc.atZone(ZONA_UTC).withZoneSameInstant(ZONA_LIMA).toLocalDateTime();
    }
}
