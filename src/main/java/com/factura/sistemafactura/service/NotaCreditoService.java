package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.NotaCreditoDetalleRequest;
import com.factura.sistemafactura.dto.NotaCreditoDetalleResponse;
import com.factura.sistemafactura.dto.NotaCreditoRequest;
import com.factura.sistemafactura.dto.NotaCreditoResponse;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.NotaCredito;
import com.factura.sistemafactura.entity.NotaCreditoDetalle;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.SunatEstado;
import com.factura.sistemafactura.entity.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.MovimientoStockRepository;
import com.factura.sistemafactura.repository.NotaCreditoRepository;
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
public class NotaCreditoService {

    private final NotaCreditoRepository notaCreditoRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ProductoRepository productoRepository;
    private final SeriesService seriesService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final UsuarioRepository usuarioRepository;

    public NotaCreditoService(NotaCreditoRepository notaCreditoRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            ProductoRepository productoRepository,
            SeriesService seriesService,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            UsuarioRepository usuarioRepository) {
        this.notaCreditoRepository = notaCreditoRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.productoRepository = productoRepository;
        this.seriesService = seriesService;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public NotaCreditoResponse emitir(NotaCreditoRequest request) {
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de crédito requiere al menos un detalle");
        }
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(request.getComprobanteId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("Solo se permite nota de crédito sobre comprobantes aceptados por SUNAT");
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        String serie = request.getSerie();
        if (serie == null || serie.isBlank()) {
            serie = comprobante.getTipo() == TipoComprobanteVenta.FACTURA ? "FC01" : "BC01";
        }
        NumeroDocumento numero = seriesService.siguiente(TipoSerie.NOTA_CREDITO, serie);

        NotaCredito nota = new NotaCredito();
        nota.setComprobanteVenta(comprobante);
        nota.setSerie(numero.getSerie());
        nota.setCorrelativo(numero.getCorrelativo());
        nota.setNumero(numero.getNumero());
        nota.setMotivoCodigo(request.getMotivoCodigo());
        nota.setMotivoDescripcion(request.getMotivoDescripcion());
        nota.setSubtotal(request.getSubtotal());
        nota.setIgv(request.getIgv());
        nota.setTotal(request.getTotal());
        nota.setUsuario(crearReferenciaUsuario(usuario.getId()));

        BigDecimal totalCalculado = BigDecimal.ZERO;
        List<NotaCreditoDetalle> detalles = new ArrayList<>();
        for (NotaCreditoDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            NotaCreditoDetalle det = new NotaCreditoDetalle();
            det.setNotaCredito(nota);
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
        nota.getDetalles().addAll(detalles);

        NotaCredito guardada = notaCreditoRepository.save(nota);

        List<Long> movimientos = new ArrayList<>();
        for (NotaCreditoDetalle det : guardada.getDetalles()) {
            com.factura.sistemafactura.dto.MovimientoRequest movimiento = new com.factura.sistemafactura.dto.MovimientoRequest();
            movimiento.setProductoId(det.getProducto().getId());
            if (guardada.getComprobanteVenta() == null || guardada.getComprobanteVenta().getAlmacen() == null) {
                throw new IllegalStateException("El comprobante no tiene almacén asignado");
            }
            movimiento.setAlmacenId(guardada.getComprobanteVenta().getAlmacen().getId());
            movimiento.setTipoMovimientoId(request.getTipoMovimientoId());
            movimiento.setCantidad(det.getCantidad());
            movimiento.setMotivo("Nota de crédito " + guardada.getSerie() + "-" + String.format("%08d", guardada.getCorrelativo()));
            movimiento.setDetalle("Devolución");
            movimiento.setSalida(false);
            var kardex = movimientoStockService.registrarMovimiento(movimiento);
            movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                ms.setNotaCredito(guardada);
                movimientoStockRepository.save(ms);
            });
            movimientos.add(kardex.getId());
        }
        return mapearRespuesta(guardada, movimientos);
    }

    private NotaCreditoResponse mapearRespuesta(NotaCredito nota, List<Long> movimientos) {
        NotaCreditoResponse resp = new NotaCreditoResponse();
        resp.setId(nota.getId());
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(nota.getNumero());
        resp.setComprobanteId(nota.getComprobanteVenta() != null ? nota.getComprobanteVenta().getId() : null);
        resp.setAlmacenId(nota.getComprobanteVenta() != null && nota.getComprobanteVenta().getAlmacen() != null
                ? nota.getComprobanteVenta().getAlmacen().getId()
                : null);
        resp.setMotivoCodigo(nota.getMotivoCodigo());
        resp.setMotivoDescripcion(nota.getMotivoDescripcion());
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setSunatEstado(nota.getSunatEstado());
        resp.setFechaEmision(nota.getFechaEmision());
        resp.setMovimientoStockIds(movimientos);
        List<NotaCreditoDetalleResponse> dets = nota.getDetalles() == null ? List.of()
                : nota.getDetalles().stream().map(det -> {
                    NotaCreditoDetalleResponse d = new NotaCreditoDetalleResponse();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setTotal(det.getTotal());
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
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
