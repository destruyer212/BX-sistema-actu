package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatEvidenceKeyResolver;
import com.factura.sistemafactura.service.sunat.SunatEvidenceWriter;
import com.factura.sistemafactura.sunat.client.SunatSoapClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ComprobanteBajaSunatServiceTest {

    private ComprobanteVentaRepository comprobanteVentaRepository;
    private NotaCreditoRepository notaCreditoRepository;
    private MovimientoStockRepository movimientoStockRepository;
    private MovimientoStockService movimientoStockService;
    private UsuarioRepository usuarioRepository;
    private SunatProperties sunatProperties;
    private SunatEvidenceWriter evidenceWriter;
    private SunatEvidenceKeyResolver evidenceKeyResolver;
    private ComprobanteBajaSunatService service;

    @BeforeEach
    void setUp() {
        comprobanteVentaRepository = mock(ComprobanteVentaRepository.class);
        notaCreditoRepository = mock(NotaCreditoRepository.class);
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        movimientoStockService = mock(MovimientoStockService.class);
        usuarioRepository = mock(UsuarioRepository.class);
        sunatProperties = mock(SunatProperties.class);
        evidenceWriter = mock(SunatEvidenceWriter.class);
        evidenceKeyResolver = mock(SunatEvidenceKeyResolver.class);

        EmisorProperties emisorProperties = new EmisorProperties();
        emisorProperties.setRuc("20600099999");
        emisorProperties.setRazonSocial("EMISOR TEST");

        service = new ComprobanteBajaSunatService(
                comprobanteVentaRepository,
                notaCreditoRepository,
                movimientoStockRepository,
                movimientoStockService,
                usuarioRepository,
                sunatProperties,
                emisorProperties,
                evidenceWriter,
                evidenceKeyResolver);

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        CustomUserDetails principal = new CustomUserDetails(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));

        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                anyLong(), eq("01"), any(), eq(SunatEstado.ACEPTADA))).thenReturn(false);
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                anyLong(), eq("02"), any(), eq(SunatEstado.ACEPTADA))).thenReturn(false);
        when(sunatProperties.isMock()).thenReturn(true);
        when(sunatProperties.getRuc()).thenReturn("20600099999");
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bajaAceptadaGuardaMotivoEnMovimiento() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(10L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
        comp.setSunatBajaTicket("TCK123");
        comp.setMotivoBaja("Cliente solicita baja");
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setNumero("F001-00000010");

        Producto prod = new Producto();
        prod.setId(100L);
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        TipoMovimiento tipoVenta = new TipoMovimiento();
        tipoVenta.setId(5L);
        MovimientoStock movVenta = new MovimientoStock();
        movVenta.setProducto(prod);
        movVenta.setAlmacen(almacen);
        movVenta.setTipoMovimiento(tipoVenta);
        movVenta.setEstado(EstadoMovimiento.APROBADO);
        movVenta.setCantidad(2);

        when(comprobanteVentaRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(comp));
        when(movimientoStockRepository.findByComprobanteVentaId(10L)).thenReturn(List.of(movVenta));
        when(movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(
                10L, 6L, 100L, 1L)).thenReturn(false);
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenReturn(comp);

        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(99L);
        when(movimientoStockService.registrarMovimiento(any(MovimientoRequest.class))).thenReturn(kardex);
        when(movimientoStockService.aprobarMovimiento(eq(99L), any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(99L)).thenReturn(Optional.of(new MovimientoStock()));

        ArgumentCaptor<MovimientoRequest> captor = ArgumentCaptor.forClass(MovimientoRequest.class);
        assertDoesNotThrow(() -> service.consultarBaja(10L));

        verify(movimientoStockService).registrarMovimiento(captor.capture());
        MovimientoRequest req = captor.getValue();
        assertEquals("BAJA SUNAT", req.getMotivo());
        assertEquals("BAJA SUNAT: Cliente solicita baja", req.getDetalle());
        assertEquals(EstadoComprobanteVenta.ANULADO_POR_BAJA, comp.getEstado());
    }

    @Test
    void bajaIdempotenteNoDuplicaMovimientos() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(11L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
        comp.setSunatBajaTicket("TCK456");

        Producto prod = new Producto();
        prod.setId(100L);
        Almacen almacen = new Almacen();
        almacen.setId(1L);
        TipoMovimiento tipoVenta = new TipoMovimiento();
        tipoVenta.setId(5L);
        MovimientoStock movVenta = new MovimientoStock();
        movVenta.setProducto(prod);
        movVenta.setAlmacen(almacen);
        movVenta.setTipoMovimiento(tipoVenta);
        movVenta.setEstado(EstadoMovimiento.APROBADO);
        movVenta.setCantidad(1);

        when(comprobanteVentaRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(comp));
        when(movimientoStockRepository.findByComprobanteVentaId(11L)).thenReturn(List.of(movVenta));
        when(movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(
                11L, 6L, 100L, 1L)).thenReturn(false);
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenReturn(comp);

        KardexMovimientoResponse kardex = new KardexMovimientoResponse();
        kardex.setId(120L);
        when(movimientoStockService.registrarMovimiento(any(MovimientoRequest.class))).thenReturn(kardex);
        when(movimientoStockService.aprobarMovimiento(eq(120L), any())).thenReturn(kardex);
        when(movimientoStockRepository.findById(120L)).thenReturn(Optional.of(new MovimientoStock()));

        assertDoesNotThrow(() -> service.consultarBaja(11L));
        assertDoesNotThrow(() -> service.consultarBaja(11L));
        verify(movimientoStockService, times(1)).registrarMovimiento(any(MovimientoRequest.class));
    }

    @Test
    void bajaRechazadaNoCambiaEstado() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(12L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
        comp.setSunatBajaTicket("TCK789");

        when(comprobanteVentaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(comp));

        ComprobanteBajaSunatService rechazoService = new ComprobanteBajaSunatService(
                comprobanteVentaRepository,
                notaCreditoRepository,
                movimientoStockRepository,
                movimientoStockService,
                usuarioRepository,
                sunatProperties,
                new EmisorProperties(),
                evidenceWriter,
                evidenceKeyResolver) {
            @Override
            protected SunatSoapClient.SoapStatusResult consultarEstadoSunat(String traceId, String ticket) {
                return new SunatSoapClient.SoapStatusResult("99", "Rechazado", null, null, null);
            }
        };

        assertDoesNotThrow(() -> rechazoService.consultarBaja(12L));
        assertEquals(EstadoComprobanteVenta.EMITIDA, comp.getEstado());
        verify(movimientoStockService, never()).registrarMovimiento(any(MovimientoRequest.class));
    }

    @Test
    void enviarBajaBloqueaSiNcAceptada() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(20L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSerie("F001");
        comp.setCorrelativo(10);

        when(comprobanteVentaRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(comp));
        when(notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                20L, "01", any(), eq(SunatEstado.ACEPTADA))).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.enviarBaja(20L, "Motivo válido", null));
        assertEquals("No se puede dar de baja: el comprobante ya fue anulado por NC 01 aceptada.", ex.getMessage());
    }

    @Test
    void enviarBajaNoGuardaEvidencia() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(30L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSerie("F001");
        comp.setCorrelativo(30);
        comp.setTipo(TipoComprobanteVenta.FACTURA);

        when(comprobanteVentaRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(comp));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenReturn(comp);

        assertDoesNotThrow(() -> service.enviarBaja(30L, "Motivo valido", "01"));
        verifyNoInteractions(evidenceWriter);
    }

    @Test
    void consultarBajaAceptadaGuardaEvidencia() {
        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setId(40L);
        comp.setEstado(EstadoComprobanteVenta.EMITIDA);
        comp.setSunatEstado(SunatEstado.ACEPTADA);
        comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
        comp.setSunatBajaTicket("TCK-40");
        comp.setMotivoBaja("Motivo de baja");
        comp.setSunatBajaMotivoCodigo("01");
        comp.setSerie("F001");
        comp.setCorrelativo(40);
        comp.setTipo(TipoComprobanteVenta.FACTURA);

        when(comprobanteVentaRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(comp));
        when(comprobanteVentaRepository.save(any(ComprobanteVenta.class))).thenReturn(comp);

        EmisorProperties emisor = new EmisorProperties();
        emisor.setRuc("20600099999");
        emisor.setRazonSocial("EMISOR TEST");
        ComprobanteBajaSunatService aceptaService = new ComprobanteBajaSunatService(
                comprobanteVentaRepository,
                notaCreditoRepository,
                movimientoStockRepository,
                movimientoStockService,
                usuarioRepository,
                sunatProperties,
                emisor,
                evidenceWriter,
                evidenceKeyResolver) {
            @Override
            protected SunatSoapClient.SoapStatusResult consultarEstadoSunat(String traceId, String ticket) {
                return new SunatSoapClient.SoapStatusResult("0", "Aceptado", new byte[] {1, 2, 3}, null, null);
            }
        };

        assertDoesNotThrow(() -> aceptaService.consultarBaja(40L));
        verify(evidenceWriter, times(1)).saveIfAccepted(any(), eq("baja"), any(), eq(true), any(), any(), any(), any());
    }
}
