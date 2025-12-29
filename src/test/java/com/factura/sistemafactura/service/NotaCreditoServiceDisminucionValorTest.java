package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.Producto;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaCreditoServiceDisminucionValorTest {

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
    void guardaNc09ConDisminucionPorItem() {
        ComprobanteVenta comp = buildComprobante(10L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(100L);
            return nota;
        });

        NotaRequest request = buildRequest(10L, new BigDecimal("11.80"), BigDecimal.ZERO);
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();

        assertEquals("09", saved.getMotivoCodigo());
        assertEquals(ModoNota.ITEM, saved.getModo());
        assertEquals(Boolean.FALSE, saved.getAfectaStock());
        assertEquals(new BigDecimal("10.00"), saved.getSubtotal());
        assertEquals(new BigDecimal("1.80"), saved.getIgv());
        assertEquals(new BigDecimal("11.80"), saved.getTotal());
        assertEquals(1, saved.getDetalles().size());
        NotaCreditoDetalle det = saved.getDetalles().get(0);
        assertEquals(new BigDecimal("5.00"), det.getPrecioUnitario());
        assertEquals(new BigDecimal("10.00"), det.getSubtotalItem());
        assertEquals(new BigDecimal("1.80"), det.getIgvItem());
        assertEquals(new BigDecimal("11.80"), det.getTotalItem());
    }

    @Test
    void rechazaNc09SinDisminucion() {
        ComprobanteVenta comp = buildComprobante(11L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(11L)).thenReturn(Optional.of(comp));

        NotaRequest request = buildRequest(11L, BigDecimal.ZERO, BigDecimal.ZERO);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("Debe ingresar al menos una disminucion de valor por item.", ex.getMessage());
    }

    @Test
    void rechazaNc09DisminucionMayorAlTotal() {
        ComprobanteVenta comp = buildComprobante(12L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(12L)).thenReturn(Optional.of(comp));

        NotaRequest request = buildRequest(12L, new BigDecimal("200.00"), BigDecimal.ZERO);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("La disminucion supera el total original del producto 1", ex.getMessage());
    }

    private NotaRequest buildRequest(Long comprobanteId, BigDecimal disminucionProd1, BigDecimal disminucionProd2) {
        NotaDetalleRequest det1 = new NotaDetalleRequest();
        det1.setProductoId(1L);
        det1.setDescripcion("Producto A");
        det1.setCantidad(2);
        det1.setPrecioUnitario(disminucionProd1);

        NotaDetalleRequest det2 = new NotaDetalleRequest();
        det2.setProductoId(2L);
        det2.setDescripcion("Producto B");
        det2.setCantidad(1);
        det2.setPrecioUnitario(disminucionProd2);

        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo("09");
        request.setMotivoDescripcion("Disminucion de valor");
        request.setDetalles(List.of(det1, det2));
        return request;
    }

    private ComprobanteVenta buildComprobante(Long id) {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(id);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSubtotal(new BigDecimal("130.00"));
        comp.setIgv(new BigDecimal("23.40"));
        comp.setTotal(new BigDecimal("153.40"));
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        comp.setAlmacen(almacen);

        Producto producto1 = new Producto();
        producto1.setId(1L);
        producto1.setNombre("Producto A");
        ComprobanteVentaDetalle det1 = new ComprobanteVentaDetalle();
        det1.setComprobanteVenta(comp);
        det1.setProducto(producto1);
        det1.setCantidad(2);
        det1.setPrecioUnitario(new BigDecimal("50.00"));
        det1.setSubtotalItem(new BigDecimal("100.00"));
        det1.setIgvItem(new BigDecimal("18.00"));
        det1.setTotalItem(new BigDecimal("118.00"));
        det1.setIgvPorcentaje(new BigDecimal("18.00"));
        det1.setPrecioIncluyeIgv(false);
        det1.setTotal(new BigDecimal("100.00"));

        Producto producto2 = new Producto();
        producto2.setId(2L);
        producto2.setNombre("Producto B");
        ComprobanteVentaDetalle det2 = new ComprobanteVentaDetalle();
        det2.setComprobanteVenta(comp);
        det2.setProducto(producto2);
        det2.setCantidad(1);
        det2.setPrecioUnitario(new BigDecimal("30.00"));
        det2.setSubtotalItem(new BigDecimal("30.00"));
        det2.setIgvItem(new BigDecimal("5.40"));
        det2.setTotalItem(new BigDecimal("35.40"));
        det2.setIgvPorcentaje(new BigDecimal("18.00"));
        det2.setPrecioIncluyeIgv(false);
        det2.setTotal(new BigDecimal("30.00"));

        comp.setDetalles(List.of(det1, det2));
        return comp;
    }
}
