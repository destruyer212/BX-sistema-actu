package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotaCreditoServiceDevolucionItemTest {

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
    void nc07AceptadaRegistraStockIdempotente() {
        ComprobanteVenta comp1 = buildComprobante(10L);
        ComprobanteVenta comp2 = buildComprobante(10L);
        NotaCredito nota1 = buildNotaCreditoPendiente(100L, comp1);
        NotaCredito nota2 = buildNotaCreditoPendiente(100L, comp2);

        when(notaCreditoRepository.findById(100L)).thenReturn(Optional.of(nota1), Optional.of(nota2));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L))
                .thenReturn(Optional.of(comp1), Optional.of(comp2));
        when(movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoId(100L, 6L))
                .thenReturn(false, true);
        when(movimientoStockRepository.findByComprobanteVentaId(10L))
                .thenReturn(List.of(buildMovimientoSalida(comp1.getDetalles().get(0).getProducto())));

        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(any(NotaCredito.class))).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(55L);
        kardex.setEstado("APROBADO");
        when(movimientoStockService.registrarMovimiento(any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(55L)).thenReturn(Optional.of(new MovimientoStock()));

        service.enviarSunat(100L);
        service.enviarSunat(100L);

        verify(movimientoStockService, times(1)).registrarMovimiento(any());
    }

    @Test
    void nc07IgnoraPrecioRequestYUsaComprobante() {
        ComprobanteVenta comp = buildComprobante(20L);
        Producto producto = comp.getDetalles().get(0).getProducto();

        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(20L)).thenReturn(Optional.of(comp));
        when(productoRepository.findById(producto.getId())).thenReturn(Optional.of(producto));
        when(notaCreditoDetalleRepository.sumDevueltoAceptadoPorProducto(20L)).thenReturn(List.of());
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(200L);
            return nota;
        });

        NotaRequest request = buildRequest(20L, producto.getId(), new BigDecimal("999.00"), 1);
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();
        NotaCreditoDetalle det = saved.getDetalles().get(0);

        assertEquals(comp.getDetalles().get(0).getPrecioUnitario(), det.getPrecioUnitario());
        assertEquals(new BigDecimal("100.00"), det.getSubtotalItem());
        assertEquals(new BigDecimal("18.00"), det.getIgvItem());
        assertEquals(new BigDecimal("118.00"), det.getTotalItem());
    }

    @Test
    void nc07CalculaTotalesConPrecioIncluyeIgv() {
        ComprobanteVenta comp = buildComprobante(30L, true);
        Producto producto = comp.getDetalles().get(0).getProducto();

        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(30L)).thenReturn(Optional.of(comp));
        when(productoRepository.findById(producto.getId())).thenReturn(Optional.of(producto));
        when(notaCreditoDetalleRepository.sumDevueltoAceptadoPorProducto(30L)).thenReturn(List.of());
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(300L);
            return nota;
        });

        NotaRequest request = buildRequest(30L, producto.getId(), new BigDecimal("999.00"), 1);
        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();
        NotaCreditoDetalle det = saved.getDetalles().get(0);

        assertEquals(new BigDecimal("100.00"), det.getPrecioUnitario());
        assertEquals(new BigDecimal("84.75"), det.getSubtotalItem());
        assertEquals(new BigDecimal("15.25"), det.getIgvItem());
        assertEquals(new BigDecimal("100.00"), det.getTotalItem());
    }

    private NotaRequest buildRequest(Long comprobanteId, Long productoId, BigDecimal precioUnitario, int cantidad) {
        NotaDetalleRequest detalle = new NotaDetalleRequest();
        detalle.setProductoId(productoId);
        detalle.setDescripcion("Devolución");
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(precioUnitario);

        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo("07");
        request.setMotivoDescripcion("Motivo devolución por ítem");
        request.setDetalles(List.of(detalle));
        return request;
    }

    private ComprobanteVenta buildComprobante(Long id) {
        return buildComprobante(id, false);
    }

    private ComprobanteVenta buildComprobante(Long id, boolean precioIncluyeIgv) {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(id);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        if (precioIncluyeIgv) {
            comp.setSubtotal(new BigDecimal("169.49"));
            comp.setIgv(new BigDecimal("30.51"));
            comp.setTotal(new BigDecimal("200.00"));
        } else {
            comp.setSubtotal(new BigDecimal("200.00"));
            comp.setIgv(new BigDecimal("36.00"));
            comp.setTotal(new BigDecimal("236.00"));
        }
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        comp.setAlmacen(almacen);

        Producto producto = new Producto();
        producto.setId(5L);
        producto.setNombre("Producto NC07");
        ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
        det.setComprobanteVenta(comp);
        det.setProducto(producto);
        det.setCantidad(2);
        det.setPrecioUnitario(new BigDecimal("100.00"));
        if (precioIncluyeIgv) {
            det.setSubtotalItem(new BigDecimal("169.49"));
            det.setIgvItem(new BigDecimal("30.51"));
            det.setTotalItem(new BigDecimal("200.00"));
        } else {
            det.setSubtotalItem(new BigDecimal("200.00"));
            det.setIgvItem(new BigDecimal("36.00"));
            det.setTotalItem(new BigDecimal("236.00"));
        }
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(precioIncluyeIgv);
        det.setTotal(precioIncluyeIgv ? new BigDecimal("169.49") : new BigDecimal("200.00"));
        comp.setDetalles(List.of(det));
        return comp;
    }

    private NotaCredito buildNotaCreditoPendiente(Long id, ComprobanteVenta comp) {
        Producto producto = comp.getDetalles().get(0).getProducto();
        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(producto);
        det.setCantidad(1);

        NotaCredito nota = new NotaCredito();
        nota.setId(id);
        nota.setComprobanteVenta(comp);
        nota.setMotivoCodigo("07");
        nota.setModo(ModoNota.ITEM);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSunatEstado(SunatEstado.PENDIENTE);
        nota.setDetalles(List.of(det));
        return nota;
    }

    private MovimientoStock buildMovimientoSalida(Producto producto) {
        MovimientoStock mov = new MovimientoStock();
        mov.setId(1L);
        mov.setEstado(EstadoMovimiento.APROBADO);
        TipoMovimiento tipoMovimiento = new TipoMovimiento();
        tipoMovimiento.setId(5L);
        mov.setTipoMovimiento(tipoMovimiento);
        mov.setFechaMovimiento(LocalDateTime.now());
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        almacen.setNombre("Principal");
        mov.setAlmacen(almacen);
        mov.setProducto(producto);
        mov.setCantidad(2);
        return mov;
    }
}
