package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.event.ComprobanteSunatEvent;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class ComprobanteSunatReenvioService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Duration REENVIO_COOLDOWN = Duration.ofMinutes(2);

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ComprobanteSunatReenvioService(ComprobanteVentaRepository comprobanteVentaRepository,
            ApplicationEventPublisher eventPublisher) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void reenviarSunat(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Comprobante no encontrado");
        }
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("El comprobante debe estar EMITIDA");
        }
        SunatEstado estado = comp.getSunatEstado();
        if (estado == SunatEstado.ACEPTADA) {
            throw new IllegalStateException("El comprobante ya fue aceptado por SUNAT");
        }
        if (estado == SunatEstado.PENDIENTE && esEnvioReciente(comp.getFechaEnvioSunat())) {
            long minutos = Math.max(1, REENVIO_COOLDOWN.toMinutes());
            throw new IllegalStateException("El comprobante ya fue enviado recientemente a SUNAT. Espere "
                    + minutos + " min para reintentar.");
        }
        comp.setSunatEstado(SunatEstado.PENDIENTE);
        comp.setSunatMensaje(null);
        comprobanteVentaRepository.save(comp);
        eventPublisher.publishEvent(new ComprobanteSunatEvent(comp.getId(), "REENVIAR"));
    }

    private boolean esEnvioReciente(LocalDateTime fechaEnvio) {
        if (fechaEnvio == null) {
            return false;
        }
        LocalDateTime limite = LocalDateTime.now(ZONA_LIMA).minus(REENVIO_COOLDOWN);
        return fechaEnvio.isAfter(limite);
    }
}
