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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaCreditoServiceCorreccionDescripcionTest {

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
                .thenReturn(new NumeroDocumento("NC03", 1, "NC03-00000001"));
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
    void guardaNc03ConTotalesCeroYDescripcionCorregida() {
        ComprobanteVenta comp = buildComprobante(10L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(100L);
            return nota;
        });

        NotaRequest request = buildRequest(10L, "03", "Descripcion corregida", comp);
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();

        assertEquals("03", saved.getMotivoCodigo());
        assertEquals(ModoNota.ITEM, saved.getModo());
        assertEquals(Boolean.FALSE, saved.getAfectaStock());
        assertEquals(0, saved.getSubtotal().compareTo(BigDecimal.ZERO));
        assertEquals(0, saved.getIgv().compareTo(BigDecimal.ZERO));
        assertEquals(0, saved.getTotal().compareTo(BigDecimal.ZERO));
        assertNotNull(saved.getDetalles());
        assertEquals(1, saved.getDetalles().size());
        NotaCreditoDetalle det = saved.getDetalles().get(0);
        assertEquals("Descripcion corregida", det.getDescripcion());
        assertEquals(comp.getDetalles().get(0).getCantidad(), det.getCantidad());
        assertEquals(comp.getDetalles().get(0).getPrecioUnitario(), det.getPrecioUnitario());
        assertEquals(0, det.getSubtotalItem().compareTo(BigDecimal.ZERO));
        assertEquals(0, det.getIgvItem().compareTo(BigDecimal.ZERO));
        assertEquals(0, det.getTotalItem().compareTo(BigDecimal.ZERO));
    }

    @Test
    void rechazaNc03SiCambiaCantidad() {
        ComprobanteVenta comp = buildComprobante(11L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(11L)).thenReturn(Optional.of(comp));

        NotaRequest request = buildRequest(11L, "03", "Descripcion corregida", comp);
        request.getDetalles().get(0).setCantidad(comp.getDetalles().get(0).getCantidad() + 1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("No se permite modificar la cantidad del producto " + comp.getDetalles().get(0).getProducto().getId(),
                ex.getMessage());
    }

    @Test
    void rechazaNc03SiProductoNoPertenece() {
        ComprobanteVenta comp = buildComprobante(12L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(12L)).thenReturn(Optional.of(comp));

        NotaDetalleRequest det = new NotaDetalleRequest();
        det.setProductoId(999L);
        det.setDescripcion("Descripcion corregida");
        det.setCantidad(1);
        det.setPrecioUnitario(new BigDecimal("10.00"));
        NotaRequest request = new NotaRequest();
        request.setComprobanteId(12L);
        request.setMotivoCodigo("03");
        request.setMotivoDescripcion("Motivo");
        request.setDetalles(List.of(det));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardarBorrador(request));
        assertEquals("Producto no pertenece al comprobante: 999", ex.getMessage());
    }

    @Test
    void nc03AceptadaNoAnulaComprobanteNiStock() {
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

    private NotaRequest buildRequest(Long comprobanteId, String motivoCodigo, String descripcionNueva, ComprobanteVenta comp) {
        NotaDetalleRequest det = new NotaDetalleRequest();
        det.setProductoId(comp.getDetalles().get(0).getProducto().getId());
        det.setDescripcion(descripcionNueva);
        det.setCantidad(comp.getDetalles().get(0).getCantidad());
        det.setPrecioUnitario(comp.getDetalles().get(0).getPrecioUnitario());
        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo(motivoCodigo);
        request.setMotivoDescripcion("Motivo");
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
        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(comp.getDetalles().get(0).getProducto());
        det.setCantidad(comp.getDetalles().get(0).getCantidad());
        det.setDescripcion("Descripcion corregida");
        det.setSubtotalItem(BigDecimal.ZERO);
        det.setIgvItem(BigDecimal.ZERO);
        det.setTotalItem(BigDecimal.ZERO);
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(false);
        det.setPrecioUnitario(comp.getDetalles().get(0).getPrecioUnitario());
        det.setTotal(BigDecimal.ZERO);

        NotaCredito nota = new NotaCredito();
        nota.setId(id);
        nota.setComprobanteVenta(comp);
        nota.setMotivoCodigo("03");
        nota.setModo(ModoNota.ITEM);
        nota.setAfectaStock(false);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(BigDecimal.ZERO);
        nota.setIgv(BigDecimal.ZERO);
        nota.setTotal(BigDecimal.ZERO);
        nota.setDetalles(List.of(det));
        return nota;
    }
}
