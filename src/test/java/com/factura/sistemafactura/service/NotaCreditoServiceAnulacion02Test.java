package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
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
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaCreditoServiceAnulacion02Test {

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
                .thenReturn(new NumeroDocumento("NC02", 1, "NC02-00000001"));
        when(tipoMovimientoRepository.existsById(5L)).thenReturn(true);
        when(tipoMovimientoRepository.existsById(6L)).thenReturn(true);

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        CustomUserDetails principal = new CustomUserDetails(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));

        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
                anyLong(), eq("01"), eq(EstadoComprobanteNota.EMITIDA), eq(SunatEstado.ACEPTADA), any()))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstadoExcludingId(
                anyLong(), eq("02"), eq(EstadoComprobanteNota.EMITIDA), eq(SunatEstado.ACEPTADA), any()))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                anyLong(), eq("01"), anyList(), anyList(), any()))
                .thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                anyLong(), eq("02"), anyList(), anyList(), any()))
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
    void bloqueaSegundaNc02CuandoExisteNc02EnBorrador() {
        ComprobanteVenta comp = buildComprobante(11L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(11L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                eq(11L), eq("02"), anyList(), anyList(), isNull()))
                .thenReturn(true);

        NotaRequest request = buildRequest(11L, "02");

        ConflictException ex = assertThrows(ConflictException.class, () -> service.guardarBorrador(request));
        assertEquals("No se puede generar nota de crédito: existe una NC 02 en proceso para este comprobante.",
                ex.getMessage());

        NotaCredito borrador = new NotaCredito();
        borrador.setId(110L);
        borrador.setEstado(EstadoComprobanteNota.BORRADOR);
        borrador.setDetalles(new ArrayList<>());
        when(notaCreditoRepository.findById(110L)).thenReturn(Optional.of(borrador));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoInOrSunatEstadoInExcludingId(
                eq(11L), eq("02"), anyList(), anyList(), eq(110L)))
                .thenReturn(false);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotaRequest editRequest = buildRequest(11L, "02");
        editRequest.setId(110L);
        assertDoesNotThrow(() -> service.guardarBorrador(editRequest));
    }

    @Test
    void bloqueaEmitirNc02SiExisteOtraNcEmitidaOAceptada() {
        ComprobanteVenta comp = buildComprobante(12L);
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(12L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndEstadoInOrSunatEstadoInExcludingId(
                eq(12L), anyList(), anyList(), isNull()))
                .thenReturn(true);

        NotaRequest request = buildRequest(12L, "02");

        ConflictException ex = assertThrows(ConflictException.class, () -> service.emitir(request));
        assertEquals("No se puede emitir NC02: ya existe otra NC emitida/aceptada para este comprobante.",
                ex.getMessage());
    }

    @Test
    void alAceptarNc02MarcaComprobanteYBloqueaBaja() {
        ComprobanteVenta comp = buildComprobante(20L);
        NotaCredito nota = buildNotaCreditoAceptada(200L, comp, "02");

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
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                20L, "02", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA))
                .thenReturn(true);

        IllegalStateException exBaja = assertThrows(IllegalStateException.class,
                () -> bajaService.enviarBaja(20L, "Baja por NC", null));
        assertEquals("No se puede dar de baja: el comprobante ya fue anulado por NC 02 aceptada.", exBaja.getMessage());
    }

    @Test
    void idempotenciaMovimientoStockAlAceptarNc02() {
        ComprobanteVenta comp1 = buildComprobante(30L);
        ComprobanteVenta comp2 = buildComprobante(30L);
        NotaCredito nota1 = buildNotaCreditoAceptada(300L, comp1, "02");
        NotaCredito nota2 = buildNotaCreditoAceptada(300L, comp2, "02");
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

    @Test
    void aplicaStockRealUnaSolaVezAlAceptarNc02() {
        Map<Long, MovimientoStock> movimientos = new HashMap<>();
        FakeMovimientoStockService fakeStockService = new FakeMovimientoStockService(movimientos);
        MovimientoStockRepository movRepo = mock(MovimientoStockRepository.class);
        when(movRepo.existsByNotaCreditoIdAndTipoMovimientoId(anyLong(), eq(6L))).thenReturn(false);
        when(movRepo.existsByComprobanteVentaIdAndTipoMovimientoId(anyLong(), eq(6L))).thenReturn(false);
        when(movRepo.findByComprobanteVentaId(anyLong())).thenReturn(List.of());
        when(movRepo.findById(anyLong())).thenAnswer(inv -> Optional.ofNullable(movimientos.get(inv.getArgument(0))));
        when(movRepo.save(any(MovimientoStock.class))).thenAnswer(invocation -> {
            MovimientoStock mov = invocation.getArgument(0);
            movimientos.put(mov.getId(), mov);
            return mov;
        });

        NotaCreditoService localService = new NotaCreditoService(
                notaCreditoRepository,
                comprobanteVentaRepository,
                productoRepository,
                seriesService,
                fakeStockService,
                movRepo,
                notaCreditoDetalleRepository,
                tipoMovimientoRepository,
                usuarioRepository,
                almacenRepository,
                notaSunatService);

        ComprobanteVenta comp1 = buildComprobante(40L);
        ComprobanteVenta comp2 = buildComprobante(40L);
        NotaCredito nota1 = buildNotaCreditoAceptada(400L, comp1, "02");
        NotaCredito nota2 = buildNotaCreditoAceptada(400L, comp2, "02");
        nota1.setSunatEstado(SunatEstado.PENDIENTE);
        nota2.setSunatEstado(SunatEstado.ACEPTADA);

        when(notaCreditoRepository.findById(400L)).thenReturn(Optional.of(nota1), Optional.of(nota2));
        when(comprobanteVentaRepository.findWithDetallesByIdForUpdate(40L)).thenReturn(Optional.of(comp1), Optional.of(comp2));
        NotaSunatService.SunatNotaResultado resultado = mock(NotaSunatService.SunatNotaResultado.class);
        when(resultado.getSunatEstado()).thenReturn(SunatEstado.ACEPTADA);
        when(notaSunatService.enviarNotaCredito(any(NotaCredito.class))).thenReturn(resultado);
        when(notaCreditoRepository.save(any(NotaCredito.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Long productoId = comp1.getDetalles().get(0).getProducto().getId();
        Long almacenId = comp1.getAlmacen().getId();
        fakeStockService.setStock(productoId, almacenId, 10);
        int stockInicial = fakeStockService.getStock(productoId, almacenId);

        localService.enviarSunat(400L);
        int stockDespues = fakeStockService.getStock(productoId, almacenId);
        assertEquals(stockInicial + comp1.getDetalles().get(0).getCantidad(), stockDespues);

        localService.enviarSunat(400L);
        assertEquals(stockDespues, fakeStockService.getStock(productoId, almacenId));
        assertEquals(1, movimientos.size());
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
        producto.setId(5L);
        producto.setNombre("Producto");
        producto.setCodigoInventario("P-1");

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

    private NotaCredito buildNotaCreditoAceptada(Long id, ComprobanteVenta comp, String motivo) {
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
        nota.setMotivoCodigo(motivo);
        nota.setModo(ModoNota.GLOBAL);
        nota.setEstado(EstadoComprobanteNota.EMITIDA);
        nota.setSubtotal(new BigDecimal("100.00"));
        nota.setIgv(new BigDecimal("18.00"));
        nota.setTotal(new BigDecimal("118.00"));
        nota.setDetalles(List.of(det));
        return nota;
    }

    private static final class FakeMovimientoStockService implements MovimientoStockService {
        private final Map<Long, MovimientoStock> movimientos;
        private final Map<String, Integer> stock = new HashMap<>();
        private long seq = 1L;

        private FakeMovimientoStockService(Map<Long, MovimientoStock> movimientos) {
            this.movimientos = movimientos;
        }

        void setStock(Long productoId, Long almacenId, int value) {
            stock.put(key(productoId, almacenId), value);
        }

        int getStock(Long productoId, Long almacenId) {
            return stock.getOrDefault(key(productoId, almacenId), 0);
        }

        @Override
        public KardexMovimientoResponse registrarMovimiento(MovimientoRequest request) {
            long id = seq++;
            MovimientoStock mov = new MovimientoStock();
            mov.setId(id);
            Producto producto = new Producto();
            producto.setId(request.getProductoId());
            mov.setProducto(producto);
            Almacen almacen = new Almacen();
            almacen.setId(request.getAlmacenId());
            mov.setAlmacen(almacen);
            mov.setCantidad(request.getCantidad());
            TipoMovimiento tipo = new TipoMovimiento();
            tipo.setId(request.getTipoMovimientoId());
            mov.setTipoMovimiento(tipo);
            mov.setEstado(EstadoMovimiento.PENDIENTE);
            movimientos.put(id, mov);

            KardexMovimientoResponse resp = new KardexMovimientoResponse();
            resp.setId(id);
            resp.setProductoId(request.getProductoId());
            resp.setAlmacenId(request.getAlmacenId());
            resp.setCantidad(request.getCantidad());
            resp.setEstado("PENDIENTE");
            resp.setStockAnterior(getStock(request.getProductoId(), request.getAlmacenId()));
            resp.setStockResultante(getStock(request.getProductoId(), request.getAlmacenId()));
            return resp;
        }

        @Override
        public KardexMovimientoResponse aprobarMovimiento(Long movimientoId, String motivoAprobacion) {
            MovimientoStock mov = movimientos.get(movimientoId);
            String key = key(mov.getProducto().getId(), mov.getAlmacen().getId());
            int stockAnterior = stock.getOrDefault(key, 0);
            int stockNuevo = stockAnterior + (mov.getCantidad() != null ? mov.getCantidad() : 0);
            stock.put(key, stockNuevo);
            mov.setStockAnterior(stockAnterior);
            mov.setStockAcumulado(stockNuevo);
            mov.setEstado(EstadoMovimiento.APROBADO);

            KardexMovimientoResponse resp = new KardexMovimientoResponse();
            resp.setId(movimientoId);
            resp.setProductoId(mov.getProducto().getId());
            resp.setAlmacenId(mov.getAlmacen().getId());
            resp.setCantidad(mov.getCantidad());
            resp.setEstado("APROBADO");
            resp.setStockAnterior(stockAnterior);
            resp.setStockResultante(stockNuevo);
            return resp;
        }

        @Override
        public KardexMovimientoResponse cancelarMovimiento(Long movimientoId, String motivoCancelacion) {
            throw new UnsupportedOperationException("No requerido");
        }

        @Override
        public Page<KardexMovimientoResponse> listar(String texto, Long almacenId, java.time.LocalDate fechaInicio,
                java.time.LocalDate fechaFin, EstadoMovimiento estado, Pageable pageable) {
            return Page.empty();
        }

        @Override
        public List<String> listarComprobantes(Long movimientoId) {
            return List.of();
        }

        private String key(Long productoId, Long almacenId) {
            return productoId + ":" + almacenId;
        }
    }
}
