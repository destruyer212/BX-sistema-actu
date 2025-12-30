package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarRequest;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarErrorResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteDetalleResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteMovimientoResumenResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendientesResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class InventarioPendienteService {

    private static final Logger log = LoggerFactory.getLogger(InventarioPendienteService.class);
    private static final Long TIPO_MOVIMIENTO_INVENTARIADO = 4L;

    private final MovimientoStockRepository movimientoStockRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoCompraRepository movimientoCompraRepository;
    private final OperacionCompraRepository operacionCompraRepository;

    @Value("${inventario.aprobacion.diasHabiles:3}")
    private int diasHabilesVentana;

    public InventarioPendienteService(MovimientoStockRepository movimientoStockRepository,
            StockAlmacenRepository stockAlmacenRepository,
            UsuarioRepository usuarioRepository,
            MovimientoCompraRepository movimientoCompraRepository,
            OperacionCompraRepository operacionCompraRepository) {
        this.movimientoStockRepository = movimientoStockRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientoCompraRepository = movimientoCompraRepository;
        this.operacionCompraRepository = operacionCompraRepository;
    }

    public InventarioPendientesResponse listarPendientes(Integer dias) {
        int diasFiltro = dias != null && dias > 0 ? dias : diasHabilesVentana;
        LocalDateTime referencia = LocalDateTime.now();
        List<MovimientoStock> pendientes = movimientoStockRepository
                .findByTipoMovimientoIdAndEstadoOrderByFechaMovimientoDescIdDesc(
                        TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE);
        List<InventarioPendienteMovimientoResumenResponse> movimientos = pendientes.stream()
                .filter(this::productoActivo)
                .filter(mov -> dentroVentana(mov.getFechaMovimiento(), referencia, diasFiltro))
                .map(this::mapearPendiente)
                .collect(Collectors.toList());

        InventarioPendientesResponse response = new InventarioPendientesResponse();
        response.setTotalPendientes(movimientos.size());
        response.setDiasFiltro(diasFiltro);
        response.setMovimientos(movimientos);
        return response;
    }

    @Transactional
    public InventarioConfirmarResponse confirmarPendientesInventario(InventarioConfirmarRequest request) {
        int diasFiltro = request != null && request.getDias() != null && request.getDias() > 0
                ? request.getDias()
                : diasHabilesVentana;
        Long almacenId = request != null ? request.getAlmacenId() : null;
        List<Long> productoIds = request != null ? request.getProductoIds() : null;
        if (productoIds != null && productoIds.isEmpty()) {
            productoIds = null;
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        List<MovimientoStock> pendientes = cargarPendientesConLock(almacenId, productoIds);
        if (pendientes.isEmpty()) {
            InventarioConfirmarResponse response = new InventarioConfirmarResponse();
            response.setTotalPendientes(0);
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(0);
            response.setMensaje("No hay inventarios pendientes");
            response.setDetalleErrores(List.of());
            return response;
        }

        ordenarPendientes(pendientes);
        LocalDateTime referencia = LocalDateTime.now();
        List<InventarioConfirmarErrorResponse> errores = new ArrayList<>();
        Map<String, Long> seen = new HashMap<>();

        for (MovimientoStock mov : pendientes) {
            if (mov.getTipoMovimiento() == null || mov.getTipoMovimiento().getId() == null
                    || !TIPO_MOVIMIENTO_INVENTARIADO.equals(mov.getTipoMovimiento().getId())) {
                errores.add(mapearError(mov, "Tipo de movimiento invalido"));
                continue;
            }
            Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
            Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
            if (prodId == null || almId == null) {
                errores.add(mapearError(mov, "Producto o almacen invalido"));
                continue;
            }
            String key = prodId + ":" + almId;
            if (seen.containsKey(key)) {
                errores.add(mapearError(mov, "Multiples inventarios pendientes para el mismo producto y almacen"));
                continue;
            }
            seen.put(key, mov.getId());
            if (!EstadoMovimiento.PENDIENTE.equals(mov.getEstado())) {
                errores.add(mapearError(mov, "Movimiento no pendiente"));
                continue;
            }
            if (mov.getStockAcumulado() == null) {
                errores.add(mapearError(mov, "Stock objetivo no definido"));
                continue;
            }
            if (mov.getStockAcumulado() < 0) {
                errores.add(mapearError(mov, "Stock objetivo invalido"));
                continue;
            }
            if (!productoActivo(mov)) {
                errores.add(mapearError(mov, "Producto inactivo"));
                continue;
            }
            if (mov.getAlmacen() == null || !mov.getAlmacen().isActivo()) {
                errores.add(mapearError(mov, "Almacen inactivo"));
                continue;
            }
            if (!dentroVentana(mov.getFechaMovimiento(), referencia, diasFiltro)) {
                errores.add(mapearError(mov, "Movimiento fuera de ventana"));
            }
        }

        InventarioConfirmarResponse response = new InventarioConfirmarResponse();
        response.setTotalPendientes(pendientes.size());
        if (!errores.isEmpty()) {
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(errores.size());
            response.setDetalleErrores(errores);
            return response;
        }

        try {
            LocalDateTime ahora = LocalDateTime.now();
            int sinCambio = 0;
            Map<Long, List<MovimientoStock>> pendientesPorProducto = pendientes.stream()
                    .filter(mov -> mov.getProducto() != null && mov.getProducto().getId() != null)
                    .sorted(Comparator
                            .comparing((MovimientoStock mov) -> mov.getProducto().getId())
                            .thenComparing(mov -> mov.getAlmacen() != null ? mov.getAlmacen().getId() : Long.MAX_VALUE))
                    .collect(Collectors.groupingBy(mov -> mov.getProducto().getId(),
                            java.util.LinkedHashMap::new, Collectors.toList()));

            for (List<MovimientoStock> movimientos : pendientesPorProducto.values()) {
                OperacionCompra operacionCompra = null;
                boolean tieneCambio = false;
                Map<Long, Integer> deltaPorMovimiento = new HashMap<>();

                for (MovimientoStock mov : movimientos) {
                    Long prodId = mov.getProducto().getId();
                    Long almId = mov.getAlmacen().getId();
                    StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(prodId, almId)
                            .orElseGet(() -> {
                                StockAlmacen nuevo = new StockAlmacen();
                                nuevo.setProducto(mov.getProducto());
                                nuevo.setAlmacen(mov.getAlmacen());
                                nuevo.setStock(0);
                                return nuevo;
                            });
                    int stockAnterior = stock.getStock() == null ? 0 : stock.getStock();
                    int objetivo = mov.getStockAcumulado();
                    int delta = objetivo - stockAnterior;
                    if (delta == 0) {
                        sinCambio += 1;
                    } else {
                        tieneCambio = true;
                    }

                    stock.setStock(objetivo);
                    stockAlmacenRepository.save(stock);

                    mov.setStockAnterior(stockAnterior);
                    mov.setStockAcumulado(objetivo);
                    mov.setCantidad(Math.abs(delta));
                    mov.setDireccion(delta >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
                    mov.setEstado(EstadoMovimiento.APROBADO);
                    mov.setFechaAprobacion(ahora);
                    mov.setMotivoAprobacion("Confirmacion inventario (tipo 4)");
                    mov.setAprobadoPor(usuario);
                    deltaPorMovimiento.put(mov.getId(), delta);
                }

                if (tieneCambio) {
                    operacionCompra = crearOperacionCompraInventario(usuario,
                            "Confirmacion inventario (tipo 4)");
                }

                for (MovimientoStock mov : movimientos) {
                    Integer delta = deltaPorMovimiento.get(mov.getId());
                    if (operacionCompra != null && delta != null && delta != 0) {
                        mov.setOperacionCompra(operacionCompra);
                    }
                    movimientoStockRepository.save(mov);
                    if (delta != null && delta > 0) {
                        asegurarCompraPendiente(mov, usuario);
                    }
                }
            }
            response.setSinCambio(sinCambio);
        } catch (Exception ex) {
            log.error("Error aprobando inventarios pendientes", ex);
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            errores.add(mapearError(null, "Error al aprobar inventarios"));
            response.setAprobados(0);
            response.setSinCambio(0);
            response.setErrores(errores.size());
            response.setDetalleErrores(errores);
            return response;
        }

        response.setAprobados(pendientes.size());
        response.setErrores(0);
        response.setDetalleErrores(List.of());
        return response;
    }

    private InventarioPendienteMovimientoResumenResponse mapearPendiente(MovimientoStock mov) {
        InventarioPendienteDetalleResponse detalle = new InventarioPendienteDetalleResponse();
        Producto producto = mov.getProducto();
        detalle.setProductoId(producto != null ? producto.getId() : null);
        detalle.setSku(producto != null ? producto.getCodigoInventario() : null);
        detalle.setNombre(producto != null ? producto.getNombre() : null);
        Integer stockAnterior = mov.getStockAnterior();
        Integer stockContado = mov.getStockAcumulado();
        Integer cantidad = mov.getCantidad();
        Integer diferencia = null;
        if (cantidad != null && mov.getDireccion() != null) {
            int delta = mov.getDireccion().name().equalsIgnoreCase("ENTRADA") ? cantidad : -cantidad;
            if (stockAnterior == null && stockContado != null) {
                stockAnterior = stockContado - delta;
            } else if (stockContado == null && stockAnterior != null) {
                stockContado = stockAnterior + delta;
            }
        }
        if (stockAnterior != null && stockContado != null) {
            diferencia = stockContado - stockAnterior;
        }
        detalle.setStockAnterior(stockAnterior);
        detalle.setStockContado(stockContado);
        detalle.setDiferencia(diferencia);
        detalle.setEstadoDetalle(mov.getEstado() != null ? mov.getEstado().name() : "PENDIENTE");

        InventarioPendienteMovimientoResumenResponse response = new InventarioPendienteMovimientoResumenResponse();
        response.setMovimientoStockId(mov.getId());
        response.setFechaCreacion(mov.getFechaMovimiento());
        response.setUsuario(mov.getCreadoPor() != null ? mov.getCreadoPor().getUsuario() : null);
        response.setAlmacen(mov.getAlmacen() != null ? mov.getAlmacen().getNombre() : null);
        response.setDetalle(List.of(detalle));
        return response;
    }

    private InventarioConfirmarErrorResponse mapearError(MovimientoStock mov, String mensaje) {
        InventarioConfirmarErrorResponse error = new InventarioConfirmarErrorResponse();
        Producto producto = mov != null ? mov.getProducto() : null;
        error.setMovimientoStockId(mov != null ? mov.getId() : null);
        error.setProductoId(producto != null ? producto.getId() : null);
        error.setAlmacenId(mov != null && mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
        error.setProducto(producto != null ? producto.getNombre() : null);
        error.setMensaje(mensaje);
        return error;
    }

    private List<MovimientoStock> cargarPendientesConLock(Long almacenId, List<Long> productoIds) {
        List<MovimientoStock> pendientes;
        if (almacenId != null) {
            pendientes = movimientoStockRepository.findByTipoMovimientoIdAndEstadoAndAlmacenIdForUpdate(
                    TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE, almacenId);
        } else {
            pendientes = movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                    TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE);
        }
        if (productoIds != null && !productoIds.isEmpty()) {
            Set<Long> filtro = new HashSet<>(productoIds);
            return pendientes.stream()
                    .filter(mov -> mov.getProducto() != null && filtro.contains(mov.getProducto().getId()))
                    .collect(Collectors.toList());
        }
        return pendientes;
    }

    private void ordenarPendientes(List<MovimientoStock> pendientes) {
        if (pendientes == null || pendientes.size() < 2) {
            return;
        }
        pendientes.sort(Comparator
                .comparing((MovimientoStock mov) -> safeId(mov != null ? mov.getAlmacen() : null))
                .thenComparing(mov -> safeId(mov != null ? mov.getProducto() : null))
                .thenComparing(mov -> mov != null && mov.getId() != null ? mov.getId() : Long.MAX_VALUE));
    }

    private Long safeId(Almacen almacen) {
        return almacen != null && almacen.getId() != null ? almacen.getId() : Long.MAX_VALUE;
    }

    private Long safeId(Producto producto) {
        return producto != null && producto.getId() != null ? producto.getId() : Long.MAX_VALUE;
    }

    private boolean dentroVentana(LocalDateTime fechaMovimiento, LocalDateTime referencia, int diasFiltro) {
        if (fechaMovimiento == null || referencia == null) {
            return false;
        }
        LocalDateTime limite = addBusinessDays(fechaMovimiento.toLocalDate(), diasFiltro).atTime(23, 59, 59);
        return !referencia.isAfter(limite);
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

    private boolean productoActivo(MovimientoStock mov) {
        Producto producto = mov != null ? mov.getProducto() : null;
        if (producto == null || producto.getEstado() == null) {
            return false;
        }
        return producto.getEstado() == EstadoRegistro.ACTIVO;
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

    private OperacionCompra crearOperacionCompraInventario(Usuario usuario, String observacion) {
        OperacionCompra operacion = new OperacionCompra();
        operacion.setOrigen(OperacionCompraOrigen.INVENTARIO);
        operacion.setCreadoPor(usuario);
        if (observacion != null && !observacion.isBlank()) {
            operacion.setObservacion(observacion.trim());
        }
        return operacionCompraRepository.save(operacion);
    }

    private void asegurarCompraPendiente(MovimientoStock movimiento, Usuario usuario) {
        if (movimiento == null || usuario == null) {
            return;
        }
        movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId())
                .orElseGet(() -> {
                    MovimientoCompra compra = new MovimientoCompra();
                    compra.setMovimientoStock(movimiento);
                    compra.setCreadoPor(usuario);
                    return movimientoCompraRepository.save(compra);
                });
    }
}
