package com.factura.sistemafactura.dto.facturacion.facturasantiguas;

import java.util.ArrayList;
import java.util.List;

public class FacturaAntiguaViewDTO {

    private FacturaAntiguaCabeceraDTO cabecera;
    private List<FacturaAntiguaDetalleDTO> detalles = new ArrayList<>();

    public FacturaAntiguaCabeceraDTO getCabecera() {
        return cabecera;
    }

    public void setCabecera(FacturaAntiguaCabeceraDTO cabecera) {
        this.cabecera = cabecera;
    }

    public List<FacturaAntiguaDetalleDTO> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<FacturaAntiguaDetalleDTO> detalles) {
        this.detalles = detalles;
    }
}
