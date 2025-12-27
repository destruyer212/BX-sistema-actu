package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.stock.StockTrasladoRequest;
import com.factura.sistemafactura.dto.almacen.stock.StockTrasladoResponse;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
@Service
public class StockTransferService {

    private static final Long TIPO_TRASLADO_ID = 3L;

    private final AlmacenRepository almacenRepository;
    private final ProductoRepository productoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private static final Logger log = LoggerFactory.getLogger(StockTransferService.class);

    public StockTransferService(AlmacenRepository almacenRepository,
            ProductoRepository productoRepository,
            StockAlmacenRepository stockAlmacenRepository,
            MovimientoStockRepository movimientoStockRepository,
            TipoMovimientoRepository tipoMovimientoRepository,
            UsuarioRepository usuarioRepository) {
        this.almacenRepository = almacenRepository;
        this.productoRepository = productoRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.movimientoStockRepository = movimientoStockRepository;
        this.tipoMovimientoRepository = tipoMovimientoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public StockTrasladoResponse trasladar(StockTrasladoRequest request) {
        if (request.getCantidad() == null || request.getCantidad() <= 0) {
            throw new IllegalArgumentException("Cantidad inválida");
        }
        if (request.getAlmacenOrigenId().equals(request.getAlmacenDestinoId())) {
            throw new IllegalArgumentException("El almacén origen y destino deben ser distintos");
        }

        Producto producto = productoRepository.findById(request.getProductoId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        Almacen origen = almacenRepository.findById(request.getAlmacenOrigenId())
                .orElseThrow(() -> new IllegalArgumentException("Almacén origen no encontrado"));
        Almacen destino = almacenRepository.findById(request.getAlmacenDestinoId())
                .orElseThrow(() -> new IllegalArgumentException("Almacén destino no encontrado"));
        TipoMovimiento tipoTraslado = tipoMovimientoRepository.findById(TIPO_TRASLADO_ID)
                .orElseThrow(() -> new IllegalStateException("Tipo de movimiento TRASLADO (id=3) no encontrado"));
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        StockAlmacen stockOrigenEntity = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), origen.getId())
                .orElse(null);
        StockAlmacen stockDestinoEntity = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), destino.getId())
                .orElse(null);
        int stockOrigen = stockOrigenEntity != null && stockOrigenEntity.getStock() != null ? stockOrigenEntity.getStock() : 0;
        int stockDestino = stockDestinoEntity != null && stockDestinoEntity.getStock() != null ? stockDestinoEntity.getStock() : 0;

        if (request.getCantidad() > stockOrigen) {
            throw new IllegalArgumentException("Stock insuficiente en el almacén origen");
        }

        int stockOrigenFinal = stockOrigen - request.getCantidad();
        int stockDestinoFinal = stockDestino + request.getCantidad();

        String detalleExtra = normalizarDetalle(request.getDetalle());
        String motivoBase = "Traslado de " + origen.getNombre() + " a " + destino.getNombre();
        String motivo = detalleExtra == null ? motivoBase : motivoBase + " - " + detalleExtra;
        String detalleSalida = detalleExtra == null ? "Traslado ORIGEN" : "Traslado ORIGEN - " + detalleExtra;
        String detalleEntrada = detalleExtra == null ? "Traslado DESTINO" : "Traslado DESTINO - " + detalleExtra;

        MovimientoStock movSalida = crearMovimiento(producto, origen, tipoTraslado,
                DireccionMovimiento.SALIDA, stockOrigen, stockOrigenFinal, usuario,
                motivo, detalleSalida, request.getCantidad());
        MovimientoStock movEntrada = crearMovimiento(producto, destino, tipoTraslado,
                DireccionMovimiento.ENTRADA, stockDestino, stockDestinoFinal, usuario,
                motivo, detalleEntrada, request.getCantidad());
        movimientoStockRepository.save(movSalida);
        movimientoStockRepository.save(movEntrada);

        if (stockOrigenEntity == null) {
            stockOrigenEntity = new StockAlmacen();
            stockOrigenEntity.setProducto(producto);
            stockOrigenEntity.setAlmacen(origen);
        }
        stockOrigenEntity.setStock(stockOrigenFinal);
        stockAlmacenRepository.save(stockOrigenEntity);

        if (stockDestinoEntity == null) {
            stockDestinoEntity = new StockAlmacen();
            stockDestinoEntity.setProducto(producto);
            stockDestinoEntity.setAlmacen(destino);
        }
        stockDestinoEntity.setStock(stockDestinoFinal);
        stockAlmacenRepository.save(stockDestinoEntity);

        StockTrasladoResponse resp = new StockTrasladoResponse();
        resp.setMovimientoSalidaId(movSalida.getId());
        resp.setMovimientoEntradaId(movEntrada.getId());
        resp.setStockOrigen(stockOrigenFinal);
        resp.setStockDestino(stockDestinoFinal);
        return resp;
    }

    private MovimientoStock crearMovimiento(Producto producto, Almacen almacen, TipoMovimiento tipo,
            DireccionMovimiento direccion, int stockAnterior, int stockFinal, Usuario usuario,
            String motivo, String detalle, int cantidad) {
        MovimientoStock mov = new MovimientoStock();
        mov.setProducto(producto);
        mov.setAlmacen(almacen);
        mov.setTipoMovimiento(tipo);
        mov.setCantidad(cantidad);
        mov.setDireccion(direccion);
        mov.setMotivo(motivo);
        mov.setDetalle(detalle);
        mov.setEstado(EstadoMovimiento.APROBADO);
        mov.setStockAnterior(stockAnterior);
        mov.setStockAcumulado(stockFinal);
        mov.setFechaMovimiento(LocalDateTime.now());
        mov.setFechaAprobacion(LocalDateTime.now());
        mov.setCreadoPor(crearReferenciaUsuario(usuario.getId()));
        mov.setAprobadoPor(crearReferenciaUsuario(usuario.getId()));
        return mov;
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
        Usuario u = new Usuario();
        u.setId(id);
        return u;
    }

    private String normalizarDetalle(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    public Long obtenerUsuarioActualId() {
        Usuario u = obtenerUsuarioActual();
        return u != null ? u.getId() : null;
    }
}
