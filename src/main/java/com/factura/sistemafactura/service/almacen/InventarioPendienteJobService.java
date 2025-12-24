package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarRequest;
import com.factura.sistemafactura.dto.inventario.jobs.InventarioJobErrorResponse;
import com.factura.sistemafactura.dto.inventario.jobs.InventarioJobProgresoResponse;
import com.factura.sistemafactura.dto.inventario.jobs.InventarioJobResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteDetalleResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteMovimientoResumenResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendientesResponse;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.almacen.InventarioJob;
import com.factura.sistemafactura.entity.almacen.InventarioJobItem;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.InventarioJobItemRepository;
import com.factura.sistemafactura.repository.almacen.InventarioJobRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PreDestroy;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class InventarioPendienteJobService {

    private static final Logger log = LoggerFactory.getLogger(InventarioPendienteJobService.class);
    private static final Long TIPO_MOVIMIENTO_INVENTARIADO = 4L;

    private final MovimientoStockRepository movimientoStockRepository;
    private final InventarioJobRepository inventarioJobRepository;
    private final InventarioJobItemRepository inventarioJobItemRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoStockService movimientoStockService;
    private final TransactionTemplate requiresNewTemplate;
    private final ExecutorService executor;

    @Value("${inventario.aprobacion.diasHabiles:3}")
    private int diasHabilesVentana;

    public InventarioPendienteJobService(MovimientoStockRepository movimientoStockRepository,
            InventarioJobRepository inventarioJobRepository,
            InventarioJobItemRepository inventarioJobItemRepository,
            UsuarioRepository usuarioRepository,
            MovimientoStockService movimientoStockService,
            PlatformTransactionManager transactionManager) {
        this.movimientoStockRepository = movimientoStockRepository;
        this.inventarioJobRepository = inventarioJobRepository;
        this.inventarioJobItemRepository = inventarioJobItemRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientoStockService = movimientoStockService;
        this.requiresNewTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.executor = Executors.newSingleThreadExecutor();
    }

    @PreDestroy
    public void shutdownExecutor() {
        executor.shutdown();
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

    public InventarioJobResponse iniciarConfirmacion(InventarioConfirmarRequest request) {
        int diasFiltro = request != null && request.getDias() != null && request.getDias() > 0
                ? request.getDias()
                : diasHabilesVentana;
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        LocalDateTime referencia = LocalDateTime.now();
        List<MovimientoStock> pendientes = movimientoStockRepository
                .findByTipoMovimientoIdAndEstadoOrderByFechaMovimientoDescIdDesc(
                        TIPO_MOVIMIENTO_INVENTARIADO, EstadoMovimiento.PENDIENTE)
                .stream()
                .filter(this::productoActivo)
                .filter(mov -> dentroVentana(mov.getFechaMovimiento(), referencia, diasFiltro))
                .collect(Collectors.toList());

        InventarioJob job = new InventarioJob();
        job.setEstado("RUNNING");
        job.setTotal(pendientes.size());
        job.setDone(0);
        job.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
        InventarioJob guardado = inventarioJobRepository.save(job);

        for (MovimientoStock mov : pendientes) {
            InventarioJobItem item = new InventarioJobItem();
            item.setJob(guardado);
            item.setMovimientoStock(mov);
            item.setEstado("PENDIENTE");
            inventarioJobItemRepository.save(item);
        }

        if (pendientes.isEmpty()) {
            guardado.setEstado("DONE");
            inventarioJobRepository.save(guardado);
        } else {
            executor.submit(() -> procesarJob(guardado.getId(), diasFiltro));
        }

        InventarioJobResponse response = new InventarioJobResponse();
        response.setJobId(guardado.getId());
        response.setTotal(pendientes.size());
        return response;
    }

    public InventarioJobProgresoResponse obtenerProgreso(Long jobId) {
        InventarioJob job = inventarioJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job no encontrado"));
        List<InventarioJobErrorResponse> errores = inventarioJobItemRepository.findByJobIdAndEstado(jobId, "ERROR")
                .stream()
                .map(this::mapearError)
                .collect(Collectors.toList());

        InventarioJobProgresoResponse response = new InventarioJobProgresoResponse();
        response.setJobId(job.getId());
        response.setEstado(job.getEstado());
        response.setTotal(job.getTotal() != null ? job.getTotal() : 0);
        response.setDone(job.getDone() != null ? job.getDone() : 0);
        response.setErrores(errores);
        return response;
    }

    private void procesarJob(Long jobId, int diasFiltro) {
        List<InventarioJobItem> items = inventarioJobItemRepository.findByJobIdOrderByIdAsc(jobId);
        LocalDateTime referencia = LocalDateTime.now();
        for (InventarioJobItem item : items) {
            boolean continuar;
            try {
                continuar = Boolean.TRUE.equals(requiresNewTemplate.execute(
                        status -> procesarItem(jobId, item.getId(), referencia, diasFiltro)));
            } catch (Exception ex) {
                log.error("Error procesando job inventario jobId={} itemId={}", jobId, item.getId(), ex);
                requiresNewTemplate.execute(status -> {
                    InventarioJob job = inventarioJobRepository.findById(jobId).orElse(null);
                    if (job != null) {
                        job.setEstado("ERROR");
                        job.setErrorMsg("Error procesando inventario");
                        inventarioJobRepository.save(job);
                    }
                    return null;
                });
                break;
            }
            if (!continuar) break;
        }
    }

    private boolean procesarItem(Long jobId, Long itemId, LocalDateTime referencia, int diasFiltro) {
        InventarioJob job = inventarioJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job no encontrado"));
        if (!"RUNNING".equalsIgnoreCase(job.getEstado())) {
            return false;
        }

        InventarioJobItem item = inventarioJobItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado"));
        if (!"PENDIENTE".equalsIgnoreCase(item.getEstado())) {
            return true;
        }

        MovimientoStock mov = item.getMovimientoStock();
        if (mov == null || mov.getId() == null) {
            marcarError(job, item, "Movimiento inexistente");
            return false;
        }

        MovimientoStock movimientoActual = movimientoStockRepository.findById(mov.getId()).orElse(null);
        if (movimientoActual == null) {
            marcarError(job, item, "Movimiento inexistente");
            return false;
        }

        if (!dentroVentana(movimientoActual.getFechaMovimiento(), referencia, diasFiltro)) {
            marcarError(job, item, "Movimiento fuera de ventana");
            return false;
        }

        EstadoMovimiento estado = movimientoActual.getEstado();
        if (EstadoMovimiento.APROBADO.equals(estado)) {
            marcarAprobado(job, item);
            return true;
        }
        if (!EstadoMovimiento.PENDIENTE.equals(estado)) {
            marcarError(job, item, "Movimiento no pendiente");
            return false;
        }

        try {
            movimientoStockService.aprobarMovimiento(movimientoActual.getId(), "Aprobacion inventario lote");
            marcarAprobado(job, item);
            return true;
        } catch (IllegalStateException ex) {
            MovimientoStock refrescado = movimientoStockRepository.findById(movimientoActual.getId()).orElse(null);
            if (refrescado != null && EstadoMovimiento.APROBADO.equals(refrescado.getEstado())) {
                marcarAprobado(job, item);
                return true;
            }
            marcarError(job, item, ex.getMessage());
            return false;
        } catch (Exception ex) {
            log.error("Error aprobando inventario movId={}", movimientoActual.getId(), ex);
            marcarError(job, item, "Error al aprobar inventario");
            return false;
        }
    }

    private void marcarAprobado(InventarioJob job, InventarioJobItem item) {
        item.setEstado("APROBADO");
        item.setErrorMsg(null);
        inventarioJobItemRepository.save(item);
        int done = job.getDone() != null ? job.getDone() : 0;
        job.setDone(done + 1);
        if (job.getDone() >= job.getTotal()) {
            job.setEstado("DONE");
        }
        inventarioJobRepository.save(job);
    }

    private void marcarError(InventarioJob job, InventarioJobItem item, String mensaje) {
        item.setEstado("ERROR");
        item.setErrorMsg(mensaje);
        inventarioJobItemRepository.save(item);
        job.setEstado("ERROR");
        job.setErrorMsg(mensaje);
        inventarioJobRepository.save(job);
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

    private InventarioJobErrorResponse mapearError(InventarioJobItem item) {
        InventarioJobErrorResponse error = new InventarioJobErrorResponse();
        MovimientoStock mov = item.getMovimientoStock();
        Producto producto = mov != null ? mov.getProducto() : null;
        error.setMovimientoStockId(mov != null ? mov.getId() : null);
        error.setProductoId(producto != null ? producto.getId() : null);
        error.setProducto(producto != null ? producto.getNombre() : null);
        error.setMensaje(item.getErrorMsg());
        return error;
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

    private Usuario crearReferenciaUsuario(Long id) {
        if (id == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }
}
