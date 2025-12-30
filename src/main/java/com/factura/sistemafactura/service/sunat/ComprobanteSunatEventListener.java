package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.event.ComprobanteSunatEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ComprobanteSunatEventListener {

    private static final Logger log = LoggerFactory.getLogger(ComprobanteSunatEventListener.class);
    private final ComprobanteSunatService comprobanteSunatService;

    public ComprobanteSunatEventListener(ComprobanteSunatService comprobanteSunatService) {
        this.comprobanteSunatService = comprobanteSunatService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviarSunat(ComprobanteSunatEvent event) {
        if (event == null || event.getComprobanteId() == null) {
            return;
        }
        try {
            comprobanteSunatService.enviarSunat(event.getComprobanteId());
        } catch (Exception ex) {
            String accion = event.getAccion() != null ? event.getAccion() : "ENVIO";
            log.error("[SUNAT_EVENT] Error enviando comprobante {} ({})",
                    event.getComprobanteId(),
                    accion,
                    ex);
        }
    }
}
