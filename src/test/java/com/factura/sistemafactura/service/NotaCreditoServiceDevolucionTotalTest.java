package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.ModoNota;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoDetalleRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.service.facturacion.NotaCreditoService;
import com.factura.sistemafactura.service.facturacion.SeriesService;
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaCreditoServiceDevolucionTotalTest {

    private NotaCreditoRepository notaCreditoRepository;
    private ComprobanteVentaRepository comprobanteVentaRepository;
    private ProductoRepository productoRepository;
    private SeriesService seriesService;
    private MovimientoStockService movimientoStockService;
    private MovimientoStockRepository movimientoStockRepository;
    private NotaCreditoDetalleRepository notaCreditoDetalleRepository;
    private TipoMovimientoRepository tipoMovimientoRepository;
    private UsuarioRepository usuarioRepository;
    private AlmacenRepository almacenRepository;
    private NotaSunatService notaSunatService;
    private NotaCreditoService service;

    @BeforeEach
    void setUp() {
        notaCreditoRepository = mock(NotaCreditoRepository.class);
        comprobanteVentaRepository = mock(ComprobanteVentaRepository.class);
        productoRepository = mock(ProductoRepository.class);
        seriesService = mock(SeriesService.class);
        movimientoStockService = mock(MovimientoStockService.class);
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        notaCreditoDetalleRepository = mock(NotaCreditoDetalleRepository.class);
        tipoMovimientoRepository = mock(TipoMovimientoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        almacenRepository = mock(AlmacenRepository.class);
        notaSunatService = mock(NotaSunatService.class);

        service = new NotaCreditoService(
                notaCreditoRepository,
                comprobanteVentaRepository,
                productoRepository,
                seriesService,
                movimientoStockService,
                movimientoStockRepository,
                notaCreditoDetalleRepository,
                tipoMovimientoRepository,
                usuarioRepository,
                almacenRepository,
                notaSunatService);

        when(tipoMovimientoRepository.existsById(5L)).thenReturn(true);
        when(tipoMovimientoRepository.existsById(6L)).thenReturn(true);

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
    void guardaNc06BorradorCopiaComprobante() {
        ComprobanteVenta comp = buildComprobante(10L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(100L);
            return nota;
        });

        NotaRequest request = buildRequest(10L);
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();

        assertEquals("06", saved.getMotivoCodigo());
        assertEquals(ModoNota.GLOBAL, saved.getModo());
        assertEquals(Boolean.TRUE, saved.getAfectaStock());
        assertEquals(comp.getSubtotal(), saved.getSubtotal());
        assertEquals(comp.getIgv(), saved.getIgv());
        assertEquals(comp.getTotal(), saved.getTotal());
        assertEquals(1, saved.getDetalles().size());
        NotaCreditoDetalle det = saved.getDetalles().get(0);
        ComprobanteVentaDetalle original = comp.getDetalles().get(0);
        assertEquals(original.getCantidad(), det.getCantidad());
        assertEquals(original.getPrecioUnitario(), det.getPrecioUnitario());
        assertEquals(original.getSubtotalItem(), det.getSubtotalItem());
        assertEquals(original.getIgvItem(), det.getIgvItem());
        assertEquals(original.getTotalItem(), det.getTotalItem());
    }

    @Test
    void alAceptarNc06AnulaComprobanteYDevuelveStock() {
        ComprobanteVenta comp = buildComprobante(20L);
        NotaCredito nota = buildNotaCredito(200L, comp);
        nota.setSunatEstado(SunatEstado.PENDIENTE);

        when(notaCreditoRepository.findById(200L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(20L)).thenReturn(Optional.of(comp));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(nota)).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoId(200L, 6L)).thenReturn(false);
        when(movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoId(20L, 6L)).thenReturn(false);
        when(movimientoStockRepository.findByComprobanteVentaId(20L)).thenReturn(List.of());
        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(99L);
        kardex.setEstado("APROBADO");
        when(movimientoStockService.registrarMovimiento(any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(99L)).thenReturn(Optional.of(new MovimientoStock()));

        service.enviarSunat(200L);

        ArgumentCaptor<ComprobanteVenta> captor = ArgumentCaptor.forClass(ComprobanteVenta.class);
        verify(comprobanteVentaRepository).save(captor.capture());
        assertEquals(EstadoComprobanteVenta.ANULADO_POR_NC, captor.getValue().getEstado());
        verify(movimientoStockService, times(1)).registrarMovimiento(any());
    }

    @Test
    void idempotenciaMovimientoStockAlAceptarNc06() {
        ComprobanteVenta comp1 = buildComprobante(30L);
        ComprobanteVenta comp2 = buildComprobante(30L);
        NotaCredito nota1 = buildNotaCredito(300L, comp1);
        NotaCredito nota2 = buildNotaCredito(300L, comp2);
        nota1.setSunatEstado(SunatEstado.PENDIENTE);
        nota2.setSunatEstado(SunatEstado.ACEPTADA);

        when(notaCreditoRepository.findById(300L)).thenReturn(Optional.of(nota1), Optional.of(nota2));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(30L))
                .thenReturn(Optional.of(comp1), Optional.of(comp2));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(any(NotaCredito.class))).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoId(300L, 6L))
                .thenReturn(false, false);
        when(movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoId(30L, 6L))
                .thenReturn(false, true);
        when(movimientoStockRepository.findByComprobanteVentaId(30L)).thenReturn(List.of());
        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(99L);
        kardex.setEstado("APROBADO");
        when(movimientoStockService.registrarMovimiento(any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(99L)).thenReturn(Optional.of(new MovimientoStock()));

        service.enviarSunat(300L);
        service.enviarSunat(300L);

        verify(movimientoStockService, times(1)).registrarMovimiento(any());
    }

    private NotaRequest buildRequest(Long comprobanteId) {
        NotaDetalleRequest det = new NotaDetalleRequest();
        det.setProductoId(1L);
        det.setDescripcion("Detalle modificado");
        det.setCantidad(99);
        det.setPrecioUnitario(new BigDecimal("999.00"));

        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo("06");
        request.setMotivoDescripcion("Devolución total");
        request.setDetalles(List.of(det));
        return request;
    }

    private ComprobanteVenta buildComprobante(Long id) {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(id);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSubtotal(new BigDecimal("100.00"));
        comp.setIgv(new BigDecimal("18.00"));
        comp.setTotal(new BigDecimal("118.00"));
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        comp.setAlmacen(almacen);

        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto A");
        ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
        det.setComprobanteVenta(comp);
        det.setProducto(producto);
        det.setCantidad(2);
        det.setPrecioUnitario(new BigDecimal("50.00"));
        det.setSubtotalItem(new BigDecimal("100.00"));
        det.setIgvItem(new BigDecimal("18.00"));
        det.setTotalItem(new BigDecimal("118.00"));
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(new BigDecimal("100.00"));

        comp.setDetalles(List.of(det));
        return comp;
    }

    private NotaCredito buildNotaCredito(Long id, ComprobanteVenta comp) {
        Producto producto = new Producto();
        producto.setId(5L);
        producto.setNombre("Producto");
        producto.setCodigoInventario("P-1");

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(producto);
        det.setCantidad(1);

        NotaCredito nota = new NotaCredito();
        nota.setId(id);
        nota.setComprobanteVenta(comp);
        nota.setMotivoCodigo("06");
        nota.setModo(ModoNota.GLOBAL);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(new BigDecimal("100.00"));
        nota.setIgv(new BigDecimal("18.00"));
        nota.setTotal(new BigDecimal("118.00"));
        nota.setDetalles(List.of(det));
        return nota;
    }
}
