package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraDetalleResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraRegularizarItemRequest;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraRegularizarRequest;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraResumenResponse;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraComprobante;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraPrecio;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraComprobanteRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraPrecioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.personas.ProveedorRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OperacionCompraService {

    private static final List<Long> TIPOS_COMPRA = List.of(1L, 4L);

    private final OperacionCompraRepository operacionCompraRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final MovimientoCompraRepository movimientoCompraRepository;
    private final MovimientoCompraPrecioRepository movimientoCompraPrecioRepository;
    private final MovimientoCompraComprobanteRepository movimientoCompraComprobanteRepository;
    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;

    public OperacionCompraService(OperacionCompraRepository operacionCompraRepository,
            MovimientoStockRepository movimientoStockRepository,
            MovimientoCompraRepository movimientoCompraRepository,
            MovimientoCompraPrecioRepository movimientoCompraPrecioRepository,
            MovimientoCompraComprobanteRepository movimientoCompraComprobanteRepository,
            ProveedorRepository proveedorRepository,
            UsuarioRepository usuarioRepository) {
        this.operacionCompraRepository = operacionCompraRepository;
        this.movimientoStockRepository = movimientoStockRepository;
        this.movimientoCompraRepository = movimientoCompraRepository;
        this.movimientoCompraPrecioRepository = movimientoCompraPrecioRepository;
        this.movimientoCompraComprobanteRepository = movimientoCompraComprobanteRepository;
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<OperacionCompraResumenResponse> listarOperaciones(LocalDate fechaInicio, LocalDate fechaFin,
            String estado, String origen) {
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;
        List<OperacionCompraResumenResponse> resumen = movimientoStockRepository.fetchResumenOperacionesCompra(
                EstadoMovimiento.APROBADO, DireccionMovimiento.ENTRADA, TIPOS_COMPRA, desde, hasta);

        OperacionCompraOrigen origenFiltro = parseOrigen(origen);
        String estadoFiltro = estado != null ? estado.trim().toUpperCase(Locale.ROOT) : null;

        List<OperacionCompraResumenResponse> filtrado = new ArrayList<>();
        for (OperacionCompraResumenResponse item : resumen) {
            if (origenFiltro != null && item.getOrigen() != origenFiltro) {
                continue;
            }
            String estadoItem = item.getProveedorId() == null ? "PENDIENTE" : "REGULARIZADA";
            item.setEstadoRegularizacion(estadoItem);
            if (estadoFiltro != null && !estadoFiltro.isBlank() && !estadoFiltro.equals(estadoItem)) {
                continue;
            }
            filtrado.add(item);
        }
        return filtrado;
    }

    @Transactional(readOnly = true)
    public OperacionCompraDetalleResponse obtenerDetalle(Long operacionId) {
        if (operacionId == null) {
            throw new IllegalArgumentException("Operación inválida");
        }
        OperacionCompra operacion = operacionCompraRepository.findById(operacionId)
                .orElseThrow(() -> new IllegalArgumentException("Operación no encontrada"));
        List<MovimientoStock> movimientos = movimientoStockRepository
                .findByOperacionCompraIdOrderByFechaMovimientoDescIdDesc(operacionId)
                .stream()
                .filter(this::esMovimientoCompraValido)
                .collect(Collectors.toList());

        List<Long> movimientoIds = movimientos.stream()
                .map(MovimientoStock::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, MovimientoCompra> compraPorMovimiento = movimientoIds.isEmpty()
                ? Map.of()
                : movimientoCompraRepository.findByMovimientoStockIdIn(movimientoIds).stream()
                        .collect(Collectors.toMap(mc -> mc.getMovimientoStock().getId(), mc -> mc));

        long totalCantidad = 0L;
        List<OperacionCompraMovimientoResponse> detalleMov = new ArrayList<>();
        for (MovimientoStock mov : movimientos) {
            OperacionCompraMovimientoResponse resp = new OperacionCompraMovimientoResponse();
            resp.setMovimientoId(mov.getId());
            resp.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
            resp.setProductoCodigo(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
            resp.setProductoNombre(mov.getProducto() != null ? mov.getProducto().getNombre() : null);
            resp.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
            resp.setAlmacenNombre(mov.getAlmacen() != null ? mov.getAlmacen().getNombre() : null);
            resp.setCantidad(mov.getCantidad());
            resp.setFechaMovimiento(mov.getFechaMovimiento());
            resp.setEstado(mov.getEstado() != null ? mov.getEstado().name() : null);
            resp.setDireccion(mov.getDireccion() != null ? mov.getDireccion().name().toLowerCase(Locale.ROOT) : null);
            MovimientoCompra compra = compraPorMovimiento.get(mov.getId());
            if (compra != null) {
                resp.setCostoUnitario(compra.getCostoUnitario());
            }
            if (mov.getCantidad() != null) {
                totalCantidad += mov.getCantidad();
            }
            detalleMov.add(resp);
        }

        List<String> comprobantes = movimientoCompraComprobanteRepository.findByOperacionCompraId(operacionId)
                .stream()
                .map(MovimientoCompraComprobante::getArchivo)
                .collect(Collectors.toList());

        OperacionCompraDetalleResponse response = new OperacionCompraDetalleResponse();
        response.setOperacionId(operacion.getId());
        response.setOrigen(operacion.getOrigen());
        response.setFechaOperacion(operacion.getFechaOperacion());
        response.setProveedorId(operacion.getProveedor() != null ? operacion.getProveedor().getId() : null);
        response.setProveedorNombre(operacion.getProveedor() != null ? operacion.getProveedor().getNombre() : null);
        response.setEstadoRegularizacion(operacion.getProveedor() == null ? "PENDIENTE" : "REGULARIZADA");
        response.setFechaRegularizacion(operacion.getFechaRegularizacion());
        response.setObservacion(operacion.getObservacion());
        response.setCantidadTotal(totalCantidad);
        response.setMovimientos(detalleMov);
        response.setComprobantes(comprobantes);
        return response;
    }

    @Transactional(readOnly = true)
    public List<String> obtenerComprobantesOperacion(Long operacionId) {
        if (operacionId == null) {
            throw new IllegalArgumentException("Operación inválida");
        }
        return movimientoCompraComprobanteRepository.findByOperacionCompraId(operacionId)
                .stream()
                .map(MovimientoCompraComprobante::getArchivo)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toList());
    }

    @Transactional
    public OperacionCompraDetalleResponse regularizarOperacion(Long operacionId, OperacionCompraRegularizarRequest request) {
        if (operacionId == null) {
            throw new IllegalArgumentException("Operación inválida");
        }
        if (request == null || request.getProveedorId() == null) {
            throw new IllegalArgumentException("Proveedor requerido para regularizar");
        }
        OperacionCompra operacion = operacionCompraRepository.findById(operacionId)
                .orElseThrow(() -> new IllegalArgumentException("Operación no encontrada"));
        if (operacion.getProveedor() != null) {
            throw new IllegalStateException("La operación ya está regularizada");
        }
        Proveedor proveedor = proveedorRepository.findById(request.getProveedorId())
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado"));
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        List<MovimientoStock> movimientos = movimientoStockRepository
                .findByOperacionCompraIdOrderByFechaMovimientoDescIdDesc(operacionId)
                .stream()
                .filter(this::esMovimientoCompraValido)
                .collect(Collectors.toList());
        if (movimientos.isEmpty()) {
            throw new IllegalStateException("La operación no tiene movimientos válidos para regularizar");
        }

        Map<Long, BigDecimal> costos = resolverCostos(request, movimientos);
        if (costos.isEmpty()) {
            throw new IllegalArgumentException("Costo unitario requerido para regularizar");
        }
        List<Long> movimientoIds = movimientos.stream()
                .map(MovimientoStock::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, MovimientoCompra> compraPorMovimiento = movimientoCompraRepository.findByMovimientoStockIdIn(movimientoIds)
                .stream()
                .collect(Collectors.toMap(mc -> mc.getMovimientoStock().getId(), mc -> mc));

        LocalDateTime ahora = LocalDateTime.now();
        for (MovimientoStock mov : movimientos) {
            BigDecimal costo = costos.get(mov.getId());
            if (costo == null) {
                throw new IllegalArgumentException("Costo unitario requerido para el movimiento " + mov.getId());
            }
            MovimientoCompra compra = compraPorMovimiento.get(mov.getId());
            if (compra == null) {
                compra = new MovimientoCompra();
                compra.setMovimientoStock(mov);
                compra.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
            }
            compra.setProveedor(proveedor);
            compra.setCostoUnitario(costo);
            compra.setRegularizadoPor(crearReferenciaUsuario(usuario.getId()));
            compra.setFechaRegularizacion(ahora);
            movimientoCompraRepository.save(compra);

            MovimientoCompraPrecio precio = new MovimientoCompraPrecio();
            precio.setMovimientoStock(mov);
            precio.setProducto(mov.getProducto());
            precio.setProveedor(proveedor);
            precio.setPrecio(costo);
            precio.setRegistradoPor(crearReferenciaUsuario(usuario.getId()));
            String observacion = request.getObservacion();
            if (observacion == null || observacion.isBlank()) {
                observacion = "Regularización de compra";
            }
            precio.setObservacion(observacion);
            movimientoCompraPrecioRepository.save(precio);
        }

        operacion.setProveedor(proveedor);
        operacion.setRegularizadoPor(crearReferenciaUsuario(usuario.getId()));
        operacion.setFechaRegularizacion(ahora);
        if (request.getObservacion() != null && !request.getObservacion().isBlank()) {
            operacion.setObservacion(request.getObservacion().trim());
        }
        operacionCompraRepository.save(operacion);

        guardarComprobantesOperacion(operacion, movimientos, request.getComprobantes(), usuario);

        return obtenerDetalle(operacionId);
    }

    private Map<Long, BigDecimal> resolverCostos(OperacionCompraRegularizarRequest request,
            List<MovimientoStock> movimientos) {
        Map<Long, BigDecimal> costos = new HashMap<>();
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            for (OperacionCompraRegularizarItemRequest item : request.getItems()) {
                if (item == null || item.getMovimientoStockId() == null) {
                    continue;
                }
                if (item.getCostoUnitario() == null) {
                    throw new IllegalArgumentException("Costo unitario requerido para el movimiento " + item.getMovimientoStockId());
                }
                costos.put(item.getMovimientoStockId(), item.getCostoUnitario());
            }
        }
        if (costos.isEmpty()) {
            BigDecimal costoGlobal = request.getCostoUnitario();
            if (costoGlobal == null) {
                return costos;
            }
            for (MovimientoStock mov : movimientos) {
                costos.put(mov.getId(), costoGlobal);
            }
        }
        return costos;
    }

    private void guardarComprobantesOperacion(OperacionCompra operacion, List<MovimientoStock> movimientos,
            List<String> comprobantes, Usuario usuario) {
        if (comprobantes == null || comprobantes.isEmpty() || operacion == null) {
            return;
        }
        Set<String> existentes = new HashSet<>(movimientoCompraComprobanteRepository.findByOperacionCompraId(operacion.getId())
                .stream()
                .map(MovimientoCompraComprobante::getArchivo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        MovimientoStock referencia = movimientos.stream()
                .filter(mov -> mov.getId() != null)
                .min((a, b) -> a.getId().compareTo(b.getId()))
                .orElse(null);
        if (referencia == null) {
            return;
        }
        for (String archivo : comprobantes) {
            if (archivo == null || archivo.trim().isEmpty()) {
                continue;
            }
            String nombre = archivo.trim();
            if (existentes.contains(nombre)) {
                continue;
            }
            MovimientoCompraComprobante comprobante = new MovimientoCompraComprobante();
            comprobante.setMovimientoStock(referencia);
            comprobante.setOperacionCompra(operacion);
            comprobante.setArchivo(nombre);
            comprobante.setSubidoPor(crearReferenciaUsuario(usuario.getId()));
            movimientoCompraComprobanteRepository.save(comprobante);
            existentes.add(nombre);
        }
    }

    private boolean esMovimientoCompraValido(MovimientoStock mov) {
        if (mov == null || mov.getTipoMovimiento() == null || mov.getTipoMovimiento().getId() == null) {
            return false;
        }
        if (!TIPOS_COMPRA.contains(mov.getTipoMovimiento().getId())) {
            return false;
        }
        if (mov.getEstado() != EstadoMovimiento.APROBADO) {
            return false;
        }
        if (mov.getDireccion() != DireccionMovimiento.ENTRADA) {
            return false;
        }
        return mov.getCantidad() != null && mov.getCantidad() > 0;
    }

    private OperacionCompraOrigen parseOrigen(String origen) {
        if (origen == null || origen.isBlank()) {
            return null;
        }
        try {
            return OperacionCompraOrigen.valueOf(origen.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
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
        if (id == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }
}
