package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteCuota;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.OrigenDeuda;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.facturacion.ComprobanteCuotaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ComprobanteCuotaGeneratorService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private static final Logger log = LoggerFactory.getLogger(ComprobanteCuotaGeneratorService.class);

    private final ComprobanteCuotaRepository comprobanteCuotaRepository;

    public ComprobanteCuotaGeneratorService(ComprobanteCuotaRepository comprobanteCuotaRepository) {
        this.comprobanteCuotaRepository = comprobanteCuotaRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generarSiAplica(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getId() == null) {
            return;
        }
        if (comprobante.getFormaPago() != FormaPagoComprobante.CREDITO) {
            return;
        }
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            return;
        }
        if (comprobante.getSunatEstado() != SunatEstado.ACEPTADA) {
            return;
        }
        long existentes = comprobanteCuotaRepository.countByComprobanteId(comprobante.getId());
        if (existentes > 0) {
            log.info("[CUOTAS_YA_EXISTEN] comprobanteId={} count={}", comprobante.getId(), existentes);
            return;
        }

        Integer countValue = comprobante.getCuotas();
        Integer daysBetween = comprobante.getFrecuenciaDias();
        LocalDate firstDueDate = comprobante.getFechaVencimiento();
        BigDecimal total = comprobante.getTotal() != null ? comprobante.getTotal() : ZERO;

        if (countValue == null || countValue <= 0 || firstDueDate == null || daysBetween == null) {
            log.warn("[CUOTAS_NO_GENERADAS] comprobanteId={} cuotas={} total={} firstDue={} freqDays={}",
                    comprobante.getId(), countValue, total, firstDueDate, daysBetween);
            return;
        }
        if (total.compareTo(ZERO) <= 0) {
            log.warn("[CUOTAS_NO_GENERADAS] comprobanteId={} cuotas={} total={} firstDue={} freqDays={}",
                    comprobante.getId(), countValue, total, firstDueDate, daysBetween);
            return;
        }

        Usuario creador = comprobante.getEmitidoPor() != null ? comprobante.getEmitidoPor() : comprobante.getUsuario();
        if (creador == null || creador.getId() == null) {
            log.warn("[CUOTAS_NO_GENERADAS] comprobanteId={} motivo=sin_creador", comprobante.getId());
            return;
        }

        BigDecimal base = total.divide(BigDecimal.valueOf(countValue), 2, RoundingMode.DOWN);
        BigDecimal sum = BigDecimal.ZERO;
        List<ComprobanteCuota> cuotas = new ArrayList<>();
        OrigenDeuda origenDeuda = resolverOrigenReal(comprobante);
        for (int i = 1; i <= countValue; i++) {
            BigDecimal amount = (i == countValue) ? total.subtract(sum) : base;
            sum = sum.add(amount);
            LocalDate dueDate = i == 1 ? firstDueDate : firstDueDate.plusDays((long) daysBetween * (i - 1));
            ComprobanteCuota cuota = new ComprobanteCuota();
            cuota.setComprobante(comprobante);
            cuota.setNroCuota(i);
            cuota.setFechaVencimiento(dueDate);
            cuota.setMonto(amount);
            cuota.setMontoPagado(ZERO);
            cuota.setEstado(EstadoComprobanteCuota.PENDIENTE);
            cuota.setOrigenDeuda(origenDeuda);
            cuota.setCreadoPor(crearReferenciaUsuario(creador.getId()));
            cuotas.add(cuota);
        }

        BigDecimal totalCuotas = sum.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalComprobante = total.setScale(2, RoundingMode.HALF_UP);
        if (totalCuotas.compareTo(totalComprobante) != 0) {
            log.warn("[CUOTAS_NO_GENERADAS] comprobanteId={} motivo=total_mismatch totalCuotas={} totalComp={}",
                    comprobante.getId(), totalCuotas, totalComprobante);
            return;
        }

        try {
            comprobanteCuotaRepository.saveAll(cuotas);
            log.info("[CUOTAS_GENERADAS] comprobanteId={} cuotas={} total={} firstDue={} freqDays={}",
                    comprobante.getId(), countValue, totalComprobante, firstDueDate, daysBetween);
        } catch (DataIntegrityViolationException ex) {
            log.warn("[CUOTAS_RACE] comprobanteId={} error={}", comprobante.getId(), ex.getMessage());
        }
    }

    private Usuario crearReferenciaUsuario(Long id) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private OrigenDeuda resolverOrigenReal(ComprobanteVenta comprobante) {
        TipoPagoComprobante tipoPago = comprobante != null ? comprobante.getTipoPago() : null;
        return tipoPago == TipoPagoComprobante.ABONOS ? OrigenDeuda.ABONOS : OrigenDeuda.LETRAS;
    }
}
