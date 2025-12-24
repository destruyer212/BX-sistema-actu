package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioAlmacenItemResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionRechazoItemResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionResultado;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobadoItemResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardarResponse;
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
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InventarioV3Service {

    private static final Logger log = LoggerFactory.getLogger(InventarioV3Service.class);
    private static final Long TIPO_MOVIMIENTO_INVENTARIADO = 4L;

    private final ProductoRepository productoRepository;
    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoStockService movimientoStockService;

    @Value("${inventario.aprobacion.diasHabiles:3}")
    private int diasHabilesVentana;

    public InventarioV3Service(ProductoRepository productoRepository,
            AlmacenRepository almacenRepository,
            StockAlmacenRepository stockAlmacenRepository,
            MovimientoStockRepository movimientoStockRepository,
            TipoMovimientoRepository tipoMovimientoRepository,
            UsuarioRepository usuarioRepository,
            MovimientoStockService movimientoStockService) {
        this.productoRepository = productoRepository;
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.movimientoStockRepository = movimientoStockRepository;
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
        LocalDate hoy = now.toLocalDate();
        LocalDateTime inicio = hoy.atStartOfDay();
        LocalDateTime fin = hoy.atTime(23, 59, 59);

        List<InventarioPendienteGuardadoItemResponse> guardados = new ArrayList<>();
        for (InventarioPendienteItemRequest item : request.getItems()) {
            if (item == null) {
                continue;
            }
            Producto producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
            Almacen almacen = almacenRepository.findById(item.getAlmacenId())
                    .orElseThrow(() -> new IllegalArgumentException("Almacen no encontrado"));

            int nuevoStock = item.getNuevoStock() != null ? item.getNuevoStock() : 0;
            if (nuevoStock < 0) {
                throw new IllegalArgumentException("Stock invalido");
            }

            int stockActual = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                    .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                    .orElse(0);

            int delta = nuevoStock - stockActual;

            List<MovimientoStock> pendientes = movimientoStockRepository.findPendientesInventarioDelDia(
                    TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE,
                    producto.getId(), almacen.getId(), inicio, fin);
            MovimientoStock movimiento = pendientes.isEmpty() ? null : pendientes.get(0);
            if (pendientes.size() > 1) {
                log.warn("Multiples inventarios pendientes encontrados prodId={} almacenId={} count={}",
                        producto.getId(), almacen.getId(), pendientes.size());
            }

            InventarioPendienteGuardadoItemResponse guardado = new InventarioPendienteGuardadoItemResponse();
            guardado.setProductoId(producto.getId());
            guardado.setAlmacenId(almacen.getId());
            guardado.setNuevoStock(nuevoStock);

            if (delta == 0) {
                if (movimiento != null) {
                    cancelarMovimientoInventario(movimiento, usuario, now);
                    movimientoStockRepository.save(movimiento);
                    guardado.setMovimientoId(movimiento.getId());
                    guardado.setEstado(movimiento.getEstado().name());
                } else {
                    guardado.setEstado("SIN_CAMBIO");
                }
                guardados.add(guardado);
                continue;
            }

            if (movimiento == null) {
                movimiento = new MovimientoStock();
                movimiento.setProducto(producto);
                movimiento.setAlmacen(almacen);
                movimiento.setTipoMovimiento(tipoMovimiento);
                movimiento.setFechaMovimiento(now);
                movimiento.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
            }

            movimiento.setCantidad(Math.abs(delta));
            movimiento.setDireccion(delta >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
            movimiento.setMotivo("INVENTARIADO");
            movimiento.setDetalle("Inventario pendiente");
            movimiento.setEstado(EstadoMovimiento.PENDIENTE);
            movimiento.setStockAnterior(stockActual);
            movimiento.setStockAcumulado(nuevoStock);

            MovimientoStock guardadoMovimiento = movimientoStockRepository.save(movimiento);
            guardado.setMovimientoId(guardadoMovimiento.getId());
            guardado.setEstado(guardadoMovimiento.getEstado().name());
            guardados.add(guardado);
        }

        InventarioPendienteGuardarResponse response = new InventarioPendienteGuardarResponse();
        response.setItems(guardados);
        response.setTotal(guardados.size());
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
                rechazado.setMotivo("Inventario sin fecha de creacion");
                rechazados.add(rechazado);
                continue;
            }
            LocalDateTime limite = addBusinessDays(fechaMov.toLocalDate(), diasHabilesVentana).atTime(23, 59, 59);
            if (referencia.isAfter(limite)) {
                InventarioAprobacionRechazoItemResponse rechazado = new InventarioAprobacionRechazoItemResponse();
                rechazado.setMovimientoId(mov.getId());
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

    private void cancelarMovimientoInventario(MovimientoStock movimiento, Usuario usuario, LocalDateTime now) {
        movimiento.setEstado(EstadoMovimiento.CANCELADO);
        movimiento.setFechaCancelacion(now);
        movimiento.setMotivoCancelacion("Inventario sin cambio");
        if (usuario != null && usuario.getId() != null) {
            movimiento.setCanceladoPor(crearReferenciaUsuario(usuario.getId()));
        }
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
}
