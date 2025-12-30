package com.factura.sistema_factura.almacen;

import com.factura.sistemafactura.SistemaFacturaApplication;
import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraDetalleResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraRegularizarRequest;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraResumenResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraResumenResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialPageResponse;
import com.factura.sistemafactura.controller.almacen.CompraProductoController;
import com.factura.sistemafactura.controller.almacen.OperacionCompraController;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoItemRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoRequest;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.catalogos.TipoProveedor;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.seguridad.Rol;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraPrecioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.CategoriaRepository;
import com.factura.sistemafactura.repository.catalogos.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoPersonaRepository;
import com.factura.sistemafactura.repository.catalogos.TipoProveedorRepository;
import com.factura.sistemafactura.repository.personas.ProveedorRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.repository.seguridad.RolRepository;
import com.factura.sistemafactura.service.almacen.InventarioPendienteService;
import com.factura.sistemafactura.service.almacen.CompraProductoService;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.service.almacen.OperacionCompraService;
import com.factura.sistemafactura.service.almacen.ProductoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = SistemaFacturaApplication.class)
@ActiveProfiles("test")
@Transactional
class OperacionCompraIntegrationTest {

    @Autowired
    private MovimientoStockService movimientoStockService;
    @Autowired
    private InventarioPendienteService inventarioPendienteService;
    @Autowired
    private OperacionCompraService operacionCompraService;
    @Autowired
    private CompraProductoService compraProductoService;
    @Autowired
    private ProductoService productoService;
    @Autowired
    private CompraProductoController compraProductoController;
    @Autowired
    private OperacionCompraController operacionCompraController;
    @Autowired
    private MovimientoStockRepository movimientoStockRepository;
    @Autowired
    private MovimientoCompraRepository movimientoCompraRepository;
    @Autowired
    private MovimientoCompraPrecioRepository movimientoCompraPrecioRepository;
    @Autowired
    private OperacionCompraRepository operacionCompraRepository;
    @Autowired
    private StockAlmacenRepository stockAlmacenRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RolRepository rolRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private AlmacenRepository almacenRepository;
    @Autowired
    private TipoMovimientoRepository tipoMovimientoRepository;
    @Autowired
    private TipoProveedorRepository tipoProveedorRepository;
    @Autowired
    private TipoPersonaRepository tipoPersonaRepository;
    @Autowired
    private TipoDocumentoRepository tipoDocumentoRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        insertarTiposMovimiento();
        usuario = crearUsuarioAdmin();
        autenticar(usuario);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void compraDirectaConProveedorRegistraHistorial() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();
        Proveedor proveedor = crearProveedor();

        MovimientoRequest request = new MovimientoRequest();
        request.setProductoId(producto.getId());
        request.setAlmacenId(almacen.getId());
        request.setTipoMovimientoId(1L);
        request.setCantidad(5);
        request.setMotivo("Compra test");
        request.setDetalle("Compra test");
        request.setSalida(false);
        request.setProveedorId(proveedor.getId());
        request.setCostoUnitario(new BigDecimal("30.00"));

        KardexMovimientoResponse respuesta = movimientoStockService.registrarMovimiento(request);

