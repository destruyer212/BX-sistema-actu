package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaCreditoServiceDescuentoGlobalTest {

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

        when(seriesService.siguienteActivo(any()))
                .thenReturn(new NumeroDocumento("NC04", 1, "NC04-00000001"));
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
    void guardaNc04ConDetalleUnicoYTotalesCorrectos() {
        ComprobanteVenta comp = buildComprobante(10L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(100L);
            return nota;
        });

        NotaRequest request = buildRequest(10L, new BigDecimal("100.00"));
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();

        assertEquals("04", saved.getMotivoCodigo());
        assertEquals(ModoNota.GLOBAL, saved.getModo());
        assertEquals(Boolean.FALSE, saved.getAfectaStock());
        assertEquals(new BigDecimal("84.75"), saved.getSubtotal());
        assertEquals(new BigDecimal("15.25"), saved.getIgv());
        assertEquals(new BigDecimal("100.00"), saved.getTotal());
        assertEquals(1, saved.getDetalles().size());
        NotaCreditoDetalle det = saved.getDetalles().get(0);
        assertEquals(1, det.getCantidad());
        assertEquals(new BigDecimal("100.00"), det.getPrecioUnitario());
        assertEquals(new BigDecimal("84.75"), det.getSubtotalItem());
        assertEquals(new BigDecimal("15.25"), det.getIgvItem());
        assertEquals(new BigDecimal("100.00"), det.getTotalItem());
    }

    @Test
    void rechazaDescuentoCero() {
        ComprobanteVenta comp = buildComprobante(11L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(11L)).thenReturn(Optional.of(comp));

        NotaRequest request = buildRequest(11L, BigDecimal.ZERO);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("El descuento debe ser mayor a cero", ex.getMessage());
    }

    @Test
    void rechazaDescuentoMayorAlTotal() {
        ComprobanteVenta comp = buildComprobante(12L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(12L)).thenReturn(Optional.of(comp));

        NotaRequest request = buildRequest(12L, new BigDecimal("200.00"));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("El descuento no puede superar el total del comprobante", ex.getMessage());
    }

    @Test
    void nc04AceptadaNoAnulaComprobanteNiStock() {
        ComprobanteVenta comp = buildComprobante(20L);
        NotaCredito nota = buildNotaCredito(200L, comp);

        when(notaCreditoRepository.findById(200L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(20L)).thenReturn(Optional.of(comp));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(nota)).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.enviarSunat(200L);

        verify(comprobanteVentaRepository, never()).save(any(ComprobanteVenta.class));
        verify(movimientoStockService, never()).registrarMovimiento(any());
    }

    private NotaRequest buildRequest(Long comprobanteId, BigDecimal descuentoTotal) {
        NotaDetalleRequest det = new NotaDetalleRequest();
        det.setDescripcion("DESCUENTO GLOBAL");
        det.setCantidad(1);
        det.setPrecioUnitario(descuentoTotal);
        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo("04");
        request.setMotivoDescripcion("Descuento global");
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
        producto.setId(99L);
        producto.setNombre("Producto Test");
        ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
        det.setComprobanteVenta(comp);
        det.setProducto(producto);
        det.setCantidad(1);
        det.setPrecioUnitario(new BigDecimal("100.00"));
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
        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setCantidad(1);
        det.setDescripcion("DESCUENTO GLOBAL");
        det.setSubtotalItem(new BigDecimal("84.75"));
        det.setIgvItem(new BigDecimal("15.25"));
        det.setTotalItem(new BigDecimal("100.00"));
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(true);
        det.setPrecioUnitario(new BigDecimal("100.00"));
        det.setTotal(new BigDecimal("84.75"));

        NotaCredito nota = new NotaCredito();
        nota.setId(id);
        nota.setComprobanteVenta(comp);
        nota.setMotivoCodigo("04");
        nota.setModo(ModoNota.GLOBAL);
        nota.setAfectaStock(false);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(new BigDecimal("84.75"));
        nota.setIgv(new BigDecimal("15.25"));
        nota.setTotal(new BigDecimal("100.00"));
        nota.setDetalles(List.of(det));
        return nota;
    }
}
