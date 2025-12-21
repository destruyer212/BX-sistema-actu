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
import com.factura.sistemafactura.dto.NotaPedidoEmitirRequest;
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
import com.factura.sistemafactura.entity.MovimientoStock;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.entity.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.entity.Funcionario;
import com.factura.sistemafactura.entity.EstadoRegistro;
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

    private final NotaPedidoRepository notaPedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final SeriesService seriesService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoStockRepository movimientoStockRepository;
    private final FuncionarioRepository funcionarioRepository;

    public NotaPedidoService(NotaPedidoRepository notaPedidoRepository,
            ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            AlmacenRepository almacenRepository,
            StockAlmacenRepository stockAlmacenRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            SeriesService seriesService,
            MovimientoStockService movimientoStockService,
            MovimientoStockRepository movimientoStockRepository,
            FuncionarioRepository funcionarioRepository) {
        this.notaPedidoRepository = notaPedidoRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.seriesService = seriesService;
        this.movimientoStockService = movimientoStockService;
        this.movimientoStockRepository = movimientoStockRepository;
        this.funcionarioRepository = funcionarioRepository;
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
        if (request.getVendedorFuncionarioId() != null) {
            nota.setVendedor(validarVendedor(request.getVendedorFuncionarioId()));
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
    public ComprobanteVentaResponse emitirComprobante(Long notaPedidoId, NotaPedidoEmitirRequest request) {
        if (request == null || request.getTipo() == null) {
            throw new IllegalArgumentException("Tipo de comprobante es obligatorio");
        }
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("Solo se pueden emitir comprobantes de notas confirmadas");
        }
        if (comprobanteVentaRepository.existsByNotaPedidoId(notaPedidoId)) {
            throw new IllegalStateException("La nota de pedido ya tiene un comprobante emitido");
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        if (nota.getVendedor() == null) {
            throw new IllegalArgumentException("Debe seleccionar un vendedor en la Nota de Pedido");
        }

        // Validar retiros y stock
        nota.getDetalles().forEach(det -> {
            validarRetirosDetalleEntidad(det);
            det.getRetirosPorAlmacen().forEach(ret -> {
                int stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(det.getProducto().getId(), ret.getAlmacen().getId())
                        .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                        .orElse(0);
                if (ret.getCantidad() > stock) {
                    throw new IllegalArgumentException("Stock insuficiente en almacén " + ret.getAlmacen().getId() + " para el producto " + det.getProducto().getId());
                }
            });
        });

        BigDecimal subtotalBase = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            BigDecimal totalLinea = det.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(det.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotalBase = subtotalBase.add(totalLinea);
        }
        subtotalBase = subtotalBase.setScale(2, RoundingMode.HALF_UP);
        BigDecimal ajusteMonto = calcularAjusteDesdeNota(nota, subtotalBase);
        BigDecimal subtotalAjustado = subtotalBase.add(ajusteMonto).setScale(2, RoundingMode.HALF_UP);
        BigDecimal igvCalculado = subtotalAjustado.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = subtotalAjustado.add(igvCalculado).setScale(2, RoundingMode.HALF_UP);

        TipoSerie tipoSerie = request.getTipo() == TipoComprobanteVenta.FACTURA ? TipoSerie.FACTURA : TipoSerie.BOLETA;
        String seriePreferida = request.getTipo() == TipoComprobanteVenta.FACTURA ? "F001" : "B001";
        NumeroDocumento numero = seriesService.siguiente(tipoSerie, seriePreferida);

        Almacen almacenPrincipal = obtenerPrimerAlmacen(nota);
        if (almacenPrincipal == null) {
            throw new IllegalArgumentException("No se pudo determinar el almacén de retiro para el comprobante");
        }

        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(request.getTipo());
        comp.setSerie(numero.getSerie());
        comp.setCorrelativo(numero.getCorrelativo());
        comp.setNumero(numero.getNumero());
        comp.setCliente(nota.getCliente());
        comp.setAlmacen(almacenPrincipal);
        comp.setNotaPedido(nota);
        comp.setVendedor(nota.getVendedor());
        comp.setSubtotal(subtotalAjustado);
        comp.setIgv(igvCalculado);
        comp.setTotal(totalCalculado);
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        comp.setUsuario(crearReferenciaUsuario(usuario.getId()));

        List<ComprobanteVentaDetalle> detalles = nota.getDetalles().stream().map(det -> {
            ComprobanteVentaDetalle d = new ComprobanteVentaDetalle();
            d.setComprobanteVenta(comp);
            d.setProducto(det.getProducto());
            d.setCantidad(det.getCantidad());
            d.setPrecioUnitario(det.getPrecioUnitario());
            BigDecimal totalLinea = det.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(det.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            d.setTotal(totalLinea);
            return d;
        }).collect(Collectors.toList());
        comp.getDetalles().addAll(detalles);

        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);

        List<Long> movimientoIds = registrarMovimientosVenta(guardado, nota);
        return mapearComprobanteRespuesta(guardado, nota, movimientoIds);
    }

    @Transactional
    public NotaPedidoResponse aprobar(Long id) {
        NotaPedido nota = notaPedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() == EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalStateException("La nota de pedido ya se encuentra confirmada");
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
        if (nota.getCliente() != null) {
            resp.setClienteId(nota.getCliente().getId());
            resp.setClienteNombre(buildNombreCliente(nota.getCliente()));
            String doc = nota.getCliente().getRuc();
            if (doc == null || doc.isBlank()) {
                doc = nota.getCliente().getNumeroDocumento();
            }
            resp.setClienteDocumento(doc);
            resp.setClienteDireccion(nota.getCliente().getDireccion());
        }
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setFechaCreacion(nota.getFechaCreacion());
        if (nota.getAjusteTipo() != null) {
            resp.setAjusteTipo(nota.getAjusteTipo().name());
        }
        if (nota.getAjusteForma() != null) {
            resp.setAjusteForma(nota.getAjusteForma().name());
        }
        resp.setAjusteValor(nota.getAjusteValor());
        resp.setAjusteMonto(nota.getAjusteMonto());
        if (nota.getVendedor() != null) {
            resp.setVendedorFuncionarioId(nota.getVendedor().getId());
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
            comprobanteVentaRepository.findFirstByNotaPedidoId(nota.getId()).ifPresent(comp -> {
                resp.setTieneComprobante(true);
                resp.setComprobanteNumero(comp.getNumero());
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
        List<NotaPedido> lista = notaPedidoRepository.findAll();
        return lista.stream().map(this::mapearListado).collect(Collectors.toList());
    }

    private NotaPedidoListadoResponse mapearListado(NotaPedido nota) {
        NotaPedidoListadoResponse dto = new NotaPedidoListadoResponse();
        dto.setId(nota.getId());
        dto.setNumero(nota.getNumero());
        dto.setFechaCreacion(nota.getFechaCreacion());
        dto.setClienteNombre(nota.getCliente() != null ? buildNombreCliente(nota.getCliente()) : null);
        dto.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        dto.setTotal(nota.getTotal());
        if (nota.getVendedor() != null) {
            dto.setVendedorNombre(buildNombreCompleto(nota.getVendedor().getApellidoPaterno(), nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres()));
        }
        comprobanteVentaRepository.findFirstByNotaPedidoId(nota.getId()).ifPresent(comp -> {
            dto.setTieneComprobante(true);
            dto.setComprobanteNumero(comp.getNumero());
        });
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
        resp.setAlmacenId(comp.getAlmacen() != null ? comp.getAlmacen().getId() : null);
        resp.setNotaPedidoId(comp.getNotaPedido() != null ? comp.getNotaPedido().getId() : null);
        resp.setEstado(comp.getEstado());
        resp.setSunatEstado(comp.getSunatEstado());
        resp.setSubtotal(comp.getSubtotal());
        resp.setIgv(comp.getIgv());
        resp.setTotal(comp.getTotal());
        resp.setAjusteMonto(nota != null ? nota.getAjusteMonto() : null);
        resp.setVendedorFuncionarioId(nota != null && nota.getVendedor() != null ? nota.getVendedor().getId() : null);
        if (nota != null && nota.getVendedor() != null) {
            String nombreVend = buildNombreCompleto(nota.getVendedor().getApellidoPaterno(), nota.getVendedor().getApellidoMaterno(), nota.getVendedor().getNombres());
            resp.setVendedorNombre(nombreVend);
        }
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
        resp.setVendedorFuncionarioId(comp.getVendedor() != null ? comp.getVendedor().getId() : null);
        if (comp.getVendedor() != null) {
            String nombre = buildNombreCompleto(comp.getVendedor().getApellidoPaterno(), comp.getVendedor().getApellidoMaterno(), comp.getVendedor().getNombres());
            resp.setVendedorNombre(nombre);
        }
        return resp;
    }
}
