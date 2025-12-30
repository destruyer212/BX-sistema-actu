package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.almacen.stock.StockEvent;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraComprobante;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraPrecio;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraComprobanteRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraPrecioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.personas.ProveedorRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.service.almacen.StockEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class MovimientoStockServiceImpl implements MovimientoStockService {

    private static final Logger log = LoggerFactory.getLogger(MovimientoStockServiceImpl.class);
    private final MovimientoStockRepository movimientoStockRepository;
    private final ProductoRepository productoRepository;
    private final AlmacenRepository almacenRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProveedorRepository proveedorRepository;
    private final MovimientoCompraRepository movimientoCompraRepository;
    private final MovimientoCompraPrecioRepository movimientoCompraPrecioRepository;
    private final MovimientoCompraComprobanteRepository movimientoCompraComprobanteRepository;
    private final OperacionCompraRepository operacionCompraRepository;
    private final StockEventPublisher stockEventPublisher;
    private final Environment environment;
    private static final Long TIPO_MOVIMIENTO_COMPRA = 1L;
    private static final Long TIPO_MOVIMIENTO_INVENTARIO = 4L;
    private static final int DEFAULT_DIAS_KARDEX = 30;

    public MovimientoStockServiceImpl(MovimientoStockRepository movimientoStockRepository,
            ProductoRepository productoRepository,
            AlmacenRepository almacenRepository,
            TipoMovimientoRepository tipoMovimientoRepository,
            StockAlmacenRepository stockAlmacenRepository,
            UsuarioRepository usuarioRepository,
            ProveedorRepository proveedorRepository,
            MovimientoCompraRepository movimientoCompraRepository,
            MovimientoCompraPrecioRepository movimientoCompraPrecioRepository,
            MovimientoCompraComprobanteRepository movimientoCompraComprobanteRepository,
            OperacionCompraRepository operacionCompraRepository,
            StockEventPublisher stockEventPublisher,
            Environment environment) {
        this.movimientoStockRepository = movimientoStockRepository;
        this.productoRepository = productoRepository;
        this.almacenRepository = almacenRepository;
        this.tipoMovimientoRepository = tipoMovimientoRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.usuarioRepository = usuarioRepository;
        this.proveedorRepository = proveedorRepository;
        this.movimientoCompraRepository = movimientoCompraRepository;
        this.movimientoCompraPrecioRepository = movimientoCompraPrecioRepository;
        this.movimientoCompraComprobanteRepository = movimientoCompraComprobanteRepository;
        this.operacionCompraRepository = operacionCompraRepository;
        this.stockEventPublisher = stockEventPublisher;
        this.environment = environment;
    }

    @Override
    @Transactional
    public KardexMovimientoResponse registrarMovimiento(MovimientoRequest request) {
        Producto producto = productoRepository.findById(request.getProductoId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        Almacen almacen = almacenRepository.findById(request.getAlmacenId())
                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
        TipoMovimiento tipo = tipoMovimientoRepository.findById(request.getTipoMovimientoId())
                .orElseThrow(() -> new IllegalArgumentException("Tipo de movimiento no encontrado"));

        String detalle = request.getDetalle() != null ? request.getDetalle() : request.getMotivo();
        int ajuste = calcularAjuste(tipo, request.getCantidad(), request.getSalida(), detalle);
        boolean esEntrada = ajuste >= 0;
        MovimientoStock mov = new MovimientoStock();
        mov.setProducto(producto);
        mov.setAlmacen(almacen);
        mov.setCantidad(request.getCantidad());
        mov.setTipoMovimiento(tipo);
        mov.setMotivo(request.getMotivo());
        mov.setDetalle(detalle);
        mov.setDireccion(esEntrada ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
        mov.setStockAnterior(0);
        mov.setStockAcumulado(0);
        mov.setFechaMovimiento(LocalDateTime.now());
        Usuario creador = obtenerUsuarioActual();
        if (creador == null || creador.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado para el movimiento");
        }
        mov.setCreadoPor(crearReferenciaUsuario(creador.getId()));
        asignarEstadoInicial(mov, creador, tipo);
        Proveedor proveedor = null;
        OperacionCompra operacionCompra = null;
        if (esMovimientoCompra(tipo) && esEntrada) {
            proveedor = resolverProveedor(request.getProveedorId());
            operacionCompra = resolverOperacionCompra(request.getOperacionCompraId(),
                    origenCompraDesdeTipo(tipo), proveedor, creador, detalle);
            mov.setOperacionCompra(operacionCompra);
        }
        MovimientoStock guardado = movimientoStockRepository.save(mov);

        if (esMovimientoCompra(tipo) && esEntrada) {
            registrarCompra(guardado, request, creador, proveedor, operacionCompra);
        }

        if (request.getFotoProducto() != null && !request.getFotoProducto().isBlank()) {
            Producto toUpdate = guardado.getProducto();
            toUpdate.setFoto(request.getFotoProducto().trim());
            productoRepository.save(toUpdate);
        }

        boolean aplicoStock = false;
        if (EstadoMovimiento.APROBADO.equals(guardado.getEstado())) {
            aplicarStockParaMovimiento(guardado);
            guardado = movimientoStockRepository.save(guardado);
            publicarEventoStock(guardado);
            aplicoStock = true;
        }

        if (isDevLogging()) {
            Long productoId = guardado.getProducto() != null ? guardado.getProducto().getId() : null;
            Long almacenId = guardado.getAlmacen() != null ? guardado.getAlmacen().getId() : null;
            String tipoNombre = guardado.getTipoMovimiento() != null ? guardado.getTipoMovimiento().getNombre() : null;
            Long tipoId = guardado.getTipoMovimiento() != null ? guardado.getTipoMovimiento().getId() : null;
            log.info("[DEV] Movimiento stock movId={} prodId={} almacenId={} cantidad={} tipo={}({}) estado={} aplicoStock={}",
                    guardado.getId(),
                    productoId,
                    almacenId,
                    guardado.getCantidad(),
                    tipoNombre,
                    tipoId,
                    guardado.getEstado(),
                    aplicoStock);
        }

        return mapearMovimientoDetallado(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<KardexMovimientoResponse> listar(String texto, Long almacenId, LocalDate fechaInicio,
            LocalDate fechaFin, List<Long> tipoMovimientoIds, EstadoMovimiento estado, Pageable pageable) {
        long start = System.nanoTime();
        LocalDate inicio = fechaInicio;
        LocalDate fin = fechaFin;
        boolean sinFiltros = (texto == null || texto.isBlank())
                && almacenId == null
                && inicio == null
                && fin == null
                && estado == null
                && (tipoMovimientoIds == null || tipoMovimientoIds.isEmpty());
        if (sinFiltros) {
            LocalDate hoy = LocalDate.now();
            inicio = hoy.minusDays(DEFAULT_DIAS_KARDEX);
            fin = hoy;
        }
        if (inicio != null && fin != null && fin.isBefore(inicio)) {
            LocalDate tmp = inicio;
            inicio = fin;
            fin = tmp;
        }

        Specification<MovimientoStock> spec = Specification.where(null);

        if (texto != null && !texto.isBlank()) {
            String buscado = texto.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                var producto = root.join("producto");
                return cb.or(
                        cb.like(cb.lower(producto.get("nombre")), "%" + buscado + "%"),
                        cb.like(cb.lower(producto.get("codigoInventario")), "%" + buscado + "%"));
            });
        }

        if (almacenId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("almacen").get("id"), almacenId));
        }

        if (estado != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("estado"), estado));
        }

        if (tipoMovimientoIds != null && !tipoMovimientoIds.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("tipoMovimiento").get("id").in(tipoMovimientoIds));
        }

        if (inicio != null) {
            LocalDateTime desde = inicio.atStartOfDay();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaMovimiento"), desde));
        }

        if (fin != null) {
            LocalDateTime hasta = fin.atTime(23, 59, 59);
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaMovimiento"), hasta));
        }

        Page<MovimientoStock> movimientos = movimientoStockRepository.findAll(spec,
                pageable == null
                        ? org.springframework.data.domain.PageRequest.of(0, 50,
                            Sort.by(Sort.Direction.DESC, "fechaMovimiento", "id"))
                        : pageable);

        if (isDevLogging()) {
            long queryMs = (System.nanoTime() - start) / 1_000_000;
            log.info("[KARDEX] step=query_ms={} rows={}", queryMs, movimientos.getNumberOfElements());
        }

        Page<KardexMovimientoResponse> mapped = movimientos.map(this::mapearMovimientoListado);
        if (isDevLogging()) {
            long totalMs = (System.nanoTime() - start) / 1_000_000;
            log.info("[KARDEX] step=total_ms={} page={} size={} total={}", totalMs,
                    mapped.getNumber(), mapped.getSize(), mapped.getTotalElements());
        }
        return mapped;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> listarComprobantes(Long movimientoId) {
        if (movimientoId == null) {
            throw new IllegalArgumentException("Movimiento inválido");
        }
        movimientoStockRepository.findById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado"));
        return movimientoCompraComprobanteRepository.findByMovimientoStockId(movimientoId)
                .stream()
                .map(MovimientoCompraComprobante::getArchivo)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KardexMovimientoResponse aprobarMovimiento(Long movimientoId, String motivoAprobacion) {
        MovimientoStock mov = movimientoStockRepository.findById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado"));
        if (!EstadoMovimiento.PENDIENTE.equals(mov.getEstado())) {
            throw new IllegalStateException("Solo se pueden aprobar movimientos pendientes");
        }
        Usuario aprobador = obtenerUsuarioActual();
        if (aprobador == null || aprobador.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado para aprobar el movimiento");
        }
        if (mov.getTipoMovimiento() != null && TIPO_MOVIMIENTO_INVENTARIO.equals(mov.getTipoMovimiento().getId())) {
            Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
            Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
            log.info("[INV4_APROBAR] movId={} prodId={} almacenId={} stockPrev={} stockNuevo={}",
                    mov.getId(), prodId, almId, mov.getStockAnterior(), mov.getStockAcumulado());
        }
        aplicarStockParaMovimiento(mov);
        if (esMovimientoCompra(mov.getTipoMovimiento())
                && DireccionMovimiento.ENTRADA.equals(mov.getDireccion())
                && mov.getCantidad() != null
                && mov.getCantidad() > 0) {
            OperacionCompra operacion = mov.getOperacionCompra();
            if (operacion == null) {
                String obs = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
                operacion = resolverOperacionCompra(null, origenCompraDesdeTipo(mov.getTipoMovimiento()),
                        null, aprobador, obs);
                mov.setOperacionCompra(operacion);
            }
            asegurarCompraPendiente(mov, aprobador);
        }
        mov.setEstado(EstadoMovimiento.APROBADO);
        mov.setFechaAprobacion(LocalDateTime.now());
        mov.setMotivoAprobacion(motivoAprobacion != null ? motivoAprobacion.trim() : null);
        mov.setAprobadoPor(crearReferenciaUsuario(aprobador.getId()));
        MovimientoStock guardado = movimientoStockRepository.save(mov);
        publicarEventoStock(guardado);
        return mapearMovimientoDetallado(guardado);
    }

    @Override
    @Transactional
    public KardexMovimientoResponse cancelarMovimiento(Long movimientoId, String motivoCancelacion) {
        MovimientoStock mov = movimientoStockRepository.findById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado"));
        if (!EstadoMovimiento.PENDIENTE.equals(mov.getEstado())) {
            throw new IllegalStateException("Solo se pueden cancelar movimientos pendientes");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado para cancelar el movimiento");
        }
        mov.setEstado(EstadoMovimiento.CANCELADO);
        mov.setFechaCancelacion(LocalDateTime.now());
        mov.setMotivoCancelacion(motivoCancelacion != null ? motivoCancelacion.trim() : null);
        mov.setCanceladoPor(crearReferenciaUsuario(usuario.getId()));
        MovimientoStock guardado = movimientoStockRepository.save(mov);
        publicarEventoStock(guardado);
        return mapearMovimientoDetallado(guardado);
    }

    private Usuario crearReferenciaUsuario(Long id) {
        if (id == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private void aplicarStockParaMovimiento(MovimientoStock mov) {
        if (mov == null || mov.getProducto() == null || mov.getAlmacen() == null) {
            throw new IllegalArgumentException("Movimiento inválido para actualizar stock");
        }
        StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(
                        mov.getProducto().getId(), mov.getAlmacen().getId())
                .orElseGet(() -> {
                    StockAlmacen s = new StockAlmacen();
                    s.setProducto(mov.getProducto());
                    s.setAlmacen(mov.getAlmacen());
                    s.setStock(0);
                    return s;
                });
        int stockAnterior = stock.getStock() == null ? 0 : stock.getStock();
        if (esInventarioPendiente(mov) && mov.getStockAcumulado() != null) {
            int stockObjetivo = mov.getStockAcumulado();
            int delta = stockObjetivo - stockAnterior;
            if (stockObjetivo < 0) {
                throw new IllegalArgumentException("Stock insuficiente");
            }
            mov.setStockAnterior(stockAnterior);
            mov.setStockAcumulado(stockObjetivo);
            mov.setCantidad(Math.abs(delta));
            mov.setDireccion(delta >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
            stock.setStock(stockObjetivo);
            stockAlmacenRepository.save(stock);
            return;
        }
        String detalle = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
        Boolean salidaFlag = mov.getDireccion() != null
                ? mov.getDireccion() == DireccionMovimiento.SALIDA
                : null;
        int ajuste = calcularAjuste(mov.getTipoMovimiento(), mov.getCantidad(), salidaFlag, detalle);
        int nuevoStock = stockAnterior + ajuste;
        if (nuevoStock < 0) {
            throw new IllegalArgumentException("Stock insuficiente");
        }
        stock.setStock(nuevoStock);
        stockAlmacenRepository.save(stock);
        mov.setStockAnterior(stockAnterior);
        mov.setStockAcumulado(nuevoStock);
    }

    private boolean esInventarioPendiente(MovimientoStock mov) {
        if (mov == null || mov.getTipoMovimiento() == null || mov.getTipoMovimiento().getId() == null) {
            return false;
        }
        if (!TIPO_MOVIMIENTO_INVENTARIO.equals(mov.getTipoMovimiento().getId())) {
            return false;
        }
        String detalle = mov.getDetalle();
        if (detalle == null) {
            return false;
        }
        return detalle.trim().equalsIgnoreCase("Inventario pendiente");
    }

    private KardexMovimientoResponse mapearMovimientoDetallado(MovimientoStock movimiento) {
        if (movimiento == null) {
            return null;
        }
        Integer stockActual = obtenerStockActual(movimiento);
        List<String> comprobantes = obtenerComprobantesArchivos(movimiento.getId());
        MovimientoCompra compra = movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId())
                .orElse(null);
        return mapearKardexResponse(movimiento, stockActual, comprobantes, compra);
    }

    private KardexMovimientoResponse mapearMovimientoListado(MovimientoStock mov) {
        if (mov == null) {
            return null;
        }
        String detalle = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
        boolean entrada = mov.getDireccion() != null
                ? mov.getDireccion() == DireccionMovimiento.ENTRADA
                : !esSalida(mov.getTipoMovimiento(), detalle);
        KardexMovimientoResponse dto = new KardexMovimientoResponse();
        dto.setId(mov.getId());
        dto.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
        dto.setCodigoInventario(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
        dto.setProductoCodigoInventario(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
        dto.setProducto(mov.getProducto() != null ? mov.getProducto().getNombre() : null);
        dto.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
        dto.setAlmacen(mov.getAlmacen() != null ? mov.getAlmacen().getNombre() : null);
        dto.setTipoMovimiento(mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getNombre() : null);
        dto.setTipoMovimientoId(mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getId() : null);
        dto.setEntrada(entrada);
        dto.setCantidad(mov.getCantidad());
        dto.setMotivo(mov.getMotivo());
        dto.setDetalle(mov.getDetalle());
        dto.setDireccion(mov.getDireccion() != null ? mov.getDireccion().name().toLowerCase(Locale.ROOT)
                : (entrada ? "entrada" : "salida"));
        dto.setDocumentoTipo(mov.getDocumentoTipo());
        dto.setFechaMovimiento(mov.getFechaMovimiento());
        dto.setStockAnterior(mov.getStockAnterior());
        dto.setStockResultante(mov.getStockAcumulado());
        dto.setEstado(mov.getEstado() != null ? mov.getEstado().name() : null);
        dto.setCreadoPor(mov.getCreadoPor() != null ? mov.getCreadoPor().getUsuario() : null);
        dto.setCreadoPorNombre(mov.getCreadoPor() != null ? mov.getCreadoPor().getUsuario() : null);
        dto.setAprobadoPor(mov.getAprobadoPor() != null ? mov.getAprobadoPor().getUsuario() : null);
        dto.setAprobadoPorNombre(mov.getAprobadoPor() != null ? mov.getAprobadoPor().getUsuario() : null);
        dto.setCanceladoPor(mov.getCanceladoPor() != null ? mov.getCanceladoPor().getUsuario() : null);
        return dto;
    }

    private Integer obtenerStockActual(MovimientoStock mov) {
        if (mov == null || mov.getProducto() == null || mov.getAlmacen() == null) {
            return null;
        }
        return stockAlmacenRepository.findByProductoIdAndAlmacenId(mov.getProducto().getId(), mov.getAlmacen().getId())
                .map(StockAlmacen::getStock)
                .orElse(null);
    }

    private List<String> obtenerComprobantesArchivos(Long movimientoId) {
        if (movimientoId == null) return List.of();
        return movimientoCompraComprobanteRepository.findByMovimientoStockId(movimientoId)
                .stream()
                .map(MovimientoCompraComprobante::getArchivo)
                .collect(Collectors.toList());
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

    private void asignarEstadoInicial(MovimientoStock mov, Usuario creador, TipoMovimiento tipo) {
        boolean autoAprobar = creador.puedeAprobarMovimientosStock()
                && esTipoMovimientoAutoAprobable(tipo);
        EstadoMovimiento estado = autoAprobar ? EstadoMovimiento.APROBADO : EstadoMovimiento.PENDIENTE;
        mov.setEstado(estado);
        if (estado == EstadoMovimiento.APROBADO) {
            mov.setAprobadoPor(crearReferenciaUsuario(creador.getId()));
            mov.setFechaAprobacion(LocalDateTime.now());
            mov.setMotivoAprobacion("Aprobado automáticamente");
        }
    }

    private boolean esTipoMovimientoAutoAprobable(TipoMovimiento tipo) {
        if (tipo == null) {
            return false;
        }
        if (tipo.getId() != null && tipo.getId().equals(TIPO_MOVIMIENTO_COMPRA)) {
            return true;
        }
        if (tipo.getNombre() == null) {
            return false;
        }
        String nombre = tipo.getNombre().trim().toUpperCase(Locale.ROOT);
        return nombre.equals("COMPRA")
                || nombre.equals("ENTRADA")
                || nombre.equals("AJUSTE")
                || nombre.equals("TRASLADO")
                || nombre.equals("INVENTARIO");
    }


    private int calcularAjuste(TipoMovimiento tipo, Integer cantidad, Boolean salidaFlag, String detalle) {
        boolean resta = salidaFlag != null ? salidaFlag : esSalida(tipo, detalle);
        int q = cantidad == null ? 0 : cantidad;
        return resta ? -q : q;
    }

    private void publicarEventoStock(MovimientoStock mov) {
        if (mov == null || stockEventPublisher == null) return;
        Long productoId = mov.getProducto() != null ? mov.getProducto().getId() : null;
        Long almacenId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
        StockEvent event = new StockEvent("stock-updated",
                productoId != null ? List.of(productoId) : List.of(),
                almacenId != null ? List.of(almacenId) : List.of(),
                mov.getId());
        stockEventPublisher.publish(event);
    }

    private Proveedor resolverProveedor(Long proveedorId) {
        if (proveedorId == null) {
            return null;
        }
        return proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado"));
    }

    private OperacionCompra resolverOperacionCompra(Long operacionCompraId, OperacionCompraOrigen origen,
            Proveedor proveedor, Usuario usuario, String observacion) {
        if (operacionCompraId != null) {
            OperacionCompra existente = operacionCompraRepository.findById(operacionCompraId)
                    .orElseThrow(() -> new IllegalArgumentException("Operación de compra no encontrada"));
            if (proveedor != null && existente.getProveedor() == null) {
                existente.setProveedor(proveedor);
                operacionCompraRepository.save(existente);
            }
            return existente;
        }
        OperacionCompra operacion = new OperacionCompra();
        operacion.setOrigen(origen);
        operacion.setProveedor(proveedor);
        operacion.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
        if (observacion != null && !observacion.isBlank()) {
            operacion.setObservacion(observacion.trim());
        }
        return operacionCompraRepository.save(operacion);
    }

    private boolean esMovimientoCompra(TipoMovimiento tipo) {
        if (tipo == null || tipo.getId() == null) {
            return false;
        }
        return TIPO_MOVIMIENTO_COMPRA.equals(tipo.getId())
                || TIPO_MOVIMIENTO_INVENTARIO.equals(tipo.getId());
    }

    private OperacionCompraOrigen origenCompraDesdeTipo(TipoMovimiento tipo) {
        if (tipo != null && TIPO_MOVIMIENTO_INVENTARIO.equals(tipo.getId())) {
            return OperacionCompraOrigen.INVENTARIO;
        }
        return OperacionCompraOrigen.COMPRA_DIRECTA;
    }

    private void registrarCompra(MovimientoStock movimiento, MovimientoRequest request, Usuario usuario,
            Proveedor proveedor, OperacionCompra operacionCompra) {
        MovimientoCompra compra = movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId())
                .orElse(null);
        if (compra == null) {
            compra = new MovimientoCompra();
            compra.setMovimientoStock(movimiento);
            compra.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
        }
        compra.setProveedor(proveedor);
        compra.setCostoUnitario(request.getCostoUnitario());
        movimientoCompraRepository.save(compra);

        Producto producto = movimiento.getProducto();
        BigDecimal nuevoCosto = request.getCostoUnitario();
        if (producto != null && proveedor != null && nuevoCosto != null) {
            MovimientoCompraPrecio precio = new MovimientoCompraPrecio();
            precio.setMovimientoStock(movimiento);
            precio.setProducto(producto);
            precio.setProveedor(proveedor);
            precio.setPrecio(nuevoCosto);
            precio.setRegistradoPor(crearReferenciaUsuario(usuario.getId()));
            String observacion = request.getDetalle();
            if (observacion == null || observacion.isBlank()) {
                observacion = "Registrado por ingreso de stock";
            }
            precio.setObservacion(observacion);
            movimientoCompraPrecioRepository.save(precio);
        }

        List<String> comprobantes = request.getComprobantes();
        if (isDevLogging()) {
            int count = comprobantes != null ? comprobantes.size() : 0;
            List<String> resumen = resumirComprobantes(comprobantes);
            log.info("[DEV] Compra comprobantes movId={} count={} files={}",
                    movimiento.getId(), count, resumen);
        }
        if (comprobantes != null) {
            for (String archivo : comprobantes) {
                if (archivo == null || archivo.trim().isEmpty()) {
                    continue;
                }
                MovimientoCompraComprobante comprobante = new MovimientoCompraComprobante();
                comprobante.setMovimientoStock(movimiento);
                comprobante.setOperacionCompra(operacionCompra);
                comprobante.setArchivo(archivo.trim());
                comprobante.setSubidoPor(crearReferenciaUsuario(usuario.getId()));
                movimientoCompraComprobanteRepository.save(comprobante);
            }
        }
    }

    private void asegurarCompraPendiente(MovimientoStock movimiento, Usuario usuario) {
        MovimientoCompra compra = movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId())
                .orElse(null);
        if (compra == null) {
            compra = new MovimientoCompra();
            compra.setMovimientoStock(movimiento);
            compra.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
            movimientoCompraRepository.save(compra);
        }
    }

    private boolean isDevLogging() {
        if (environment == null) {
            return false;
        }
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> "dev".equalsIgnoreCase(p) || "local".equalsIgnoreCase(p));
    }

    private List<String> resumirComprobantes(List<String> comprobantes) {
        if (comprobantes == null || comprobantes.isEmpty()) {
            return List.of();
        }
        return comprobantes.stream()
                .filter(item -> item != null && !item.trim().isEmpty())
                .map(item -> recortarTexto(item.trim(), 60))
                .limit(5)
                .collect(Collectors.toList());
    }

    private String recortarTexto(String texto, int max) {
        if (texto == null) {
            return "";
        }
        if (max < 4 || texto.length() <= max) {
            return texto;
        }
        return texto.substring(0, max - 3) + "...";
    }

    private KardexMovimientoResponse mapearKardexResponse(MovimientoStock mov, Integer stock,
            List<String> comprobantes, MovimientoCompra compra) {
        String detalle = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
        boolean entrada = mov.getDireccion() != null
                ? mov.getDireccion() == DireccionMovimiento.ENTRADA
                : !esSalida(mov.getTipoMovimiento(), detalle);
        KardexMovimientoResponse dto = new KardexMovimientoResponse();
        dto.setId(mov.getId());
        dto.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
        dto.setCodigoInventario(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
        dto.setProductoCodigoInventario(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
        dto.setProducto(mov.getProducto() != null ? mov.getProducto().getNombre() : null);
        dto.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
        dto.setAlmacen(mov.getAlmacen() != null ? mov.getAlmacen().getNombre() : null);
        dto.setTipoMovimiento(mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getNombre() : null);
        dto.setTipoMovimientoId(mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getId() : null);
        dto.setEntrada(entrada);
        dto.setCantidad(mov.getCantidad());
        dto.setMotivo(mov.getMotivo());
        dto.setDetalle(mov.getDetalle());
        dto.setDireccion(mov.getDireccion() != null ? mov.getDireccion().name().toLowerCase(Locale.ROOT)
                : (entrada ? "entrada" : "salida"));
        dto.setDocumentoTipo(mov.getDocumentoTipo());
        dto.setFechaMovimiento(mov.getFechaMovimiento());
        dto.setStockAnterior(mov.getStockAnterior());
        dto.setEstado(mov.getEstado() != null ? mov.getEstado().name() : null);
        dto.setCreadoPor(mov.getCreadoPor() != null ? mov.getCreadoPor().getUsuario() : null);
        dto.setCreadoPorNombre(mov.getCreadoPor() != null ? mov.getCreadoPor().getUsuario() : null);
        dto.setAprobadoPor(mov.getAprobadoPor() != null ? mov.getAprobadoPor().getUsuario() : null);
        dto.setAprobadoPorNombre(mov.getAprobadoPor() != null ? mov.getAprobadoPor().getUsuario() : null);
        dto.setCanceladoPor(mov.getCanceladoPor() != null ? mov.getCanceladoPor().getUsuario() : null);
        dto.setFechaAprobacion(mov.getFechaAprobacion());
        dto.setFechaCancelacion(mov.getFechaCancelacion());
        dto.setMotivoAprobacion(mov.getMotivoAprobacion());
        dto.setMotivoCancelacion(mov.getMotivoCancelacion());
        dto.setStockResultante(mov.getStockAcumulado() != null ? mov.getStockAcumulado() : stock);
        dto.setComprobantes(comprobantes);
        if (compra != null) {
            dto.setProveedorId(compra.getProveedor() != null ? compra.getProveedor().getId() : null);
            dto.setProveedorNombre(compra.getProveedor() != null ? compra.getProveedor().getNombre() : null);
            dto.setCostoUnitario(compra.getCostoUnitario());
        }
        return dto;
    }

    private boolean esSalida(TipoMovimiento tipo, String detalle) {
        String nombre = tipo != null && tipo.getNombre() != null ? tipo.getNombre().toLowerCase(Locale.ROOT) : "";
        boolean salidaBasica = nombre.contains("salida") || nombre.contains("venta") || nombre.contains("egreso");
        if (nombre.contains("traslado")) {
            String det = detalle != null ? detalle.toLowerCase(Locale.ROOT) : "";
            if (det.contains("destino") || det.contains("entrada") || det.contains("recibe")) {
                return false;
            }
            if (det.contains("origen") || det.contains("salida") || det.contains("envia")) {
                return true;
            }
        }
        return salidaBasica;
    }
}
