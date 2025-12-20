package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.ComprobanteVentaDetalleRequest;
import com.factura.sistemafactura.dto.ComprobanteVentaDetalleResponse;
import com.factura.sistemafactura.dto.ComprobanteVentaRequest;
import com.factura.sistemafactura.dto.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.NotaPedido;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.repository.AlmacenRepository;
import com.factura.sistemafactura.repository.ClienteRepository;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.MovimientoStockRepository;
import com.factura.sistemafactura.repository.NotaPedidoRepository;
import com.factura.sistemafactura.repository.ProductoRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ComprobanteVentaService {

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ClienteRepository clienteRepository;
    private final AlmacenRepository almacenRepository;
    private final ProductoRepository productoRepository;
    private final NotaPedidoRepository notaPedidoRepository;
    private final SeriesService seriesService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final UsuarioRepository usuarioRepository;

    public ComprobanteVentaService(ComprobanteVentaRepository comprobanteVentaRepository,
            ClienteRepository clienteRepository,
            AlmacenRepository almacenRepository,
            ProductoRepository productoRepository,
            NotaPedidoRepository notaPedidoRepository,
            SeriesService seriesService,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            UsuarioRepository usuarioRepository) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.clienteRepository = clienteRepository;
        this.almacenRepository = almacenRepository;
        this.productoRepository = productoRepository;
        this.notaPedidoRepository = notaPedidoRepository;
        this.seriesService = seriesService;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.usuarioRepository = usuarioRepository;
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

        NumeroDocumento numero = seriesService.siguiente(mapearTipoSerie(request.getTipo()), request.getSerie());
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(request.getTipo());
        comp.setSerie(numero.getSerie());
        comp.setCorrelativo(numero.getCorrelativo());
        comp.setNumero(numero.getNumero());
        comp.setCliente(cliente);
        comp.setAlmacen(almacen);
        comp.setNotaPedido(notaPedido);
        comp.setSubtotal(request.getSubtotal());
        comp.setIgv(request.getIgv());
        comp.setTotal(request.getTotal());
        comp.setUsuario(crearReferenciaUsuario(usuario.getId()));

        BigDecimal totalCalculado = BigDecimal.ZERO;
        List<ComprobanteVentaDetalle> detalles = new ArrayList<>();
        for (ComprobanteVentaDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
            det.setComprobanteVenta(comp);
            det.setProducto(producto);
            det.setCantidad(detReq.getCantidad());
            det.setPrecioUnitario(detReq.getPrecioUnitario());
            BigDecimal total = detReq.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(detReq.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            det.setTotal(total);
            totalCalculado = totalCalculado.add(total);
            detalles.add(det);
        }
        if (totalCalculado.compareTo(request.getTotal()) != 0) {
            throw new IllegalArgumentException("El total no coincide con el detalle calculado");
        }
        comp.getDetalles().addAll(detalles);

        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);

        List<Long> movimientos = new ArrayList<>();
        for (ComprobanteVentaDetalle det : guardado.getDetalles()) {
            com.factura.sistemafactura.dto.MovimientoRequest movimiento = new com.factura.sistemafactura.dto.MovimientoRequest();
            movimiento.setProductoId(det.getProducto().getId());
            movimiento.setAlmacenId(guardado.getAlmacen().getId());
            movimiento.setTipoMovimientoId(request.getTipoMovimientoId());
            movimiento.setCantidad(det.getCantidad());
            movimiento.setMotivo("Venta " + guardado.getSerie() + "-" + String.format("%08d", guardado.getCorrelativo()));
            movimiento.setDetalle("Comprobante " + guardado.getTipo().name());
            movimiento.setSalida(true);
            var kardex = movimientoStockService.registrarMovimiento(movimiento);
            movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                ms.setComprobanteVenta(guardado);
                movimientoStockRepository.save(ms);
            });
            movimientos.add(kardex.getId());
        }
        return mapearRespuesta(guardado, movimientos);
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
        resp.setFechaEmision(comp.getFechaEmision());
        resp.setMovimientoStockIds(movimientoIds);
        List<ComprobanteVentaDetalleResponse> dets = comp.getDetalles() == null ? List.of()
                : comp.getDetalles().stream().map(det -> {
                    ComprobanteVentaDetalleResponse d = new ComprobanteVentaDetalleResponse();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setTotal(det.getTotal());
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
    }

    private TipoSerie mapearTipoSerie(TipoComprobanteVenta tipo) {
        if (tipo == TipoComprobanteVenta.FACTURA) {
            return TipoSerie.FACTURA;
        }
        return TipoSerie.BOLETA;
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
}
