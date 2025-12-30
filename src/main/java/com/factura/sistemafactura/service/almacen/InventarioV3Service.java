package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioAlmacenItemResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionRechazoItemResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionResultado;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobadoItemResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizAlmacenResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizCeldaResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarErrorResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarItemRequest;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizItemRequest;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizItemResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizMetadataResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardarResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardarErrorResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardadoItemResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteItemRequest;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteMetadataResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteMovimientoResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteProductoResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteRequest;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteStockResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteViewResponse;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class InventarioV3Service {

    private static final Logger log = LoggerFactory.getLogger(InventarioV3Service.class);
    private static final Long TIPO_MOVIMIENTO_INVENTARIADO = 4L;

    private final ProductoRepository productoRepository;
    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final MovimientoCompraRepository movimientoCompraRepository;
    private final OperacionCompraRepository operacionCompraRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoStockService movimientoStockService;

    @Value("${inventario.aprobacion.diasHabiles:3}")
    private int diasHabilesVentana;

    public InventarioV3Service(ProductoRepository productoRepository,
            AlmacenRepository almacenRepository,
            StockAlmacenRepository stockAlmacenRepository,
            MovimientoStockRepository movimientoStockRepository,
            MovimientoCompraRepository movimientoCompraRepository,
            OperacionCompraRepository operacionCompraRepository,
            TipoMovimientoRepository tipoMovimientoRepository,
            UsuarioRepository usuarioRepository,
            MovimientoStockService movimientoStockService) {
        this.productoRepository = productoRepository;
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.movimientoStockRepository = movimientoStockRepository;
        this.movimientoCompraRepository = movimientoCompraRepository;
        this.operacionCompraRepository = operacionCompraRepository;
        this.tipoMovimientoRepository = tipoMovimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientoStockService = movimientoStockService;
    }

    @Transactional(readOnly = true)
    public InventarioPendienteViewResponse listarPendiente(Long almacenId) {
        List<Almacen> almacenes = cargarAlmacenesActivos(almacenId);
        List<Producto> productos = productoRepository.findAll();
        List<Long> productoIds = productos.stream().map(Producto::getId).collect(Collectors.toList());
        List<Long> almacenIds = almacenes.stream().map(Almacen::getId).collect(Collectors.toList());

        Map<Long, Map<Long, Integer>> stockMap = new HashMap<>();
        if (!productoIds.isEmpty() && !almacenIds.isEmpty()) {
            List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(productoIds, almacenIds);
            for (StockAlmacen stock : stocks) {
                Long productoId = stock.getProducto() != null ? stock.getProducto().getId() : null;
                Long almId = stock.getAlmacen() != null ? stock.getAlmacen().getId() : null;
                if (productoId == null || almId == null) {
                    continue;
                }
                int valor = stock.getStock() == null ? 0 : stock.getStock();
                stockMap.computeIfAbsent(productoId, key -> new HashMap<>()).put(almId, valor);
            }
        }

        List<InventarioPendienteProductoResponse> productosResponse = new ArrayList<>();
        for (Producto producto : productos) {
            InventarioPendienteProductoResponse item = new InventarioPendienteProductoResponse();
            item.setProductoId(producto.getId());
            item.setCodigo(producto.getCodigoInventario());
            item.setNombre(producto.getNombre());
            List<InventarioPendienteStockResponse> stocks = new ArrayList<>();
            for (Almacen almacen : almacenes) {
                int valor = stockMap.getOrDefault(producto.getId(), Map.of())
                        .getOrDefault(almacen.getId(), 0);
                stocks.add(new InventarioPendienteStockResponse(almacen.getId(), valor));
            }
            item.setStocks(stocks);
            productosResponse.add(item);
        }

        int pendientesFueraVentana = contarPendientesFueraVentana(LocalDate.now());

        InventarioPendienteMetadataResponse metadata = new InventarioPendienteMetadataResponse();
        metadata.setFechaServidor(LocalDateTime.now());
        metadata.setDiasHabilesVentana(diasHabilesVentana);
        metadata.setPendientesFueraVentana(pendientesFueraVentana);

        InventarioPendienteViewResponse response = new InventarioPendienteViewResponse();
        response.setAlmacenesActivos(almacenes.stream()
                .map(a -> new InventarioAlmacenItemResponse(a.getId(), a.getNombre()))
                .collect(Collectors.toList()));
        response.setProductos(productosResponse);
        response.setMetadata(metadata);
        return response;
    }

    @Transactional(readOnly = true)
    public InventarioMatrizResponse listarMatrizStock(String search) {
        List<Almacen> almacenes = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        List<Producto> productos = productoRepository.findAll();
        String filtro = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        if (!filtro.isBlank()) {
            productos = productos.stream()
                    .filter(p -> {
                        String codigo = p.getCodigoInventario() != null ? p.getCodigoInventario().toLowerCase(Locale.ROOT) : "";
                        String nombre = p.getNombre() != null ? p.getNombre().toLowerCase(Locale.ROOT) : "";
                        return codigo.contains(filtro) || nombre.contains(filtro);
                    })
                    .collect(Collectors.toList());
        }

        List<Long> almacenIds = almacenes.stream().map(Almacen::getId).collect(Collectors.toList());
        Set<Long> productosConPendiente = new HashSet<>();
        if (!almacenIds.isEmpty()) {
            List<Long> conPendiente = movimientoStockRepository
                    .findProductoIdsByTipoMovimientoIdAndEstadoAndAlmacenIdIn(
                            TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE, almacenIds);
            productosConPendiente.addAll(conPendiente);
        }

        List<Producto> visibles = productos.stream()
                .filter(p -> !productosConPendiente.contains(p.getId()))
                .collect(Collectors.toList());

        int hiddenCount = productos.size() - visibles.size();
        List<Long> hiddenProductos = productos.stream()
                .filter(p -> productosConPendiente.contains(p.getId()))
                .map(Producto::getId)
                .collect(Collectors.toList());

        List<Long> productoIds = visibles.stream().map(Producto::getId).collect(Collectors.toList());

        Map<String, Integer> stockMap = new HashMap<>();
        if (!productoIds.isEmpty() && !almacenIds.isEmpty()) {
            List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(productoIds, almacenIds);
            for (StockAlmacen stock : stocks) {
                Long productoId = stock.getProducto() != null ? stock.getProducto().getId() : null;
                Long almId = stock.getAlmacen() != null ? stock.getAlmacen().getId() : null;
                if (productoId == null || almId == null) {
                    continue;
                }
                int valor = stock.getStock() == null ? 0 : stock.getStock();
                stockMap.put(buildKey(productoId, almId), valor);
            }
        }

        Map<String, MovimientoStock> pendientesMap = new HashMap<>();
        if (!productoIds.isEmpty() && !almacenIds.isEmpty()) {
            List<MovimientoStock> pendientes = movimientoStockRepository
                    .findByTipoMovimientoIdAndEstadoAndProductoIdInAndAlmacenIdIn(
                            TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE, productoIds, almacenIds);
            pendientes.sort(Comparator.comparing(MovimientoStock::getFechaMovimiento,
                    Comparator.nullsLast(Comparator.naturalOrder())).reversed());
            for (MovimientoStock mov : pendientes) {
                Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
                Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
                if (prodId == null || almId == null) {
                    continue;
                }
                String key = buildKey(prodId, almId);
                pendientesMap.putIfAbsent(key, mov);
            }
        }

        int pendientesFueraVentana = contarPendientesFueraVentana(LocalDate.now());
        List<InventarioMatrizItemResponse> items = new ArrayList<>();
        LocalDateTime referencia = LocalDate.now().atTime(23, 59, 59);
        for (Producto producto : visibles) {
            InventarioMatrizItemResponse item = new InventarioMatrizItemResponse();
            item.setProductoId(producto.getId());
            item.setCodigo(producto.getCodigoInventario());
            item.setNombre(producto.getNombre());
            String foto = producto.getFoto();
            item.setFoto(foto);
            item.setTieneFoto(foto != null && !foto.isBlank());
            List<InventarioMatrizCeldaResponse> celdas = new ArrayList<>();
            for (Almacen almacen : almacenes) {
                InventarioMatrizCeldaResponse celda = new InventarioMatrizCeldaResponse();
                celda.setAlmacenId(almacen.getId());
                int stock = stockMap.getOrDefault(buildKey(producto.getId(), almacen.getId()), 0);
                celda.setStock(stock);

                MovimientoStock mov = pendientesMap.get(buildKey(producto.getId(), almacen.getId()));
                if (mov != null) {
                    celda.setEstado(mov.getEstado() != null ? mov.getEstado().name() : null);
                    celda.setNuevoStock(mov.getStockAcumulado());
                    boolean fueraVentana = esFueraVentana(mov, referencia);
                    celda.setFueraVentana(fueraVentana);
                }
                celdas.add(celda);
            }
            item.setCeldas(celdas);
            items.add(item);
        }

        InventarioMatrizMetadataResponse metadata = new InventarioMatrizMetadataResponse();
        metadata.setFechaServidor(LocalDateTime.now());
        metadata.setDiasHabilesVentana(diasHabilesVentana);
        metadata.setPendientesFueraVentana(pendientesFueraVentana);

        InventarioMatrizResponse response = new InventarioMatrizResponse();
        response.setAlmacenes(almacenes.stream()
                .map(a -> new InventarioMatrizAlmacenResponse(a.getId(), a.getNombre()))
                .collect(Collectors.toList()));
        response.setItems(items);
        response.setMetadata(metadata);
        response.setHiddenCount(hiddenCount);
        response.setHiddenProductos(hiddenProductos);
        return response;
    }

    @Transactional
    public InventarioPendienteGuardarResponse guardarPendientesMatriz(List<InventarioMatrizItemRequest> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("No hay items para registrar");
        }
        List<InventarioPendienteItemRequest> pendientes = new ArrayList<>();
        for (InventarioMatrizItemRequest item : items) {
            if (item == null) {
                continue;
            }
            if (Boolean.FALSE.equals(item.getConfirmar())) {
                continue;
            }
            InventarioPendienteItemRequest req = new InventarioPendienteItemRequest();
            req.setProductoId(item.getProductoId());
            req.setAlmacenId(item.getAlmacenId());
            req.setNuevoStock(item.getNuevoStock());
            pendientes.add(req);
        }
        if (pendientes.isEmpty()) {
            throw new IllegalArgumentException("No hay items confirmados para registrar");
        }
        InventarioPendienteRequest request = new InventarioPendienteRequest();
        request.setItems(pendientes);
        return guardarPendiente(request);
    }

    @Transactional
    public InventarioMatrizConfirmarResponse confirmarInventarioMatriz(
            List<InventarioMatrizConfirmarItemRequest> items, boolean dryRun) {
        int totalItems = items == null ? 0 : items.size();
        long start = System.nanoTime();
        log.info("[INV_V3_CONFIRMAR] paso=inicio dryRun={} items={}", dryRun, totalItems);

        InventarioMatrizConfirmarResponse response = new InventarioMatrizConfirmarResponse();
        response.setTotalItems(totalItems);
        response.setDryRun(dryRun);

        if (items == null || items.isEmpty()) {
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(0);
            response.setDetalleErrores(List.of());
            response.setMensaje("No hay items para confirmar");
            return response;
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        List<InventarioMatrizConfirmarErrorResponse> errores = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        Set<Long> productoIds = new HashSet<>();
        Set<Long> almacenIds = new HashSet<>();

        for (InventarioMatrizConfirmarItemRequest item : items) {
            if (item == null) {
                errores.add(buildConfirmarError(null, null, "Item invalido"));
                continue;
            }
            Long productoId = item.getProductoId();
            Long almacenId = item.getAlmacenId();
            if (productoId == null || almacenId == null) {
                errores.add(buildConfirmarError(productoId, almacenId, "Producto o almacen invalido"));
                continue;
            }
            String key = buildKey(productoId, almacenId);
            if (keys.contains(key)) {
                errores.add(buildConfirmarError(productoId, almacenId, "Item duplicado en payload"));
                continue;
            }
            keys.add(key);
            Integer nuevoStock = item.getNuevoStock();
            if (nuevoStock == null || nuevoStock < 0) {
                errores.add(buildConfirmarError(productoId, almacenId, "Stock invalido"));
                continue;
            }
            productoIds.add(productoId);
            almacenIds.add(almacenId);
        }

        Map<Long, Producto> productos = productoIds.isEmpty()
                ? new HashMap<>()
                : productoRepository.findAllById(productoIds).stream()
                        .collect(Collectors.toMap(Producto::getId, p -> p));
        Map<Long, Almacen> almacenes = almacenIds.isEmpty()
                ? new HashMap<>()
                : almacenRepository.findAllById(almacenIds).stream()
                        .collect(Collectors.toMap(Almacen::getId, a -> a));

        for (InventarioMatrizConfirmarItemRequest item : items) {
            if (item == null) {
                continue;
            }
            Long productoId = item.getProductoId();
            Long almacenId = item.getAlmacenId();
            if (productoId == null || almacenId == null) {
                continue;
            }
            Producto producto = productos.get(productoId);
            if (producto == null) {
                errores.add(buildConfirmarError(productoId, almacenId, "Producto no encontrado"));
                continue;
            }
            if (producto.getEstado() != null && producto.getEstado() != EstadoRegistro.ACTIVO) {
                errores.add(buildConfirmarError(productoId, almacenId, "Producto inactivo"));
            }
            Almacen almacen = almacenes.get(almacenId);
            if (almacen == null) {
                errores.add(buildConfirmarError(productoId, almacenId, "Almacen no encontrado"));
                continue;
            }
            if (!almacen.isActivo()) {
                errores.add(buildConfirmarError(productoId, almacenId, "Almacen inactivo"));
            }
        }

        long validMs = (System.nanoTime() - start) / 1_000_000;
        log.info("[INV_V3_CONFIRMAR] paso=validar dryRun={} items={} errores={} ms={}",
                dryRun, totalItems, errores.size(), validMs);

        if (!errores.isEmpty()) {
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(errores.size());
            response.setDetalleErrores(errores);
            response.setMensaje("Se detectaron errores");
            return response;
        }

        if (dryRun) {
            int sinCambio = contarSinCambio(items, productoIds, almacenIds);
            response.setAprobados(totalItems);
            response.setSinCambio(sinCambio);
            response.setErrores(0);
            response.setDetalleErrores(List.of());
            response.setMensaje("Validacion OK");
            return response;
        }

        TipoMovimiento tipoMovimiento = tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO)
                .orElseThrow(() -> new IllegalStateException("Tipo movimiento INVENTARIADO (id=4) no encontrado"));

        List<InventarioMatrizConfirmarItemRequest> ordenados = new ArrayList<>(items);
        ordenados.sort(Comparator
                .comparing((InventarioMatrizConfirmarItemRequest item) -> item.getProductoId() != null
                        ? item.getProductoId()
                        : Long.MAX_VALUE)
                .thenComparing(item -> item.getAlmacenId() != null ? item.getAlmacenId() : Long.MAX_VALUE));

        int sinCambio = 0;
        LocalDateTime ahora = LocalDateTime.now();
        long applyStart = System.nanoTime();
        try {
            Map<Long, List<InventarioMatrizConfirmarItemRequest>> itemsPorProducto = ordenados.stream()
                    .filter(item -> item != null && item.getProductoId() != null)
                    .collect(Collectors.groupingBy(InventarioMatrizConfirmarItemRequest::getProductoId,
                            java.util.LinkedHashMap::new, Collectors.toList()));

            for (List<InventarioMatrizConfirmarItemRequest> grupo : itemsPorProducto.values()) {
                OperacionCompra operacionCompra = null;
                boolean tieneCambio = false;
                List<MovimientoStock> movimientos = new ArrayList<>();
                List<Integer> deltas = new ArrayList<>();

                for (InventarioMatrizConfirmarItemRequest item : grupo) {
                    Long productoId = item.getProductoId();
                    Long almacenId = item.getAlmacenId();
                    if (productoId == null || almacenId == null) {
                        continue;
                    }
                    Producto producto = productos.get(productoId);
                    Almacen almacen = almacenes.get(almacenId);
                    if (producto == null || almacen == null) {
                        throw new IllegalStateException("Producto o almacen no encontrado durante aplicacion");
                    }
                    StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(productoId, almacenId)
                            .orElseGet(() -> {
                                StockAlmacen nuevo = new StockAlmacen();
                                nuevo.setProducto(producto);
                                nuevo.setAlmacen(almacen);
                                nuevo.setStock(0);
                                return nuevo;
                            });
                    int stockAnterior = stock.getStock() == null ? 0 : stock.getStock();
                    int nuevoStock = item.getNuevoStock() == null ? 0 : item.getNuevoStock();
                    int delta = nuevoStock - stockAnterior;
                    if (delta == 0) {
                        sinCambio += 1;
                    } else {
                        tieneCambio = true;
                    }
                    stock.setStock(nuevoStock);
                    stockAlmacenRepository.save(stock);

                    MovimientoStock mov = new MovimientoStock();
                    mov.setProducto(producto);
                    mov.setAlmacen(almacen);
                    mov.setTipoMovimiento(tipoMovimiento);
                    mov.setFechaMovimiento(ahora);
                    mov.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
                    mov.setMotivo("INVENTARIADO");
                    mov.setDetalle("Inventario V3 aprobado");
                    mov.setEstado(EstadoMovimiento.APROBADO);
                    mov.setFechaAprobacion(ahora);
                    mov.setMotivoAprobacion("Inventario V3 aprobado");
                    mov.setAprobadoPor(crearReferenciaUsuario(usuario.getId()));
                    mov.setStockAnterior(stockAnterior);
                    mov.setStockAcumulado(nuevoStock);
                    mov.setCantidad(Math.abs(delta));
                    mov.setDireccion(delta >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
                    movimientos.add(mov);
                    deltas.add(delta);
                }

                if (tieneCambio) {
                    operacionCompra = crearOperacionCompraInventario(usuario, "Inventario V3 aprobado");
                }

                for (int i = 0; i < movimientos.size(); i++) {
                    MovimientoStock mov = movimientos.get(i);
                    int delta = deltas.get(i);
                    if (operacionCompra != null && delta != 0) {
                        mov.setOperacionCompra(operacionCompra);
                    }
                    movimientoStockRepository.save(mov);
                    if (delta > 0) {
                        asegurarCompraPendiente(mov, usuario);
                    }
                }
            }
        } catch (Exception ex) {
            log.error("[INV_V3_CONFIRMAR] paso=aplicar_error dryRun={} items={}", dryRun, totalItems, ex);
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            }
            InventarioMatrizConfirmarErrorResponse error = buildConfirmarError(null, null,
                    "Error al aprobar inventario");
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(1);
            response.setDetalleErrores(List.of(error));
            response.setMensaje("Error al aprobar inventario");
            return response;
        }

        long applyMs = (System.nanoTime() - applyStart) / 1_000_000;
        log.info("[INV_V3_CONFIRMAR] paso=aplicar dryRun={} items={} ms={}", dryRun, totalItems, applyMs);

        response.setAprobados(totalItems);
        response.setSinCambio(sinCambio);
        response.setErrores(0);
        response.setDetalleErrores(List.of());
        response.setMensaje("Inventario aprobado");
        return response;
    }

    @Transactional
    public InventarioAprobacionResultado aprobarPendientesMatriz(List<InventarioMatrizItemRequest> items, LocalDate fechaReferencia) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("No hay items para aprobar");
        }
        Set<String> keys = new HashSet<>();
        for (InventarioMatrizItemRequest item : items) {
            if (item == null || !Boolean.TRUE.equals(item.getConfirmar())) {
                continue;
            }
            if (item.getProductoId() == null || item.getAlmacenId() == null) {
                continue;
            }
            keys.add(buildKey(item.getProductoId(), item.getAlmacenId()));
        }
        if (keys.isEmpty()) {
            throw new IllegalArgumentException("No hay items confirmados para aprobar");
        }

        List<Long> productoIds = items.stream()
                .map(InventarioMatrizItemRequest::getProductoId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<Long> almacenIds = items.stream()
                .map(InventarioMatrizItemRequest::getAlmacenId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        List<MovimientoStock> pendientes = movimientoStockRepository
                .findByTipoMovimientoIdAndEstadoAndProductoIdInAndAlmacenIdIn(
                        TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE, productoIds, almacenIds)
                .stream()
                .filter(mov -> {
                    Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
                    Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
                    return prodId != null && almId != null && keys.contains(buildKey(prodId, almId));
                })
                .collect(Collectors.toList());

        LocalDate fecha = fechaReferencia != null ? fechaReferencia : LocalDate.now();
        LocalDateTime referencia = fecha.atTime(23, 59, 59);
        List<InventarioAprobacionRechazoItemResponse> rechazados = new ArrayList<>();
        for (MovimientoStock mov : pendientes) {
            if (esFueraVentana(mov, referencia)) {
                InventarioAprobacionRechazoItemResponse rechazado = new InventarioAprobacionRechazoItemResponse();
                rechazado.setMovimientoId(mov.getId());
                rechazado.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
                rechazado.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
                rechazado.setFechaMovimiento(mov.getFechaMovimiento());
                rechazado.setFechaLimite(calcularFechaLimite(mov.getFechaMovimiento()));
                rechazado.setMotivo("Inventario fuera de ventana");
                rechazados.add(rechazado);
            }
        }

        InventarioAprobacionResultado resultado = new InventarioAprobacionResultado();
        if (!rechazados.isEmpty()) {
            resultado.setAprobados(List.of());
            resultado.setRechazados(rechazados);
            return resultado;
        }

        List<InventarioAprobadoItemResponse> aprobados = new ArrayList<>();
        for (MovimientoStock mov : pendientes) {
            KardexMovimientoResponse aprobado = movimientoStockService.aprobarMovimiento(mov.getId(),
                    "Aprobacion inventario lote");
            InventarioAprobadoItemResponse item = new InventarioAprobadoItemResponse();
            item.setMovimientoId(aprobado.getId());
            item.setProductoId(aprobado.getProductoId());
            item.setAlmacenId(aprobado.getAlmacenId());
            item.setStockAnterior(aprobado.getStockAnterior());
            item.setStockFinal(aprobado.getStockResultante());
            aprobados.add(item);
        }

        resultado.setAprobados(aprobados);
        resultado.setRechazados(List.of());
        return resultado;
    }

    @Transactional
    public InventarioPendienteGuardarResponse guardarPendiente(InventarioPendienteRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("No hay items para registrar");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        TipoMovimiento tipoMovimiento = tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO)
                .orElseThrow(() -> new IllegalStateException("Tipo movimiento INVENTARIADO (id=4) no encontrado"));

        LocalDateTime now = LocalDateTime.now();
        List<InventarioPendienteItemRequest> items = request.getItems();
        Set<Long> productoIds = new HashSet<>();
        Set<Long> almacenIds = new HashSet<>();
        for (InventarioPendienteItemRequest item : items) {
            if (item == null) {
                continue;
            }
            if (item.getProductoId() != null) {
                productoIds.add(item.getProductoId());
            }
            if (item.getAlmacenId() != null) {
                almacenIds.add(item.getAlmacenId());
            }
        }
        Map<String, MovimientoStock> pendientesExistentes = new HashMap<>();
        Set<String> pendientesDuplicados = new HashSet<>();
        if (!productoIds.isEmpty() && !almacenIds.isEmpty()) {
            List<MovimientoStock> pendientes = movimientoStockRepository
                    .findByTipoMovimientoIdAndEstadoAndProductoIdInAndAlmacenIdIn(
                            TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE,
                            new ArrayList<>(productoIds), new ArrayList<>(almacenIds));
            pendientes.sort(Comparator.comparing(MovimientoStock::getFechaMovimiento,
                    Comparator.nullsLast(Comparator.naturalOrder())).reversed());
            for (MovimientoStock mov : pendientes) {
                Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
                Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
                if (prodId == null || almId == null) {
                    continue;
                }
                String key = buildKey(prodId, almId);
                if (pendientesExistentes.containsKey(key)) {
                    pendientesDuplicados.add(key);
                } else {
                    pendientesExistentes.put(key, mov);
                }
            }
        }

        List<InventarioPendienteGuardarErrorResponse> errores = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        Map<Long, Producto> productos = productoIds.isEmpty()
                ? new HashMap<>()
                : productoRepository.findAllById(productoIds).stream()
                        .collect(Collectors.toMap(Producto::getId, p -> p));
        Map<Long, Almacen> almacenes = almacenIds.isEmpty()
                ? new HashMap<>()
                : almacenRepository.findAllById(almacenIds).stream()
                        .collect(Collectors.toMap(Almacen::getId, a -> a));

        for (InventarioPendienteItemRequest item : items) {
            if (item == null) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setMensaje("Item invalido");
                errores.add(error);
                continue;
            }
            if (item.getProductoId() == null || item.getAlmacenId() == null) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Producto o almacen invalido");
                errores.add(error);
                continue;
            }
            String key = buildKey(item.getProductoId(), item.getAlmacenId());
            if (!keys.add(key)) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Item duplicado en payload");
                errores.add(error);
                continue;
            }
            if (pendientesDuplicados.contains(key)) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Multiples inventarios pendientes para el mismo producto y almacen");
                errores.add(error);
                continue;
            }
            if (item.getNuevoStock() == null) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Stock invalido");
                errores.add(error);
                continue;
            }
            if (item.getNuevoStock() < 0) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Stock invalido");
                errores.add(error);
                continue;
            }
            Producto producto = productos.get(item.getProductoId());
            Almacen almacen = almacenes.get(item.getAlmacenId());
            if (producto == null || almacen == null) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(item.getProductoId());
                error.setAlmacenId(item.getAlmacenId());
                error.setMensaje("Producto o almacen no encontrado");
                errores.add(error);
                continue;
            }
            if (producto.getEstado() != null && producto.getEstado() != EstadoRegistro.ACTIVO) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(producto.getId());
                error.setAlmacenId(almacen.getId());
                error.setMensaje("Producto inactivo");
                errores.add(error);
                continue;
            }
            if (!almacen.isActivo()) {
                InventarioPendienteGuardarErrorResponse error = new InventarioPendienteGuardarErrorResponse();
                error.setProductoId(producto.getId());
                error.setAlmacenId(almacen.getId());
                error.setMensaje("Almacen inactivo");
                errores.add(error);
                continue;
            }
        }

        if (!errores.isEmpty()) {
            InventarioPendienteGuardarResponse response = new InventarioPendienteGuardarResponse();
            response.setItems(List.of());
            response.setTotal(0);
            response.setTotalSinCambio(0);
            response.setErrores(errores);
            response.setTotalErrores(errores.size());
            return response;
        }

        List<InventarioPendienteGuardadoItemResponse> guardados = new ArrayList<>();
        int totalSinCambio = 0;
        for (InventarioPendienteItemRequest item : items) {
            Producto producto = productos.get(item.getProductoId());
            Almacen almacen = almacenes.get(item.getAlmacenId());
            int nuevoStock = item.getNuevoStock() != null ? item.getNuevoStock() : 0;

            int stockActual = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                    .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                    .orElse(0);

            int delta = nuevoStock - stockActual;
            String key = buildKey(producto.getId(), almacen.getId());
            MovimientoStock existente = pendientesExistentes.get(key);

            InventarioPendienteGuardadoItemResponse guardado = new InventarioPendienteGuardadoItemResponse();
            guardado.setProductoId(producto.getId());
            guardado.setAlmacenId(almacen.getId());
            guardado.setNuevoStock(nuevoStock);

            if (delta == 0 && existente == null) {
                guardado.setEstado("SIN_CAMBIO");
                guardados.add(guardado);
                totalSinCambio++;
                continue;
            }

            MovimientoStock movimiento = existente != null ? existente : new MovimientoStock();
            if (existente == null) {
                movimiento.setProducto(producto);
                movimiento.setAlmacen(almacen);
                movimiento.setTipoMovimiento(tipoMovimiento);
                movimiento.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
            }
            movimiento.setFechaMovimiento(now);
            log.info("[INV4_GUARDAR] prodId={} almacenId={} stockActual={} nuevoStock={}",
                    producto.getId(), almacen.getId(), stockActual, nuevoStock);

            movimiento.setCantidad(Math.abs(delta));
            movimiento.setDireccion(delta >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
            movimiento.setMotivo("INVENTARIADO");
            movimiento.setDetalle("Inventario pendiente");
            movimiento.setEstado(EstadoMovimiento.PENDIENTE);
            movimiento.setStockAnterior(stockActual);
            movimiento.setStockAcumulado(nuevoStock);
            movimiento.setFechaAprobacion(null);
            movimiento.setMotivoAprobacion(null);
            movimiento.setAprobadoPor(null);
            movimiento.setFechaCancelacion(null);
            movimiento.setMotivoCancelacion(null);
            movimiento.setCanceladoPor(null);

            MovimientoStock guardadoMovimiento = movimientoStockRepository.save(movimiento);
            guardado.setMovimientoId(guardadoMovimiento.getId());
            guardado.setEstado(guardadoMovimiento.getEstado().name());
            guardados.add(guardado);
        }

        InventarioPendienteGuardarResponse response = new InventarioPendienteGuardarResponse();
        response.setItems(guardados);
        response.setTotal(guardados.size());
        response.setTotalSinCambio(totalSinCambio);
        response.setErrores(errores);
        response.setTotalErrores(errores.size());
        return response;
    }

    @Transactional
    public InventarioAprobacionResultado aprobarPendientes(LocalDate fechaReferencia) {
        LocalDate fecha = fechaReferencia != null ? fechaReferencia : LocalDate.now();
        LocalDateTime referencia = fecha.atTime(23, 59, 59);
        List<MovimientoStock> pendientes = movimientoStockRepository
                .findByTipoMovimientoIdAndEstado(TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE);

        List<InventarioAprobacionRechazoItemResponse> rechazados = new ArrayList<>();
        for (MovimientoStock mov : pendientes) {
            LocalDateTime fechaMov = mov.getFechaMovimiento();
            if (fechaMov == null) {
                InventarioAprobacionRechazoItemResponse rechazado = new InventarioAprobacionRechazoItemResponse();
                rechazado.setMovimientoId(mov.getId());
                rechazado.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
                rechazado.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
                rechazado.setMotivo("Inventario sin fecha de creacion");
                rechazados.add(rechazado);
                continue;
            }
            LocalDateTime limite = addBusinessDays(fechaMov.toLocalDate(), diasHabilesVentana).atTime(23, 59, 59);
            if (referencia.isAfter(limite)) {
                InventarioAprobacionRechazoItemResponse rechazado = new InventarioAprobacionRechazoItemResponse();
                rechazado.setMovimientoId(mov.getId());
                rechazado.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
                rechazado.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
                rechazado.setFechaMovimiento(fechaMov);
                rechazado.setFechaLimite(limite);
                rechazado.setMotivo("Inventario fuera de ventana");
                rechazados.add(rechazado);
            }
        }

        InventarioAprobacionResultado resultado = new InventarioAprobacionResultado();
        if (!rechazados.isEmpty()) {
            resultado.setAprobados(List.of());
            resultado.setRechazados(rechazados);
            return resultado;
        }

        List<InventarioAprobadoItemResponse> aprobados = new ArrayList<>();
        for (MovimientoStock mov : pendientes) {
            KardexMovimientoResponse aprobado = movimientoStockService.aprobarMovimiento(mov.getId(),
                    "Aprobacion inventario lote");
            InventarioAprobadoItemResponse item = new InventarioAprobadoItemResponse();
            item.setMovimientoId(aprobado.getId());
            item.setProductoId(aprobado.getProductoId());
            item.setAlmacenId(aprobado.getAlmacenId());
            item.setStockAnterior(aprobado.getStockAnterior());
            item.setStockFinal(aprobado.getStockResultante());
            aprobados.add(item);
        }

        resultado.setAprobados(aprobados);
        resultado.setRechazados(List.of());
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<InventarioPendienteMovimientoResponse> listarPendientes(LocalDate desde, LocalDate hasta) {
        List<MovimientoStock> movimientos;
        if (desde != null || hasta != null) {
            LocalDate inicio = desde != null ? desde : hasta;
            LocalDate fin = hasta != null ? hasta : desde;
            if (inicio != null && fin != null && fin.isBefore(inicio)) {
                LocalDate temp = inicio;
                inicio = fin;
                fin = temp;
            }
            LocalDateTime desdeTime = inicio != null ? inicio.atStartOfDay() : LocalDate.MIN.atStartOfDay();
            LocalDateTime hastaTime = fin != null ? fin.atTime(23, 59, 59) : LocalDateTime.now();
            movimientos = movimientoStockRepository.findByTipoMovimientoIdAndEstadoAndFechaMovimientoBetween(
                    TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE, desdeTime, hastaTime);
        } else {
            movimientos = movimientoStockRepository
                    .findByTipoMovimientoIdAndEstado(TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE);
        }

        return movimientos.stream().map(this::mapearPendienteMovimiento).collect(Collectors.toList());
    }

    private List<Almacen> cargarAlmacenesActivos(Long almacenId) {
        if (almacenId != null) {
            Almacen almacen = almacenRepository.findById(almacenId)
                    .orElseThrow(() -> new IllegalArgumentException("Almacen no encontrado"));
            return List.of(almacen);
        }
        List<Almacen> activos = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        if (activos == null || activos.isEmpty()) {
            return new ArrayList<>();
        }
        return activos;
    }

    private int contarPendientesFueraVentana(LocalDate fechaReferencia) {
        List<MovimientoStock> pendientes = movimientoStockRepository
                .findByTipoMovimientoIdAndEstado(TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE);
        if (pendientes.isEmpty()) {
            return 0;
        }
        LocalDateTime referencia = (fechaReferencia != null ? fechaReferencia : LocalDate.now()).atTime(23, 59, 59);
        int count = 0;
        for (MovimientoStock mov : pendientes) {
            LocalDateTime fechaMov = mov.getFechaMovimiento();
            if (fechaMov == null) {
                count++;
                continue;
            }
            LocalDateTime limite = addBusinessDays(fechaMov.toLocalDate(), diasHabilesVentana).atTime(23, 59, 59);
            if (referencia.isAfter(limite)) {
                count++;
            }
        }
        return count;
    }

    private InventarioPendienteMovimientoResponse mapearPendienteMovimiento(MovimientoStock movimiento) {
        InventarioPendienteMovimientoResponse dto = new InventarioPendienteMovimientoResponse();
        dto.setMovimientoId(movimiento.getId());
        dto.setProductoId(movimiento.getProducto() != null ? movimiento.getProducto().getId() : null);
        dto.setCodigo(movimiento.getProducto() != null ? movimiento.getProducto().getCodigoInventario() : null);
        dto.setProducto(movimiento.getProducto() != null ? movimiento.getProducto().getNombre() : null);
        dto.setAlmacenId(movimiento.getAlmacen() != null ? movimiento.getAlmacen().getId() : null);
        dto.setAlmacen(movimiento.getAlmacen() != null ? movimiento.getAlmacen().getNombre() : null);
        dto.setCantidad(movimiento.getCantidad());
        dto.setDireccion(movimiento.getDireccion() != null ? movimiento.getDireccion().name().toLowerCase(Locale.ROOT) : null);
        dto.setEstado(movimiento.getEstado() != null ? movimiento.getEstado().name() : null);
        dto.setFechaMovimiento(movimiento.getFechaMovimiento());
        dto.setCreadoPor(movimiento.getCreadoPor() != null ? movimiento.getCreadoPor().getUsuario() : null);
        return dto;
    }

    private String buildKey(Long productoId, Long almacenId) {
        return String.valueOf(productoId) + ":" + String.valueOf(almacenId);
    }

    private boolean esFueraVentana(MovimientoStock mov, LocalDateTime referencia) {
        if (mov == null) {
            return false;
        }
        LocalDateTime fechaMov = mov.getFechaMovimiento();
        if (fechaMov == null || referencia == null) {
            return true;
        }
        LocalDateTime limite = calcularFechaLimite(fechaMov);
        return limite != null && referencia.isAfter(limite);
    }

    private LocalDateTime calcularFechaLimite(LocalDateTime fechaMovimiento) {
        if (fechaMovimiento == null) {
            return null;
        }
        return addBusinessDays(fechaMovimiento.toLocalDate(), diasHabilesVentana).atTime(23, 59, 59);
    }

    private LocalDate addBusinessDays(LocalDate start, int days) {
        if (start == null) {
            return LocalDate.now();
        }
        int remaining = Math.max(0, days);
        LocalDate result = start;
        while (remaining > 0) {
            result = result.plusDays(1);
            DayOfWeek dow = result.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                remaining--;
            }
        }
        return result;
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
        if (id == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private OperacionCompra crearOperacionCompraInventario(Usuario usuario, String observacion) {
        OperacionCompra operacion = new OperacionCompra();
        operacion.setOrigen(OperacionCompraOrigen.INVENTARIO);
        operacion.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
        if (observacion != null && !observacion.isBlank()) {
            operacion.setObservacion(observacion.trim());
        }
        return operacionCompraRepository.save(operacion);
    }

    private void asegurarCompraPendiente(MovimientoStock movimiento, Usuario usuario) {
        if (movimiento == null || usuario == null || usuario.getId() == null) {
            return;
        }
        movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId())
                .orElseGet(() -> {
                    MovimientoCompra compra = new MovimientoCompra();
                    compra.setMovimientoStock(movimiento);
                    compra.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
                    return movimientoCompraRepository.save(compra);
                });
    }

    private int contarSinCambio(List<InventarioMatrizConfirmarItemRequest> items,
            Set<Long> productoIds, Set<Long> almacenIds) {
        if (items == null || items.isEmpty() || productoIds == null || almacenIds == null
                || productoIds.isEmpty() || almacenIds.isEmpty()) {
            return 0;
        }
        Map<String, Integer> stockMap = new HashMap<>();
        List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(
                new ArrayList<>(productoIds), new ArrayList<>(almacenIds));
        for (StockAlmacen stock : stocks) {
            Long prodId = stock.getProducto() != null ? stock.getProducto().getId() : null;
            Long almId = stock.getAlmacen() != null ? stock.getAlmacen().getId() : null;
            if (prodId == null || almId == null) {
                continue;
            }
            int valor = stock.getStock() == null ? 0 : stock.getStock();
            stockMap.put(buildKey(prodId, almId), valor);
        }
        int sinCambio = 0;
        for (InventarioMatrizConfirmarItemRequest item : items) {
            if (item == null || item.getProductoId() == null || item.getAlmacenId() == null) {
                continue;
            }
            int actual = stockMap.getOrDefault(buildKey(item.getProductoId(), item.getAlmacenId()), 0);
            int nuevo = item.getNuevoStock() == null ? 0 : item.getNuevoStock();
            if (actual == nuevo) {
                sinCambio += 1;
            }
        }
        return sinCambio;
    }

    private InventarioMatrizConfirmarErrorResponse buildConfirmarError(Long productoId, Long almacenId, String mensaje) {
        InventarioMatrizConfirmarErrorResponse error = new InventarioMatrizConfirmarErrorResponse();
        error.setProductoId(productoId);
        error.setAlmacenId(almacenId);
        error.setMensaje(mensaje);
        return error;
    }
}
