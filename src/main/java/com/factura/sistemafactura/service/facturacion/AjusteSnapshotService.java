package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AjusteSnapshotService {

    public void aplicarSnapshotAjuste(ComprobanteVenta comp, NotaPedido nota) {
        if (comp == null || nota == null) {
            return;
        }
        comp.setAjusteTipo(nota.getAjusteTipo());
        comp.setAjusteForma(nota.getAjusteForma());
        comp.setAjusteValor(nota.getAjusteValor());
        comp.setAjusteMonto(nota.getAjusteMonto() != null ? nota.getAjusteMonto() : BigDecimal.ZERO);
        comp.setSubtotal(nota.getSubtotal());
        comp.setIgv(nota.getIgv());
        comp.setTotal(nota.getTotal());
    }
}
