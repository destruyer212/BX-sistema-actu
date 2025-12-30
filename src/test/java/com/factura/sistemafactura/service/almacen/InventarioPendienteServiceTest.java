package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarRequest;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioPendienteServiceTest {

    private static final Long TIPO_MOVIMIENTO_INVENTARIO = 4L;

    private MovimientoStockRepository movimientoStockRepository;
    private StockAlmacenRepository stockAlmacenRepository;
    private UsuarioRepository usuarioRepository;
    private MovimientoCompraRepository movimientoCompraRepository;
    private OperacionCompraRepository operacionCompraRepository;
    private InventarioPendienteService service;

    @BeforeEach
    void setUp() {
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        stockAlmacenRepository = mock(StockAlmacenRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        movimientoCompraRepository = mock(MovimientoCompraRepository.class);
        operacionCompraRepository = mock(OperacionCompraRepository.class);
        service = new InventarioPendienteService(movimientoStockRepository, stockAlmacenRepository, usuarioRepository,
                movimientoCompraRepository, operacionCompraRepository);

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
    void confirmarPendientesInventario_noGuardaSiHayErrores() {
        MovimientoStock invalido = buildMovimiento(10L, buildProducto(1L), buildAlmacen(1L),
                null, LocalDateTime.now());
        MovimientoStock valido = buildMovimiento(11L, buildProducto(2L), buildAlmacen(2L),
                6, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(invalido, valido));

        InventarioConfirmarRequest request = new InventarioConfirmarRequest();
        request.setDias(5);
        InventarioConfirmarResponse response = service.confirmarPendientesInventario(request);

        assertEquals(2, response.getTotalPendientes());
        assertEquals(0, response.getAprobados());
        assertTrue(response.getErrores() > 0);
        verify(stockAlmacenRepository, never()).save(any());
        verify(movimientoStockRepository, never()).save(any());
    }

    @Test
    void confirmarPendientesInventario_apruebaYActualizaStock() {
        Producto producto = buildProducto(1L);
        Almacen almacen = buildAlmacen(10L);
        MovimientoStock mov = buildMovimiento(99L, producto, almacen, 8, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(mov));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(5);

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 10L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InventarioConfirmarRequest request = new InventarioConfirmarRequest();
        request.setDias(5);
        InventarioConfirmarResponse response = service.confirmarPendientesInventario(request);

        assertEquals(1, response.getTotalPendientes());
        assertEquals(1, response.getAprobados());
        assertEquals(0, response.getSinCambio());
        assertEquals(0, response.getErrores());

        ArgumentCaptor<StockAlmacen> stockCaptor = ArgumentCaptor.forClass(StockAlmacen.class);
        verify(stockAlmacenRepository).save(stockCaptor.capture());
        assertEquals(8, stockCaptor.getValue().getStock());

        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository).save(movCaptor.capture());
        MovimientoStock guardado = movCaptor.getValue();
        assertEquals(EstadoMovimiento.APROBADO, guardado.getEstado());
        assertEquals(Integer.valueOf(8), guardado.getStockAcumulado());
        assertNotNull(guardado.getFechaAprobacion());
    }

    @Test
    void confirmarPendientesInventario_deltaNegativoMarcaSalida() {
        Producto producto = buildProducto(5L);
        Almacen almacen = buildAlmacen(7L);
        MovimientoStock mov = buildMovimiento(120L, producto, almacen, 6, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(mov));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(10);

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InventarioConfirmarResponse response = service.confirmarPendientesInventario(new InventarioConfirmarRequest());

        assertEquals(1, response.getAprobados());
        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository).save(movCaptor.capture());
        MovimientoStock guardado = movCaptor.getValue();
        assertEquals(DireccionMovimiento.SALIDA, guardado.getDireccion());
        assertEquals(Integer.valueOf(4), guardado.getCantidad());
    }

    @Test
    void confirmarPendientesInventario_deltaCeroCuentaSinCambio() {
        Producto producto = buildProducto(6L);
        Almacen almacen = buildAlmacen(9L);
        MovimientoStock mov = buildMovimiento(130L, producto, almacen, 5, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(mov));

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(5);

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(6L, 9L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InventarioConfirmarResponse response = service.confirmarPendientesInventario(new InventarioConfirmarRequest());

        assertEquals(1, response.getSinCambio());
        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository).save(movCaptor.capture());
        MovimientoStock guardado = movCaptor.getValue();
        assertEquals(Integer.valueOf(0), guardado.getCantidad());
    }

    @Test
    void confirmarPendientesInventario_creaOperacionPorProducto() {
        Producto producto1 = buildProducto(1L);
        Producto producto2 = buildProducto(2L);
        Almacen almacen10 = buildAlmacen(10L);
        Almacen almacen11 = buildAlmacen(11L);
        Almacen almacen20 = buildAlmacen(20L);
        Almacen almacen21 = buildAlmacen(21L);

        MovimientoStock movA1 = buildMovimiento(201L, producto1, almacen10, 5, LocalDateTime.now());
        MovimientoStock movA2 = buildMovimiento(202L, producto1, almacen11, 7, LocalDateTime.now());
        MovimientoStock movB1 = buildMovimiento(203L, producto2, almacen20, 4, LocalDateTime.now());
        MovimientoStock movB2 = buildMovimiento(204L, producto2, almacen21, 6, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(movA1, movA2, movB1, movB2));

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

        InventarioConfirmarResponse response = service.confirmarPendientesInventario(new InventarioConfirmarRequest());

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
        List<OperacionCompra> ops = List.copyOf(opPorProducto.values());
        assertNotSame(ops.get(0), ops.get(1));
    }

    @Test
    void confirmarPendientesInventario_noReaplicaEnSegundoIntento() {
        Producto producto = buildProducto(7L);
        Almacen almacen = buildAlmacen(11L);
        MovimientoStock mov = buildMovimiento(140L, producto, almacen, 12, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(mov))
                .thenReturn(List.of());

        StockAlmacen stock = new StockAlmacen();
        stock.setProducto(producto);
        stock.setAlmacen(almacen);
        stock.setStock(9);

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(7L, 11L))
                .thenReturn(Optional.of(stock));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InventarioConfirmarResponse response1 = service.confirmarPendientesInventario(new InventarioConfirmarRequest());
        InventarioConfirmarResponse response2 = service.confirmarPendientesInventario(new InventarioConfirmarRequest());

        assertEquals(1, response1.getAprobados());
        assertEquals(0, response2.getTotalPendientes());
        verify(stockAlmacenRepository, times(1)).save(any(StockAlmacen.class));
    }

    @Test
    void confirmarPendientesInventario_ordenDeterministicoLocks() {
        MovimientoStock movB = buildMovimiento(200L, buildProducto(2L), buildAlmacen(20L), 4, LocalDateTime.now());
        MovimientoStock movA = buildMovimiento(150L, buildProducto(1L), buildAlmacen(10L), 3, LocalDateTime.now());

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(movB, movA));

        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(1L, 10L))
                .thenReturn(Optional.of(new StockAlmacen()));
        when(stockAlmacenRepository.findByProductoIdAndAlmacenIdForUpdate(2L, 20L))
                .thenReturn(Optional.of(new StockAlmacen()));
        when(stockAlmacenRepository.save(any(StockAlmacen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.confirmarPendientesInventario(new InventarioConfirmarRequest());

        InOrder inOrder = inOrder(stockAlmacenRepository);
        inOrder.verify(stockAlmacenRepository).findByProductoIdAndAlmacenIdForUpdate(1L, 10L);
        inOrder.verify(stockAlmacenRepository).findByProductoIdAndAlmacenIdForUpdate(2L, 20L);
    }

    @Test
    void confirmarPendientesInventario_fueraVentanaBloquea() {
        MovimientoStock mov = buildMovimiento(20L, buildProducto(3L), buildAlmacen(3L),
                3, LocalDateTime.now().minusDays(10));

        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of(mov));

        InventarioConfirmarRequest request = new InventarioConfirmarRequest();
        request.setDias(1);
        InventarioConfirmarResponse response = service.confirmarPendientesInventario(request);

        assertEquals(1, response.getTotalPendientes());
        assertEquals(0, response.getAprobados());
        assertTrue(response.getErrores() > 0);
        verify(stockAlmacenRepository, never()).save(any());
        verify(movimientoStockRepository, never()).save(any());
    }

    @Test
    void confirmarPendientesInventario_sinPendientesNoHaceNada() {
        when(movimientoStockRepository.findByTipoMovimientoIdAndEstadoForUpdate(
                eq(TIPO_MOVIMIENTO_INVENTARIO), eq(EstadoMovimiento.PENDIENTE)))
                .thenReturn(List.of());

        InventarioConfirmarResponse response = service.confirmarPendientesInventario(new InventarioConfirmarRequest());

        assertEquals(0, response.getTotalPendientes());
        assertEquals(0, response.getAprobados());
        assertEquals(0, response.getErrores());
        assertEquals("No hay inventarios pendientes", response.getMensaje());
        verify(stockAlmacenRepository, never()).save(any());
        verify(movimientoStockRepository, never()).save(any());
    }

    private MovimientoStock buildMovimiento(Long id, Producto producto, Almacen almacen,
            Integer stockAcumulado, LocalDateTime fechaMovimiento) {
        MovimientoStock mov = new MovimientoStock();
        mov.setId(id);
        mov.setProducto(producto);
        mov.setAlmacen(almacen);
        mov.setTipoMovimiento(buildTipoMovimiento());
        mov.setEstado(EstadoMovimiento.PENDIENTE);
        mov.setStockAcumulado(stockAcumulado);
        mov.setStockAnterior(0);
        mov.setCantidad(0);
        mov.setDireccion(DireccionMovimiento.ENTRADA);
        mov.setFechaMovimiento(fechaMovimiento);
        return mov;
    }

    private TipoMovimiento buildTipoMovimiento() {
        TipoMovimiento tipo = new TipoMovimiento();
        tipo.setId(TIPO_MOVIMIENTO_INVENTARIO);
        return tipo;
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
        return almacen;
    }

    private StockAlmacen buildStock(Producto producto, Almacen almacen, int stock) {
        StockAlmacen stockAlmacen = new StockAlmacen();
        stockAlmacen.setProducto(producto);
        stockAlmacen.setAlmacen(almacen);
        stockAlmacen.setStock(stock);
        return stockAlmacen;
    }
}
