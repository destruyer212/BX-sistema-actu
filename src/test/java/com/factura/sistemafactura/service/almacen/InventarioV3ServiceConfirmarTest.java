package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarItemRequest;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioV3ServiceConfirmarTest {

    private static final Long TIPO_MOVIMIENTO_INVENTARIADO = 4L;

    private ProductoRepository productoRepository;
    private AlmacenRepository almacenRepository;
    private StockAlmacenRepository stockAlmacenRepository;
    private MovimientoStockRepository movimientoStockRepository;
    private MovimientoCompraRepository movimientoCompraRepository;
    private OperacionCompraRepository operacionCompraRepository;
    private TipoMovimientoRepository tipoMovimientoRepository;
    private UsuarioRepository usuarioRepository;
    private MovimientoStockService movimientoStockService;
    private InventarioV3Service service;

    @BeforeEach
    void setUp() {
        productoRepository = mock(ProductoRepository.class);
        almacenRepository = mock(AlmacenRepository.class);
        stockAlmacenRepository = mock(StockAlmacenRepository.class);
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        movimientoCompraRepository = mock(MovimientoCompraRepository.class);
        operacionCompraRepository = mock(OperacionCompraRepository.class);
        tipoMovimientoRepository = mock(TipoMovimientoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        movimientoStockService = mock(MovimientoStockService.class);
        service = new InventarioV3Service(productoRepository, almacenRepository, stockAlmacenRepository,
                movimientoStockRepository, movimientoCompraRepository, operacionCompraRepository,
                tipoMovimientoRepository, usuarioRepository, movimientoStockService);

        when(movimientoCompraRepository.findFirstByMovimientoStockId(any(Long.class)))
                .thenReturn(Optional.empty());
        when(operacionCompraRepository.save(any(OperacionCompra.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        CustomUserDetails principal = new CustomUserDetails(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void confirmarInventarioMatriz_dryRunNoEscribe() {
        Producto producto = buildProducto(1L);
        Almacen almacen = buildAlmacen(10L);
        when(productoRepository.findAllById(List.of(1L))).thenReturn(List.of(producto));
        when(almacenRepository.findAllById(List.of(10L))).thenReturn(List.of(almacen));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(5);
        when(stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(anyList(), anyList()))
                .thenReturn(List.of(stock));

        InventarioMatrizConfirmarItemRequest item = buildItem(1L, 10L, 5);
        InventarioMatrizConfirmarResponse response = service.confirmarInventarioMatriz(List.of(item), true);

        assertEquals(1, response.getTotalItems());
        assertEquals(0, response.getErrores());
        assertEquals(1, response.getAprobados());
        verify(stockAlmacenRepository, never()).save(any());
        verify(movimientoStockRepository, never()).save(any());
    }

    @Test
    void confirmarInventarioMatriz_errorDuranteAplicacionNoAprueba() {
        Producto producto = buildProducto(1L);
        Almacen almacen = buildAlmacen(10L);
        when(productoRepository.findAllById(List.of(1L))).thenReturn(List.of(producto));
        when(almacenRepository.findAllById(List.of(10L))).thenReturn(List.of(almacen));
        when(tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO))
                .thenReturn(Optional.of(buildTipoMovimiento()));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(1);
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 10L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenThrow(new RuntimeException("boom"));

        InventarioMatrizConfirmarItemRequest item = buildItem(1L, 10L, 5);
        InventarioMatrizConfirmarResponse response = service.confirmarInventarioMatriz(List.of(item), false);

        assertEquals(1, response.getErrores());
        assertEquals(0, response.getAprobados());
        verify(movimientoStockRepository, never()).save(any());
    }

    @Test
    void confirmarInventarioMatriz_deltaCeroCuentaSinCambio() {
        Producto producto = buildProducto(2L);
        Almacen almacen = buildAlmacen(20L);
        when(productoRepository.findAllById(List.of(2L))).thenReturn(List.of(producto));
        when(almacenRepository.findAllById(List.of(20L))).thenReturn(List.of(almacen));
        when(tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO))
                .thenReturn(Optional.of(buildTipoMovimiento()));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(5);
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(2L, 20L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InventarioMatrizConfirmarItemRequest item = buildItem(2L, 20L, 5);
        InventarioMatrizConfirmarResponse response = service.confirmarInventarioMatriz(List.of(item), false);

        assertEquals(1, response.getSinCambio());
        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository).save(movCaptor.capture());
        assertEquals(Integer.valueOf(0), movCaptor.getValue().getCantidad());
    }

    @Test
    void confirmarInventarioMatriz_creaOperacionPorProducto() {
        Producto producto1 = buildProducto(1L);
        Producto producto2 = buildProducto(2L);
        Almacen almacen10 = buildAlmacen(10L);
        Almacen almacen11 = buildAlmacen(11L);
        Almacen almacen20 = buildAlmacen(20L);
        Almacen almacen21 = buildAlmacen(21L);
        when(productoRepository.findAllById(anyList())).thenReturn(List.of(producto1, producto2));
        when(almacenRepository.findAllById(anyList())).thenReturn(List.of(almacen10, almacen11, almacen20, almacen21));
        when(tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO))
                .thenReturn(Optional.of(buildTipoMovimiento()));

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 10L))
                .thenReturn(Optional.of(buildStock(producto1, almacen10, 0)));
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 11L))
                .thenReturn(Optional.of(buildStock(producto1, almacen11, 0)));
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(2L, 20L))
                .thenReturn(Optional.of(buildStock(producto2, almacen20, 0)));
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(2L, 21L))
                .thenReturn(Optional.of(buildStock(producto2, almacen21, 0)));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<InventarioMatrizConfirmarItemRequest> items = List.of(
                buildItem(1L, 10L, 5),
                buildItem(1L, 11L, 3),
                buildItem(2L, 20L, 4),
                buildItem(2L, 21L, 2)
        );

        InventarioMatrizConfirmarResponse response = service.confirmarInventarioMatriz(items, false);

        assertEquals(4, response.getAprobados());
        verify(operacionCompraRepository, times(2)).save(any(OperacionCompra.class));

        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository, times(4)).save(movCaptor.capture());

        Map<Long, OperacionCompra> opPorProducto = new HashMap<>();
        for (MovimientoStock mov : movCaptor.getAllValues()) {
            Long prodId = mov.getProducto().getId();
            OperacionCompra op = mov.getOperacionCompra();
            assertNotNull(op);
            if (opPorProducto.containsKey(prodId)) {
                assertSame(opPorProducto.get(prodId), op);
            } else {
                opPorProducto.put(prodId, op);
            }
        }
        assertEquals(2, opPorProducto.size());
        List<OperacionCompra> ops = new ArrayList<>(opPorProducto.values());
        assertNotSame(ops.get(0), ops.get(1));
    }

    @Test
    void confirmarInventarioMatriz_ordenDeterministicoLocks() {
        Producto producto1 = buildProducto(1L);
        Producto producto2 = buildProducto(2L);
        Almacen almacen10 = buildAlmacen(10L);
        Almacen almacen20 = buildAlmacen(20L);
        when(productoRepository.findAllById(anyList())).thenReturn(List.of(producto1, producto2));
        when(almacenRepository.findAllById(anyList())).thenReturn(List.of(almacen10, almacen20));
        when(tipoMovimientoRepository.findById(TIPO_MOVIMIENTO_INVENTARIADO))
                .thenReturn(Optional.of(buildTipoMovimiento()));

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 10L))
                .thenReturn(Optional.of(new StockAlmacen()));
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(2L, 20L))
                .thenReturn(Optional.of(new StockAlmacen()));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<InventarioMatrizConfirmarItemRequest> items = List.of(
                buildItem(2L, 20L, 4),
                buildItem(1L, 10L, 3)
        );

        service.confirmarInventarioMatriz(items, false);

        InOrder order = inOrder(stockAlmacenRepository);
        order.verify(stockAlmacenRepository).findByProductoIdAndAlmacenIdForUpdate(1L, 10L);
        order.verify(stockAlmacenRepository).findByProductoIdAndAlmacenIdForUpdate(2L, 20L);
    }

    private InventarioMatrizConfirmarItemRequest buildItem(Long productoId, Long almacenId, Integer nuevoStock) {
        InventarioMatrizConfirmarItemRequest item = new InventarioMatrizConfirmarItemRequest();
        item.setProductoId(productoId);
        item.setAlmacenId(almacenId);
        item.setNuevoStock(nuevoStock);
        return item;
    }

    private Producto buildProducto(Long id) {
        Producto producto = new Producto();
        producto.setId(id);
        producto.setEstado(EstadoRegistro.ACTIVO);
        return producto;
    }

    private Almacen buildAlmacen(Long id) {
        Almacen almacen = new Almacen();
        almacen.setId(id);
        almacen.setEstado("ACTIVO");
        return almacen;
    }

    private TipoMovimiento buildTipoMovimiento() {
        TipoMovimiento tipo = new TipoMovimiento();
        tipo.setId(TIPO_MOVIMIENTO_INVENTARIADO);
        return tipo;
    }

    private StockAlmacen buildStock(Producto producto, Almacen almacen, int stock) {
        StockAlmacen stockAlmacen = new StockAlmacen();
        stockAlmacen.setProducto(producto);
        stockAlmacen.setAlmacen(almacen);
        stockAlmacen.setStock(stock);
        return stockAlmacen;
    }
}
