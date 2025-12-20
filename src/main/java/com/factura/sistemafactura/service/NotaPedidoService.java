package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.dto.NotaPedidoDetalleRequest;
import com.factura.sistemafactura.dto.NotaPedidoDetalleResponse;
import com.factura.sistemafactura.dto.NotaPedidoRequest;
import com.factura.sistemafactura.dto.NotaPedidoResponse;
import com.factura.sistemafactura.dto.NotaPedidoDetalleRetiroRequest;
import com.factura.sistemafactura.dto.RetirosDetalleResponse;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.EstadoNotaPedido;
import com.factura.sistemafactura.entity.NotaPedido;
import com.factura.sistemafactura.entity.NotaPedidoDetalle;
import com.factura.sistemafactura.entity.NotaPedidoDetalleAlmacen;
import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.repository.ClienteRepository;
import com.factura.sistemafactura.repository.AlmacenRepository;
import com.factura.sistemafactura.repository.NotaPedidoRepository;
import com.factura.sistemafactura.repository.ProductoRepository;
import com.factura.sistemafactura.repository.StockAlmacenRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

@Service
public class NotaPedidoService {

    private static final BigDecimal IGV_RATE = new BigDecimal("0.18");
    private static final BigDecimal TOLERANCIA_REDONDEO = new BigDecimal("0.01");

    private final NotaPedidoRepository notaPedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;

    public NotaPedidoService(NotaPedidoRepository notaPedidoRepository,
            ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            AlmacenRepository almacenRepository,
            StockAlmacenRepository stockAlmacenRepository) {
        this.notaPedidoRepository = notaPedidoRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
    }

    @Transactional(readOnly = true)
    public NumeroDocumento siguienteNumero() {
        String serie = "C001";
        Integer max = notaPedidoRepository.findTopBySerieOrderByCorrelativoDesc(serie)
                .map(NotaPedido::getCorrelativo)
                .orElse(null);
        int siguiente = (max == null || max < 1) ? 1 : max + 1;
        String numero = serie + "-" + String.format("%08d", siguiente);
        return new NumeroDocumento(serie, siguiente, numero);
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

        NumeroDocumento numero = siguienteNumero();
        NotaPedido nota = new NotaPedido();
        nota.setCliente(cliente);
        nota.setUsuario(crearReferenciaUsuario(usuario.getId()));
        nota.setSerie(numero.getSerie());
        nota.setCorrelativo(numero.getCorrelativo());
        nota.setNumero(numero.getNumero());

        BigDecimal subtotalCalculado = BigDecimal.ZERO;
        for (NotaPedidoDetalleRequest detReq : request.getDetalles()) {
            Producto producto = productoRepository.findById(detReq.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + detReq.getProductoId()));
            validarRetiros(detReq, producto.getId());
            NotaPedidoDetalle det = new NotaPedidoDetalle();
            det.setNotaPedido(nota);
            det.setProducto(producto);
            int cantidadTotal = detReq.getCantidad();
            if (detReq.getRetiros() != null && !detReq.getRetiros().isEmpty()) {
                cantidadTotal = detReq.getRetiros().stream().mapToInt(r -> r.getCantidad() == null ? 0 : r.getCantidad()).sum();
            }
            det.setCantidad(cantidadTotal);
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
        BigDecimal igvCalculado = subtotalCalculado.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = subtotalCalculado.add(igvCalculado).setScale(2, RoundingMode.HALF_UP);

        BigDecimal subtotalEnviado = request.getSubtotal();
        BigDecimal igvEnviado = request.getIgv();
        BigDecimal totalEnviado = request.getTotal();

        if (fueraDeTolerancia(subtotalEnviado, subtotalCalculado)
                || fueraDeTolerancia(igvEnviado, igvCalculado)
                || fueraDeTolerancia(totalEnviado, totalCalculado)) {
            throw new IllegalArgumentException(String.format(
                    "Totales no coinciden. subtotalEnviado=%s subtotalCalculado=%s igvEnviado=%s igvCalculado=%s totalEnviado=%s totalCalculado=%s",
                    valor(subtotalEnviado), subtotalCalculado, valor(igvEnviado), igvCalculado, valor(totalEnviado), totalCalculado));
        }

        nota.setSubtotal(subtotalCalculado);
        nota.setIgv(igvCalculado);
        nota.setTotal(totalCalculado);
        nota.setEstado(Boolean.TRUE.equals(request.getAprobar()) ? EstadoNotaPedido.CONFIRMADA : EstadoNotaPedido.PENDIENTE);

        NotaPedido guardado = notaPedidoRepository.save(nota);
        return mapearRespuesta(guardado);
    }

    @Transactional
    public NotaPedidoResponse aprobar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() == EstadoNotaPedido.CONFIRMADA) {
            return mapearRespuesta(nota);
        }
        nota.setEstado(EstadoNotaPedido.CONFIRMADA);
        return mapearRespuesta(notaPedidoRepository.save(nota));
    }

    @Transactional
    public NotaPedidoResponse cancelar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        nota.setEstado(EstadoNotaPedido.CANCELADA);
        return mapearRespuesta(notaPedidoRepository.save(nota));
    }

    private NotaPedidoResponse mapearRespuesta(NotaPedido nota) {
        NotaPedidoResponse resp = new NotaPedidoResponse();
        resp.setId(nota.getId());
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(nota.getNumero());
        resp.setClienteId(nota.getCliente() != null ? nota.getCliente().getId() : null);
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setFechaCreacion(nota.getFechaCreacion());
        List<NotaPedidoDetalleResponse> dets = nota.getDetalles() == null ? List.of()
                : nota.getDetalles().stream().map(det -> {
                    NotaPedidoDetalleResponse d = new NotaPedidoDetalleResponse();
                    d.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
                    d.setCantidad(det.getCantidad());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setTotal(det.getTotal());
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
            if (r.getCantidad() == null || r.getCantidad() < 0) {
                throw new IllegalArgumentException("Cantidad inválida en retiro de almacén " + r.getAlmacenId());
            }
            total += r.getCantidad();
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
        detReq.setCantidad(total);
    }

    private boolean fueraDeTolerancia(BigDecimal enviado, BigDecimal calculado) {
        if (enviado == null) {
            return false;
        }
        return enviado.subtract(calculado).abs().compareTo(TOLERANCIA_REDONDEO) > 0;
    }

    private String valor(BigDecimal num) {
        return num == null ? "null" : num.toPlainString();
    }
}
