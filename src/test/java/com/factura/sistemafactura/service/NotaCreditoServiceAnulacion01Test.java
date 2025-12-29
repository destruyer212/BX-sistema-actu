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
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoDetalleRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatEvidenceKeyResolver;
import com.factura.sistemafactura.service.sunat.SunatEvidenceWriter;
import com.factura.sistemafactura.service.facturacion.NotaCreditoService;
import com.factura.sistemafactura.service.facturacion.SeriesService;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class NotaCreditoServiceAnulacion01Test {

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
                .thenReturn(new NumeroDocumento("NC01", 1, "NC01-00000001"));
        when(tipoMovimientoRepository.existsById(5L)).thenReturn(true);
        when(tipoMovimientoRepository.existsById(6L)).thenReturn(true);

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        CustomUserDetails principal = new CustomUserDetails(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));

        when(notaCreditoRepository.findByComprobanteVentaIdAndMotivoCodigo(anyLong(), eq("01")))
                .thenReturn(List.of());
        when(notaCreditoRepository.findByComprobanteVentaId(anyLong()))
                .thenReturn(List.of());
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                anyLong(), eq("01"), eq(EstadoComprobanteNota.EMITIDA), eq(SunatEstado.ACEPTADA)))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
                anyLong(), eq("01"), eq(EstadoComprobanteNota.EMITIDA), eq(SunatEstado.ACEPTADA), any()))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                anyLong(), eq("01"), anyList(), anyList(), any()))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndEstadoInOrSunatEstadoInExcludingId(
                anyLong(), anyList(), anyList(), any()))
                .thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void creaNc01BorradorCuandoNoExisteOtraNc01() {
        ComprobanteVenta comp = buildComprobante(10L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(100L);
            return nota;
        });

        NotaRequest request = buildRequest(10L, "01");
        var response = service.guardarBorrador(request);

        assertNotNull(response.getId());
        assertEquals("BORRADOR", response.getEstado());
        assertEquals("01", response.getMotivoCodigo());
    }

    @Test
    void nc01IgnoraDetallesDelRequestYUsaComprobante() {
        ComprobanteVenta comp = buildComprobante(14L);
        ComprobanteVentaDetalle detComp = comp.getDetalles().get(0);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(14L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> {
            NotaCredito nota = invocation.getArgument(0);
            nota.setId(140L);
            return nota;
        });

        NotaDetalleRequest detReq = new NotaDetalleRequest();
        detReq.setProductoId(detComp.getProducto().getId());
        detReq.setDescripcion("Cambio");
        detReq.setCantidad(99);
        detReq.setPrecioUnitario(new BigDecimal("999.00"));

        NotaRequest request = buildRequest(14L, "01");
        request.setDetalles(List.of(detReq));

        service.guardarBorrador(request);

        ArgumentCaptor<NotaCredito> captor = ArgumentCaptor.forClass(NotaCredito.class);
        verify(notaCreditoRepository).save(captor.capture());
        NotaCredito saved = captor.getValue();
        assertEquals(comp.getSubtotal(), saved.getSubtotal());
        assertEquals(comp.getIgv(), saved.getIgv());
        assertEquals(comp.getTotal(), saved.getTotal());
        assertEquals(1, saved.getDetalles().size());
        NotaCreditoDetalle savedDet = saved.getDetalles().get(0);
        assertEquals(detComp.getCantidad(), savedDet.getCantidad());
        assertEquals(detComp.getPrecioUnitario(), savedDet.getPrecioUnitario());
        assertEquals(detComp.getSubtotalItem(), savedDet.getSubtotalItem());
        assertEquals(detComp.getIgvItem(), savedDet.getIgvItem());
        assertEquals(detComp.getTotalItem(), savedDet.getTotalItem());
    }

    @Test
    void bloqueaEmitirNc01SiExisteOtraNcEmitidaOAceptada() {
        ComprobanteVenta comp = buildComprobante(13L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(13L)).thenReturn(Optional.of(comp));

        when(notaCreditoRepository.existsByComprobanteVentaIdAndEstadoInOrSunatEstadoInExcludingId(
                eq(13L), anyList(), anyList(), isNull()))
                .thenReturn(true);

        NotaRequest request = buildRequest(13L, "01");

        ConflictException ex = assertThrows(ConflictException.class, () -> service.emitir(request));
        assertEquals("No se puede emitir NC01: ya existe otra NC emitida/aceptada para este comprobante.",
                ex.getMessage());
    }

    @Test
    void bloqueaEmitirSegundaNc01CuandoExisteNc01EnBorrador() {
        ComprobanteVenta comp = buildComprobante(11L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(11L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                eq(11L), eq("01"), anyList(), anyList(), isNull()))
                .thenReturn(true);

        NotaRequest request = buildRequest(11L, "01");

        ConflictException ex = assertThrows(ConflictException.class, () -> service.emitir(request));
        assertEquals("No se puede generar nota de crédito: existe una NC 01 en proceso para este comprobante.",
                ex.getMessage());

        NotaCredito borrador = new NotaCredito();
        borrador.setId(110L);
        borrador.setEstado(EstadoComprobanteNota.BORRADOR);
        borrador.setDetalles(new java.util.ArrayList<>());
        when(notaCreditoRepository.findById(110L)).thenReturn(Optional.of(borrador));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                eq(11L), eq("01"), anyList(), anyList(), eq(110L)))
                .thenReturn(false);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotaRequest editRequest = buildRequest(11L, "01");
        editRequest.setId(110L);
        assertDoesNotThrow(() -> service.emitir(editRequest));
    }

    @Test
    void bloqueaCrearOtraNcCuandoExisteNc01EmitidaPendiente() {
        ComprobanteVenta comp = buildComprobante(12L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(12L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                eq(12L), eq("01"), anyList(), anyList(), isNull()))
                .thenReturn(true);

        NotaRequest request = buildRequest(12L, "06");

        ConflictException ex = assertThrows(ConflictException.class, () -> service.guardarBorrador(request));
        assertEquals("No se puede generar nota de crédito: existe una NC 01 en proceso para este comprobante.",
                ex.getMessage());
    }

    @Test
    void alAceptarNc01MarcaComprobanteYBloqueaOtraNcYBaja() {
        ComprobanteVenta comp = buildComprobante(20L);
        NotaCredito nota = new NotaCredito();
        nota.setId(200L);
        nota.setComprobanteVenta(comp);
        nota.setMotivoCodigo("01");
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(new BigDecimal("100.00"));
        nota.setIgv(new BigDecimal("18.00"));
        nota.setTotal(new BigDecimal("118.00"));
        nota.setDetalles(Collections.emptyList());

        when(notaCreditoRepository.findById(200L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(20L)).thenReturn(Optional.of(comp));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(nota)).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoStockRepository.existsByNotaCreditoIdAndTipoMovimientoId(200L, 6L))
                .thenReturn(true);

        service.enviarSunat(200L);

        ArgumentCaptor<ComprobanteVenta> captor = ArgumentCaptor.forClass(ComprobanteVenta.class);
        verify(comprobanteVentaRepository).save(captor.capture());
        assertEquals(EstadoComprobanteVenta.ANULADO_POR_NC, captor.getValue().getEstado());

        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
                20L, "01", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA, null))
                .thenReturn(true);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(20L)).thenReturn(Optional.of(comp));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.guardarBorrador(buildRequest(20L, "02")));
        assertEquals("No se puede generar nota de crédito: el comprobante ya fue anulado por NC 01 aceptada.",
                ex.getMessage());

        SunatProperties sunatProperties = mock(SunatProperties.class);
        when(sunatProperties.isMock()).thenReturn(true);
        when(sunatProperties.getRuc()).thenReturn("20600099999");
        EmisorProperties emisorProperties = new EmisorProperties();
        emisorProperties.setRuc("20600099999");
        emisorProperties.setRazonSocial("EMISOR TEST");
        SunatEvidenceWriter evidenceWriter = mock(SunatEvidenceWriter.class);
        SunatEvidenceKeyResolver evidenceKeyResolver = mock(SunatEvidenceKeyResolver.class);
        ComprobanteBajaSunatService bajaService = new ComprobanteBajaSunatService(
                comprobanteVentaRepository,
                notaCreditoRepository,
                movimientoStockRepository,
                mock(MovimientoStockService.class),
                usuarioRepository,
                sunatProperties,
                emisorProperties,
                evidenceWriter,
                evidenceKeyResolver);

        when(comprobanteVentaRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(comp));

        IllegalStateException exBaja = assertThrows(IllegalStateException.class,
                () -> bajaService.enviarBaja(20L, "Baja por NC", null));
        // El mensaje puede variar en forma, pero debe indicar la anulación por NC.
        assertTrue(exBaja.getMessage().contains("anulado por NC"));
    }

    @Test
    void nc07AceptadaNoCambiaEstadoComprobante() {
        ComprobanteVenta comp = buildComprobante(21L);
        NotaCredito nota = buildNotaCreditoAceptada(210L, comp);
        nota.setMotivoCodigo("07");
        nota.setSunatEstado(SunatEstado.PENDIENTE);

        when(notaCreditoRepository.findById(210L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(21L)).thenReturn(Optional.of(comp));
        MovimientoStock venta = new MovimientoStock();
        venta.setId(10L);
        venta.setEstado(EstadoMovimiento.APROBADO);
        TipoMovimiento tipoMovimiento = new TipoMovimiento();
        tipoMovimiento.setId(5L);
        venta.setTipoMovimiento(tipoMovimiento);
        venta.setFechaMovimiento(LocalDateTime.now());
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        almacen.setNombre("Principal");
        venta.setAlmacen(almacen);
        Producto prodVenta = new Producto();
        prodVenta.setId(5L);
        venta.setProducto(prodVenta);
        venta.setCantidad(1);
        when(movimientoStockRepository.findByComprobanteVentaId(21L)).thenReturn(List.of(venta));
        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(99L);
        kardex.setEstado("APROBADO");
        when(movimientoStockService.registrarMovimiento(any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(99L)).thenReturn(Optional.of(new MovimientoStock()));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(nota)).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.enviarSunat(210L);

        verify(comprobanteVentaRepository, never()).save(any(ComprobanteVenta.class));
        assertEquals(EstadoComprobanteVenta.EMITIDA, comp.getEstado());
    }

    @Test
    void nc01PendienteNoCambiaEstadoComprobante() {
        ComprobanteVenta comp = buildComprobante(22L);
        NotaCredito nota = buildNotaCreditoAceptada(220L, comp);
        nota.setMotivoCodigo("01");
        nota.setSunatEstado(SunatEstado.PENDIENTE);

        when(notaCreditoRepository.findById(220L)).thenReturn(Optional.of(nota));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(22L)).thenReturn(Optional.of(comp));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.PENDIENTE);
        when(notaSunatService.enviarNotaCredito(nota)).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.enviarSunat(220L);

        verify(comprobanteVentaRepository, never()).save(any(ComprobanteVenta.class));
        assertEquals(EstadoComprobanteVenta.EMITIDA, comp.getEstado());
    }

    @Test
    void idempotenciaMovimientoStockAlAceptarNc01() {
        ComprobanteVenta comp1 = buildComprobante(30L);
        ComprobanteVenta comp2 = buildComprobante(30L);
        NotaCredito nota1 = buildNotaCreditoAceptada(300L, comp1);
        NotaCredito nota2 = buildNotaCreditoAceptada(300L, comp2);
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

    private NotaRequest buildRequest(Long comprobanteId, String motivoCodigo) {
        NotaDetalleRequest det = new NotaDetalleRequest();
        det.setDescripcion("Anulacion");
        det.setCantidad(1);
        det.setPrecioUnitario(new BigDecimal("100.00"));

        NotaRequest request = new NotaRequest();
        request.setComprobanteId(comprobanteId);
        request.setMotivoCodigo(motivoCodigo);
        request.setMotivoDescripcion("Motivo");
        request.setModo(ModoNota.GLOBAL);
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

    private NotaCredito buildNotaCreditoAceptada(Long id, ComprobanteVenta comp) {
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
        nota.setMotivoCodigo("01");
        nota.setModo(ModoNota.GLOBAL);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(new BigDecimal("100.00"));
        nota.setIgv(new BigDecimal("18.00"));
        nota.setTotal(new BigDecimal("118.00"));
        nota.setDetalles(List.of(det));
        return nota;
    }
}
