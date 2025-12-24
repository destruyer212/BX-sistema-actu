package com.factura.sistemafactura.dto.personas.clientes;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import java.util.ArrayList;
import java.util.List;

public class ClienteCatalogosResponse {

    private List<CatalogoItemResponse> tiposCliente = new ArrayList<>();
    private List<CatalogoItemResponse> tiposPersona = new ArrayList<>();
    private List<CatalogoItemResponse> tiposDocumento = new ArrayList<>();

    public List<CatalogoItemResponse> getTiposCliente() {
        return tiposCliente;
    }

    public void setTiposCliente(List<CatalogoItemResponse> tiposCliente) {
        this.tiposCliente = tiposCliente;
    }

    public List<CatalogoItemResponse> getTiposPersona() {
        return tiposPersona;
    }

    public void setTiposPersona(List<CatalogoItemResponse> tiposPersona) {
        this.tiposPersona = tiposPersona;
    }

    public List<CatalogoItemResponse> getTiposDocumento() {
        return tiposDocumento;
    }

    public void setTiposDocumento(List<CatalogoItemResponse> tiposDocumento) {
        this.tiposDocumento = tiposDocumento;
    }
}