        MovimientoStock movimiento = movimientoStockRepository.findById(respuesta.getId()).orElseThrow();
        assertThat(movimiento.getOperacionCompra()).isNotNull();
        assertThat(operacionCompraRepository.findById(movimiento.getOperacionCompra().getId())
                .orElseThrow()
                .getProveedor()).isNotNull();
        MovimientoCompra compra = movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId()).orElseThrow();
        assertThat(compra.getProveedor()).isNotNull();
        assertThat(compra.getCostoUnitario()).isEqualByComparingTo(new BigDecimal("30.00"));
        assertThat(movimientoCompraPrecioRepository.findAll()).isNotEmpty();
    }

    @Test
    void inventarioConfirmadoApareceComoCompraPendiente() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();
        TipoMovimiento tipoInventario = tipoMovimientoRepository.findById(4L).orElseThrow();

        MovimientoStock pendiente = new MovimientoStock();
        pendiente.setProducto(producto);
        pendiente.setAlmacen(almacen);
        pendiente.setTipoMovimiento(tipoInventario);
        pendiente.setCantidad(2);
        pendiente.setMotivo("INVENTARIADO");
        pendiente.setDetalle("Inventario pendiente");
        pendiente.setDireccion(DireccionMovimiento.ENTRADA);
        pendiente.setEstado(EstadoMovimiento.PENDIENTE);
        pendiente.setStockAnterior(5);
        pendiente.setStockAcumulado(7);
        pendiente.setFechaMovimiento(LocalDateTime.now());
        pendiente.setCreadoPor(usuario);
        movimientoStockRepository.save(pendiente);

        InventarioConfirmarRequest request = new InventarioConfirmarRequest();
        request.setAlmacenId(almacen.getId());
        request.setProductoIds(List.of(producto.getId()));
        inventarioPendienteService.confirmarPendientesInventario(request);

        MovimientoStock aprobado = movimientoStockRepository.findById(pendiente.getId()).orElseThrow();
        assertThat(aprobado.getOperacionCompra()).isNotNull();
        assertThat(aprobado.getOperacionCompra().getOrigen()).isEqualTo(OperacionCompraOrigen.INVENTARIO);
        assertThat(aprobado.getOperacionCompra().getProveedor()).isNull();
        assertThat(movimientoCompraRepository.findFirstByMovimientoStockId(aprobado.getId())).isPresent();

        List<OperacionCompraResumenResponse> resumen = operacionCompraService
                .listarOperaciones(null, null, null, "INVENTARIO");
        assertThat(resumen).isNotEmpty();
        assertThat(resumen.get(0).getOrigen()).isEqualTo(OperacionCompraOrigen.INVENTARIO);
        assertThat(resumen.get(0).getEstadoRegularizacion()).isEqualTo("PENDIENTE");
    }

    @Test
    void compraPendienteSeRegularizaSinCambiarStock() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();

        MovimientoRequest request = new MovimientoRequest();
        request.setProductoId(producto.getId());
        request.setAlmacenId(almacen.getId());
        request.setTipoMovimientoId(1L);
        request.setCantidad(3);
        request.setMotivo("Compra pendiente");
        request.setDetalle("Compra pendiente");
        request.setSalida(false);

        KardexMovimientoResponse respuesta = movimientoStockService.registrarMovimiento(request);
        MovimientoStock movimiento = movimientoStockRepository.findById(respuesta.getId()).orElseThrow();
        assertThat(movimiento.getOperacionCompra().getProveedor()).isNull();
        MovimientoCompra compraPendiente = movimientoCompraRepository.findFirstByMovimientoStockId(movimiento.getId()).orElseThrow();
        assertThat(compraPendiente.getProveedor()).isNull();
        assertThat(compraPendiente.getCostoUnitario()).isNull();

        int stockAntes = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                .orElse(0);

        Proveedor proveedor = crearProveedor();
        OperacionCompraRegularizarRequest reg = new OperacionCompraRegularizarRequest();
        reg.setProveedorId(proveedor.getId());
        reg.setCostoUnitario(new BigDecimal("12.50"));
        reg.setComprobantes(List.of("factura-test.pdf"));

        operacionCompraService.regularizarOperacion(movimiento.getOperacionCompra().getId(), reg);

        MovimientoStock actualizado = movimientoStockRepository.findById(movimiento.getId()).orElseThrow();
        assertThat(actualizado.getOperacionCompra().getProveedor()).isNotNull();
        assertThat(movimientoCompraRepository.findFirstByMovimientoStockId(actualizado.getId())
                .orElseThrow()
                .getProveedor()).isNotNull();
        assertThat(movimientoCompraPrecioRepository.findAll()).isNotEmpty();
        int stockDespues = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                .orElse(0);
        assertThat(stockDespues).isEqualTo(stockAntes);
    }

    @Test
    void ingresoStockMultiAlmacenReutilizaOperacionCompra() {
        Producto producto = crearProducto();
        Almacen almacen1 = crearAlmacen(1, "Almacen A");
        Almacen almacen2 = crearAlmacen(2, "Almacen B");

        ProductoStockIngresoItemRequest item1 = new ProductoStockIngresoItemRequest();
        item1.setAlmacenId(almacen1.getId());
        item1.setCantidad(2);
        ProductoStockIngresoItemRequest item2 = new ProductoStockIngresoItemRequest();
        item2.setAlmacenId(almacen2.getId());
        item2.setCantidad(3);

        ProductoStockIngresoRequest request = new ProductoStockIngresoRequest();
        request.setDetalle("Ingreso inicial");
        request.setItems(List.of(item1, item2));

        productoService.ingresarStock(producto.getId(), request);

        assertThat(operacionCompraRepository.count()).isEqualTo(1);
        Long operacionId = operacionCompraRepository.findAll().get(0).getId();
        assertThat(movimientoStockRepository.findByOperacionCompraIdOrderByFechaMovimientoDescIdDesc(operacionId))
                .hasSize(2)
                .allMatch(mov -> mov.getOperacionCompra() != null && operacionId.equals(mov.getOperacionCompra().getId()));
    }

    @Test
    void detalleOperacionIncluyeProductoEnAlmacenesDistintos() {
        Producto producto = crearProducto();
        Almacen almacen1 = crearAlmacen(1, "Almacen A");
        Almacen almacen2 = crearAlmacen(2, "Almacen B");

        MovimientoRequest request1 = new MovimientoRequest();
        request1.setProductoId(producto.getId());
        request1.setAlmacenId(almacen1.getId());
        request1.setTipoMovimientoId(1L);
        request1.setCantidad(2);
        request1.setMotivo("Compra multiple");
        request1.setDetalle("Compra multiple");
        request1.setSalida(false);

        KardexMovimientoResponse resp1 = movimientoStockService.registrarMovimiento(request1);
        MovimientoStock mov1 = movimientoStockRepository.findById(resp1.getId()).orElseThrow();
        Long operacionId = mov1.getOperacionCompra().getId();

        MovimientoRequest request2 = new MovimientoRequest();
        request2.setProductoId(producto.getId());
        request2.setAlmacenId(almacen2.getId());
        request2.setTipoMovimientoId(1L);
        request2.setCantidad(3);
        request2.setMotivo("Compra multiple");
        request2.setDetalle("Compra multiple");
        request2.setSalida(false);
        request2.setOperacionCompraId(operacionId);

        movimientoStockService.registrarMovimiento(request2);

        OperacionCompraDetalleResponse detalle = operacionCompraService.obtenerDetalle(operacionId);
        List<OperacionCompraMovimientoResponse> movimientos = detalle.getMovimientos();
        assertThat(movimientos).hasSize(2);
        assertThat(movimientos).extracting(OperacionCompraMovimientoResponse::getProductoId)
                .containsOnly(producto.getId());
        assertThat(movimientos).extracting(OperacionCompraMovimientoResponse::getAlmacenId)
                .containsExactlyInAnyOrder(almacen1.getId(), almacen2.getId());
    }

    @Test
    void resumenProductosAgrupaComprasEInventario() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();
        Proveedor proveedor = crearProveedor();

        MovimientoRequest compra = new MovimientoRequest();
        compra.setProductoId(producto.getId());
        compra.setAlmacenId(almacen.getId());
        compra.setTipoMovimientoId(1L);
        compra.setCantidad(2);
        compra.setMotivo("Compra base");
        compra.setDetalle("Compra base");
        compra.setSalida(false);
        compra.setProveedorId(proveedor.getId());
        compra.setCostoUnitario(new BigDecimal("10.00"));
        movimientoStockService.registrarMovimiento(compra);

        MovimientoRequest inventario = new MovimientoRequest();
        inventario.setProductoId(producto.getId());
        inventario.setAlmacenId(almacen.getId());
        inventario.setTipoMovimientoId(4L);
        inventario.setCantidad(3);
        inventario.setMotivo("Inventario compra");
        inventario.setDetalle("Inventario compra");
        inventario.setSalida(false);
        movimientoStockService.registrarMovimiento(inventario);

        List<ProductoCompraResumenResponse> resumen = compraProductoService.listarProductos(null, null, null, null, false);
        assertThat(resumen).hasSize(1);
        ProductoCompraResumenResponse item = resumen.get(0);
        assertThat(item.getProductoId()).isEqualTo(producto.getId());
        assertThat(item.getCantidadTotal()).isEqualTo(5L);
        assertThat(item.getEstadoHistorial()).isEqualTo("Con historial");
    }

    @Test
    void historialProductoOrdenaDescYPagina() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();
        Proveedor proveedor = crearProveedor();

        registrarCompraConCosto(producto, almacen, proveedor, new BigDecimal("10.00"));
        registrarCompraConCosto(producto, almacen, proveedor, new BigDecimal("11.00"));
        registrarCompraConCosto(producto, almacen, proveedor, new BigDecimal("12.00"));

        ProductoCompraHistorialResponse page1 = compraProductoService.obtenerHistorial(producto.getId(), 2, 0);
        assertThat(page1.getItems()).hasSize(2);
        assertThat(page1.isHasMore()).isTrue();
        assertThat(page1.getItems().get(0).getPrecio()).isEqualByComparingTo(new BigDecimal("12.00"));
        assertThat(page1.getItems().get(1).getPrecio()).isEqualByComparingTo(new BigDecimal("11.00"));

        ProductoCompraHistorialResponse page2 = compraProductoService.obtenerHistorial(producto.getId(), 2, 2);
        assertThat(page2.getItems()).hasSize(1);
        assertThat(page2.isHasMore()).isFalse();
        assertThat(page2.getItems().get(0).getPrecio()).isEqualByComparingTo(new BigDecimal("10.00"));
    }

    @Test
    void historialProductoAgrupaPorOperacionCompra() {
        Producto producto = crearProducto();
        Almacen almacen1 = crearAlmacen(1, "Almacen A");
        Almacen almacen2 = crearAlmacen(2, "Almacen B");
        Proveedor proveedor = crearProveedor();

        MovimientoRequest request1 = new MovimientoRequest();
        request1.setProductoId(producto.getId());
        request1.setAlmacenId(almacen1.getId());
        request1.setTipoMovimientoId(1L);
        request1.setCantidad(2);
        request1.setMotivo("Compra agrupada");
        request1.setDetalle("Compra agrupada");
        request1.setSalida(false);
        request1.setProveedorId(proveedor.getId());
        request1.setCostoUnitario(new BigDecimal("15.00"));
        KardexMovimientoResponse resp1 = movimientoStockService.registrarMovimiento(request1);

        MovimientoStock mov1 = movimientoStockRepository.findById(resp1.getId()).orElseThrow();
        Long operacionId = mov1.getOperacionCompra().getId();

        MovimientoRequest request2 = new MovimientoRequest();
        request2.setProductoId(producto.getId());
        request2.setAlmacenId(almacen2.getId());
        request2.setTipoMovimientoId(1L);
        request2.setCantidad(3);
        request2.setMotivo("Compra agrupada");
        request2.setDetalle("Compra agrupada");
        request2.setSalida(false);
        request2.setProveedorId(proveedor.getId());
        request2.setCostoUnitario(new BigDecimal("15.00"));
        request2.setOperacionCompraId(operacionId);
        KardexMovimientoResponse resp2 = movimientoStockService.registrarMovimiento(request2);

        LocalDateTime mismaFecha = LocalDateTime.now().withNano(0);
        jdbcTemplate.update("UPDATE movimiento_compra_precio SET fecha = ? WHERE movimiento_stock_id IN (?, ?)",
                Timestamp.valueOf(mismaFecha), resp1.getId(), resp2.getId());

        ProductoCompraHistorialResponse historial = compraProductoService.obtenerHistorial(producto.getId(), 10, 0);
        assertThat(historial.getItems()).hasSize(1);
        var item = historial.getItems().get(0);
        assertThat(item.getOperacionCompraId()).isEqualTo(operacionId);
        assertThat(item.getCantidadTotal()).isEqualTo(5L);
        List<String> ids = List.of(item.getMovimientoIds().split(",")).stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toList());
        assertThat(ids).containsExactlyInAnyOrder(String.valueOf(resp1.getId()), String.valueOf(resp2.getId()));
        assertThat(item.getAlmacenes()).contains("Almacen A", "Almacen B");
    }

    @Test
    void historialDetalleOrdenadoDescYFiltraProducto() {
        Producto productoA = crearProducto();
        Producto productoB = crearProducto();
        Almacen almacen = crearAlmacen();
        Proveedor proveedor = crearProveedor();

        registrarCompraConCosto(productoA, almacen, proveedor, new BigDecimal("10.00"));
        registrarCompraConCosto(productoA, almacen, proveedor, new BigDecimal("12.00"));
        registrarCompraConCosto(productoB, almacen, proveedor, new BigDecimal("8.00"));

        List<Long> mcpIds = jdbcTemplate.queryForList(
                "SELECT id FROM movimiento_compra_precio WHERE producto_id = ? ORDER BY id ASC",
                Long.class, productoA.getId());
        LocalDateTime ahora = LocalDateTime.now().withNano(0);
        jdbcTemplate.update("UPDATE movimiento_compra_precio SET fecha = ? WHERE id = ?",
                Timestamp.valueOf(ahora.minusDays(2)), mcpIds.get(0));
        jdbcTemplate.update("UPDATE movimiento_compra_precio SET fecha = ? WHERE id = ?",
                Timestamp.valueOf(ahora.minusDays(1)), mcpIds.get(1));

        Authentication original = SecurityContextHolder.getContext().getAuthentication();
        establecerAuthLectura();
        try {
            ProductoCompraHistorialPageResponse resp = compraProductoController.historialProductoDetalle(
                    productoA.getId(), null, null, null, null, 0, 10).getBody();
            assertThat(resp).isNotNull();
            assertThat(resp.getItems()).hasSize(2);
            assertThat(resp.getItems()).allMatch(item -> item.getOperacionCompraId() != null);
            assertThat(resp.getItems()).extracting("precio")
                    .containsExactly(new BigDecimal("12.00"), new BigDecimal("10.00"));
        } finally {
            SecurityContextHolder.getContext().setAuthentication(original);
        }
    }

    @Test
    void comprobantesOperacionResponde200Y404() {
        Producto producto = crearProducto();
        Almacen almacen = crearAlmacen();
        Proveedor proveedor = crearProveedor();

        MovimientoRequest request = new MovimientoRequest();
        request.setProductoId(producto.getId());
        request.setAlmacenId(almacen.getId());
        request.setTipoMovimientoId(1L);
        request.setCantidad(1);
        request.setMotivo("Compra evidencia");
        request.setDetalle("Compra evidencia");
        request.setSalida(false);
        request.setProveedorId(proveedor.getId());
        request.setCostoUnitario(new BigDecimal("10.00"));
        request.setComprobantes(List.of("evidencia-test.png"));

        KardexMovimientoResponse resp = movimientoStockService.registrarMovimiento(request);
        MovimientoStock mov = movimientoStockRepository.findById(resp.getId()).orElseThrow();
        Long operacionId = mov.getOperacionCompra().getId();

        MovimientoRequest requestSinEvidencia = new MovimientoRequest();
        requestSinEvidencia.setProductoId(producto.getId());
        requestSinEvidencia.setAlmacenId(almacen.getId());
        requestSinEvidencia.setTipoMovimientoId(1L);
        requestSinEvidencia.setCantidad(1);
        requestSinEvidencia.setMotivo("Compra sin evidencia");
        requestSinEvidencia.setDetalle("Compra sin evidencia");
        requestSinEvidencia.setSalida(false);
        requestSinEvidencia.setProveedorId(proveedor.getId());
        requestSinEvidencia.setCostoUnitario(new BigDecimal("9.00"));

        KardexMovimientoResponse respSin = movimientoStockService.registrarMovimiento(requestSinEvidencia);
        MovimientoStock movSin = movimientoStockRepository.findById(respSin.getId()).orElseThrow();
        Long operacionSinEvidencia = movSin.getOperacionCompra().getId();

        Authentication original = SecurityContextHolder.getContext().getAuthentication();
        establecerAuthLectura();
        try {
            var okResponse = operacionCompraController.comprobantes(operacionId);
            assertThat(okResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(okResponse.getBody()).isNotEmpty();

            var notFound = operacionCompraController.comprobantes(operacionSinEvidencia);
            assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        } finally {
            SecurityContextHolder.getContext().setAuthentication(original);
        }
    }

    private void insertarTiposMovimiento() {
        jdbcTemplate.update("DELETE FROM tipo_movimiento");
        jdbcTemplate.update("INSERT INTO tipo_movimiento (id, nombre, detalle) VALUES (1, 'COMPRA', 'Compra')");
        jdbcTemplate.update("INSERT INTO tipo_movimiento (id, nombre, detalle) VALUES (4, 'INVENTARIO', 'Inventario')");
    }

    private Usuario crearUsuarioAdmin() {
        Rol rol = new Rol();
        rol.setNombre("ADMINISTRADOR");
        rol.setDescripcion("Admin");
        rol = rolRepository.save(rol);

        Usuario user = new Usuario();
        user.setUsuario("admin");
        user.setPersona("Admin");
        user.setPassword("test");
        user.setRol(rol);
        user.setEstado(EstadoRegistro.ACTIVO);
        return usuarioRepository.save(user);
    }

    private void autenticar(Usuario user) {
        CustomUserDetails details = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(details, null,
                details.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Categoria crearCategoria() {
        Categoria categoria = new Categoria();
        categoria.setNombre("Cat");
        return categoriaRepository.save(categoria);
    }

    private Producto crearProducto() {
        Categoria categoria = crearCategoria();
        Producto producto = new Producto();
        producto.setNombre("Producto Test");
        producto.setDetalle("Detalle");
        producto.setCategoria(categoria);
        producto.setCodigoInventario("SKU-TEST-" + System.nanoTime());
        producto.setEstado(EstadoRegistro.ACTIVO);
        producto.setPrecioCompra(new BigDecimal("10.00"));
        producto.setPrecioMayor(new BigDecimal("12.00"));
        producto.setPrecioPreferencial(new BigDecimal("11.00"));
        producto.setPrecioUnitario(new BigDecimal("13.00"));
        producto.setUsuario(usuario);
        return productoRepository.save(producto);
    }

    private Almacen crearAlmacen() {
        return crearAlmacen(1, "Almacen principal");
    }

    private Almacen crearAlmacen(int numero, String descripcion) {
        Almacen almacen = new Almacen();
        almacen.setNumero(numero);
        almacen.setDescripcion(descripcion);
        almacen.setEstado("ACTIVO");
        return almacenRepository.save(almacen);
    }

    private Proveedor crearProveedor() {
        TipoProveedor tipoProveedor = new TipoProveedor();
        tipoProveedor.setCodigo("TP");
        tipoProveedor.setNombre("Tipo Proveedor");
        tipoProveedor = tipoProveedorRepository.save(tipoProveedor);

        TipoPersona tipoPersona = new TipoPersona();
        tipoPersona.setCodigo("NAT");
        tipoPersona.setNombre("Natural");
        tipoPersona = tipoPersonaRepository.save(tipoPersona);

        TipoDocumento tipoDocumento = new TipoDocumento();
        tipoDocumento.setCodigo("RUC");
        tipoDocumento.setNombre("RUC");
        tipoDocumento = tipoDocumentoRepository.save(tipoDocumento);

        Proveedor proveedor = new Proveedor();
        proveedor.setTipoProveedor(tipoProveedor);
        proveedor.setTipoPersona(tipoPersona);
        proveedor.setTipoDocumento(tipoDocumento);
        proveedor.setNumeroDocumento("12345678901");
        proveedor.setNombre("Proveedor Test");
        proveedor.setCreadoPor(usuario);
        return proveedorRepository.save(proveedor);
    }

    private void registrarCompraConCosto(Producto producto, Almacen almacen, Proveedor proveedor, BigDecimal costo) {
        MovimientoRequest request = new MovimientoRequest();
        request.setProductoId(producto.getId());
        request.setAlmacenId(almacen.getId());
        request.setTipoMovimientoId(1L);
        request.setCantidad(1);
        request.setMotivo("Compra historial");
        request.setDetalle("Compra historial");
        request.setSalida(false);
        request.setProveedorId(proveedor.getId());
        request.setCostoUnitario(costo);
        movimientoStockService.registrarMovimiento(request);
    }

    private void establecerAuthLectura() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "test", null, List.of(new SimpleGrantedAuthority("MOVIMIENTO_VER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
