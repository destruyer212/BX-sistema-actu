package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.deudas.GenerarDeudaRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoAplicacionRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoRequest;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.facturacion.ComprobanteCuota;
import com.factura.sistemafactura.entity.facturacion.ComprobantePago;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.repository.facturacion.ComprobanteCuotaRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobantePagoDetalleRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobantePagoRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.facturacion.DeudasService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class DeudasServiceTest {

    private ComprobanteCuotaRepository comprobanteCuotaRepository;
    private ComprobantePagoRepository comprobantePagoRepository;
    private ComprobantePagoDetalleRepository comprobantePagoDetalleRepository;
    private ClienteRepository clienteRepository;
    private ComprobanteVentaRepository comprobanteVentaRepository;
    private UsuarioRepository usuarioRepository;
    private DeudasService service;

    @BeforeEach
    void setUp() {
        comprobanteCuotaRepository = mock(ComprobanteCuotaRepository.class);
        comprobantePagoRepository = mock(ComprobantePagoRepository.class);
        comprobantePagoDetalleRepository = mock(ComprobantePagoDetalleRepository.class);
        clienteRepository = mock(ClienteRepository.class);
        comprobanteVentaRepository = mock(ComprobanteVentaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);

        service = new DeudasService(
                comprobanteCuotaRepository,
                comprobantePagoRepository,
                comprobantePagoDetalleRepository,
                clienteRepository,
                comprobanteVentaRepository,
                usuarioRepository,
                new ObjectMapper());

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
    void generarDeudaCreaCuotasYSumaExacta() {
        ComprobanteVenta comprobante = buildComprobante(10L, new BigDecimal("100.00"));
        when(comprobanteVentaRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(comprobante));
        when(comprobanteCuotaRepository.existsByComprobanteId(10L)).thenReturn(false);
        when(comprobanteCuotaRepository.saveAll(any())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            List<ComprobanteCuota> cuotas = invocation.getArgument(0);
            long id = 1L;
            for (ComprobanteCuota cuota : cuotas) {
                cuota.setId(id++);
            }
            return cuotas;
        });

        GenerarDeudaRequest request = new GenerarDeudaRequest();
        request.setNroCuotas(3);
        request.setFrecuenciaDias(30);
        request.setFechaPrimerVencimiento(LocalDate.now().plusDays(30));

        var response = service.generarDeuda(10L, request);

        assertNotNull(response);
        assertEquals(3, response.getCuotas().size());
        BigDecimal suma = response.getCuotas().stream()
                .map(c -> c.getMonto() != null ? c.getMonto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
        assertEquals(new BigDecimal("100.00"), suma);
        assertEquals(new BigDecimal("100.00"), response.getResumen().getTotal().setScale(2));
        assertEquals(3, response.getResumen().getCantPendientes());
        assertEquals(Integer.valueOf(3), comprobante.getCuotas());
    }

    @Test
    void generarDeudaBloqueaSegundaVez() {
        ComprobanteVenta comprobante = buildComprobante(11L, new BigDecimal("50.00"));
        when(comprobanteVentaRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(comprobante));
        when(comprobanteCuotaRepository.existsByComprobanteId(11L)).thenReturn(true);

        GenerarDeudaRequest request = new GenerarDeudaRequest();
        request.setNroCuotas(2);
        request.setFrecuenciaDias(15);
        request.setFechaPrimerVencimiento(LocalDate.now().plusDays(15));

        assertThrows(ConflictException.class, () -> service.generarDeuda(11L, request));
        verify(comprobanteCuotaRepository, never()).saveAll(any());
    }

    @Test
    void registrarPagoActualizaMontoPagadoYEstado() {
        Cliente cliente = new Cliente();
        cliente.setId(5L);
        ComprobanteVenta comprobante = buildComprobante(20L, new BigDecimal("50.00"));
        comprobante.setCliente(cliente);

        ComprobanteCuota cuota = new ComprobanteCuota();
        cuota.setId(1L);
        cuota.setComprobante(comprobante);
        cuota.setNroCuota(1);
        cuota.setMonto(new BigDecimal("50.00"));
        cuota.setMontoPagado(new BigDecimal("0.00"));
        cuota.setEstado(EstadoComprobanteCuota.PENDIENTE);
        cuota.setFechaVencimiento(LocalDate.now().plusDays(30));

        when(comprobanteVentaRepository.findById(20L)).thenReturn(Optional.of(comprobante));
        when(comprobantePagoRepository.existsByReferenciaBanco("REF-001")).thenReturn(false);
        when(comprobanteCuotaRepository.findByComprobanteIdOrderByNroCuotaAscForUpdate(20L))
                .thenReturn(List.of(cuota));
        when(comprobanteCuotaRepository.findByComprobanteIdOrderByNroCuotaAsc(20L))
                .thenReturn(List.of(cuota));
        when(comprobantePagoRepository.save(any(ComprobantePago.class))).thenAnswer(invocation -> {
            ComprobantePago pago = invocation.getArgument(0);
            pago.setId(99L);
            return pago;
        });

        RegistrarPagoRequest request = new RegistrarPagoRequest();
        request.setClienteId(5L);
        request.setComprobanteId(20L);
        request.setMontoTotal(new BigDecimal("50.00"));
        request.setReferenciaBanco("REF-001");
        PagoAplicacionRequest aplicacion = new PagoAplicacionRequest();
        aplicacion.setCuotaId(1L);
        aplicacion.setMontoAplicado(new BigDecimal("50.00"));
        request.setDetalle(List.of(aplicacion));

        service.registrarPago(request);

        ArgumentCaptor<List<ComprobanteCuota>> captor = ArgumentCaptor.forClass(List.class);
        verify(comprobanteCuotaRepository, atLeastOnce()).saveAll(captor.capture());
        ComprobanteCuota actualizada = captor.getValue().get(0);
        assertEquals(new BigDecimal("50.00"), actualizada.getMontoPagado().setScale(2));
        assertEquals(EstadoComprobanteCuota.PAGADA, actualizada.getEstado());
    }

    private ComprobanteVenta buildComprobante(Long id, BigDecimal total) {
        ComprobanteVenta comprobante = new ComprobanteVenta();
        comprobante.setId(id);
        comprobante.setEstado(EstadoComprobanteVenta.EMITIDA);
        comprobante.setSunatEstado(SunatEstado.ACEPTADA);
        comprobante.setFormaPago(FormaPagoComprobante.CREDITO);
        comprobante.setTotal(total);
        comprobante.setSubtotal(total);
        comprobante.setIgv(BigDecimal.ZERO);
        return comprobante;
    }
}
