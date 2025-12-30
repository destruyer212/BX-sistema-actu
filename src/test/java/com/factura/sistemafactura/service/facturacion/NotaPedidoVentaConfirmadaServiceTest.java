package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoVentaConfirmadaResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalleAlmacen;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.personas.FuncionarioRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaPedidoVentaConfirmadaServiceTest {

    private NotaPedidoRepository notaPedidoRepository;
    private ClienteRepository clienteRepository;
    private ProductoRepository productoRepository;
    private UsuarioRepository usuarioRepository;
    private AlmacenRepository almacenRepository;
    private StockAlmacenRepository stockAlmacenRepository;
    private ComprobanteVentaRepository comprobanteVentaRepository;
    private MovimientoStockService movimientoStockService;
    private MovimientoStockRepository movimientoStockRepository;
    private FuncionarioRepository funcionarioRepository;
    private SeriesService seriesService;
    private ReceptorSnapshotService receptorSnapshotService;
    private AjusteSnapshotService ajusteSnapshotService;
    private NotaPedidoService service;

    @BeforeEach
    void setUp() {
        notaPedidoRepository = mock(NotaPedidoRepository.class);
        clienteRepository = mock(ClienteRepository.class);
        productoRepository = mock(ProductoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        almacenRepository = mock(AlmacenRepository.class);
        stockAlmacenRepository = mock(StockAlmacenRepository.class);
        comprobanteVentaRepository = mock(ComprobanteVentaRepository.class);
        movimientoStockService = mock(MovimientoStockService.class);
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        funcionarioRepository = mock(FuncionarioRepository.class);
        seriesService = mock(SeriesService.class);
        receptorSnapshotService = mock(ReceptorSnapshotService.class);
        ajusteSnapshotService = mock(AjusteSnapshotService.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

        service = new NotaPedidoService(
                notaPedidoRepository,
                clienteRepository,
                productoRepository,
                usuarioRepository,
                almacenRepository,
                stockAlmacenRepository,
                comprobanteVentaRepository,
                movimientoStockService,
                movimientoStockRepository,
                funcionarioRepository,
                seriesService,
                receptorSnapshotService,
                ajusteSnapshotService,
                eventPublisher
        );

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsuario("tester");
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
    void confirmarVenta_creaMovimientosYMarcaVenta() {
        NotaPedido nota = buildNotaPedido(10L, EstadoNotaPedido.CONFIRMADA, false);
        NotaPedidoDetalle detalle = buildDetalle(nota, 100L, 3, 5L);
        nota.setDetalles(List.of(detalle));

        when(notaPedidoRepository.findWithDetallesById(10L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(eq(10L), anyList())).thenReturn(false);

        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(99L);
        kardex.setEstado("PENDIENTE");
        when(movimientoStockService.registrarMovimiento(any(MovimientoRequest.class))).thenReturn(kardex);
        when(movimientoStockService.aprobarMovimiento(eq(99L), any(String.class))).thenReturn(kardex);

        MovimientoStock mov = new MovimientoStock();
        when(movimientoStockRepository.findById(99L)).thenReturn(Optional.of(mov));
        when(movimientoStockRepository.save(any(MovimientoStock.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(notaPedidoRepository.save(any(NotaPedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotaPedidoVentaConfirmadaResponse resp = service.confirmarVenta(10L, "Venta mostrador");

        assertEquals(10L, resp.getNotaPedidoId());
        assertEquals(true, resp.isVentaConfirmada());
        assertNotNull(resp.getFechaVentaConfirmada());
        assertEquals(1, resp.getMovimientosCreados());
        assertEquals(3, resp.getTotalUnidades());

        ArgumentCaptor<MovimientoRequest> reqCaptor = ArgumentCaptor.forClass(MovimientoRequest.class);
        verify(movimientoStockService).registrarMovimiento(reqCaptor.capture());
        MovimientoRequest req = reqCaptor.getValue();
        assertEquals(100L, req.getProductoId());
        assertEquals(5L, req.getAlmacenId());
        assertEquals(5L, req.getTipoMovimientoId());
        assertEquals(3, req.getCantidad());
        assertEquals(true, req.getSalida());

        ArgumentCaptor<MovimientoStock> movCaptor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientoStockRepository).save(movCaptor.capture());
        MovimientoStock guardado = movCaptor.getValue();
        assertEquals("NOTA_PEDIDO", guardado.getDocumentoTipo());
        assertEquals(10L, guardado.getDocumentoId());
    }

    @Test
    void cancelarSinVenta_noCreaMovimientos() {
        NotaPedido nota = buildNotaPedido(20L, EstadoNotaPedido.CONFIRMADA, false);
        when(notaPedidoRepository.findWithDetallesById(20L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(eq(20L), anyList())).thenReturn(false);
        when(notaPedidoRepository.save(any(NotaPedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.cancelar(20L, "Sin stock");

        assertEquals(EstadoNotaPedido.CANCELADA, nota.getEstado());
        assertEquals("Sin stock", nota.getMotivoCancelacion());
        verify(movimientoStockService, never()).registrarMovimiento(any());
    }

    @Test
    void cancelarConVenta_creaMovimientosEntrada() {
        NotaPedido nota = buildNotaPedido(30L, EstadoNotaPedido.CONFIRMADA, true);
        when(notaPedidoRepository.findWithDetallesById(30L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(eq(30L), anyList())).thenReturn(false);
        when(notaPedidoRepository.save(any(NotaPedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MovimientoStock salida = new MovimientoStock();
        Producto producto = new Producto();
        producto.setId(200L);
        Almacen almacen = new Almacen();
        almacen.setId(7L);
        salida.setProducto(producto);
        salida.setAlmacen(almacen);
        salida.setCantidad(4);
        TipoMovimiento tipo = new TipoMovimiento();
        tipo.setId(5L);
        salida.setTipoMovimiento(tipo);
        salida.setEstado(EstadoMovimiento.APROBADO);

        when(movimientoStockRepository.findByDocumentoTipoAndDocumentoIdAndTipoMovimientoIdAndEstado(
                eq("NOTA_PEDIDO"), eq(30L), eq(5L), eq(EstadoMovimiento.APROBADO)))
                .thenReturn(List.of(salida));

        AtomicLong idCounter = new AtomicLong(200L);
        when(movimientoStockService.registrarMovimiento(any(MovimientoRequest.class))).thenAnswer(invocation -> {
            KardexMovimientoResponse resp = new KardexMovimientoResponse();
            resp.setId(idCounter.getAndIncrement());
            resp.setEstado("PENDIENTE");
            return resp;
        });
        when(movimientoStockService.aprobarMovimiento(any(Long.class), any(String.class)))
                .thenAnswer(invocation -> new KardexMovimientoResponse());

        when(movimientoStockRepository.findById(any(Long.class))).thenAnswer(invocation -> Optional.of(new MovimientoStock()));
        when(movimientoStockRepository.save(any(MovimientoStock.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.cancelar(30L, "Cliente cancela");

        ArgumentCaptor<MovimientoRequest> reqCaptor = ArgumentCaptor.forClass(MovimientoRequest.class);
        verify(movimientoStockService).registrarMovimiento(reqCaptor.capture());
        MovimientoRequest req = reqCaptor.getValue();
        assertEquals(6L, req.getTipoMovimientoId());
        assertEquals(4, req.getCantidad());
        assertEquals(false, req.getSalida());
        assertEquals(200L, req.getProductoId());
        assertEquals(7L, req.getAlmacenId());
    }

    @Test
    void bloqueaSiComprobanteActivo() {
        NotaPedido nota = buildNotaPedido(40L, EstadoNotaPedido.CONFIRMADA, false);
        when(notaPedidoRepository.findWithDetallesById(40L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.existsByNotaPedidoIdAndEstadoIn(eq(40L), anyList())).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.confirmarVenta(40L, "Motivo"));
        assertThrows(IllegalStateException.class, () -> service.cancelar(40L, "Motivo"));

        verify(movimientoStockService, never()).registrarMovimiento(any());
    }

    private NotaPedido buildNotaPedido(Long id, EstadoNotaPedido estado, boolean ventaConfirmada) {
        NotaPedido nota = new NotaPedido();
        nota.setId(id);
        nota.setEstado(estado);
        nota.setVentaConfirmada(ventaConfirmada);
        return nota;
    }

    private NotaPedidoDetalle buildDetalle(NotaPedido nota, Long productoId, int cantidad, Long almacenId) {
        Producto producto = new Producto();
        producto.setId(productoId);

        Almacen almacen = new Almacen();
        almacen.setId(almacenId);
        almacen.setEstado("ACTIVO");

        NotaPedidoDetalle detalle = new NotaPedidoDetalle();
        detalle.setNotaPedido(nota);
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);

        NotaPedidoDetalleAlmacen retiro = new NotaPedidoDetalleAlmacen();
        retiro.setDetalle(detalle);
        retiro.setAlmacen(almacen);
        retiro.setCantidad(cantidad);

        detalle.setRetirosPorAlmacen(List.of(retiro));
        return detalle;
    }
}
