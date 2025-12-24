package com.factura.sistemafactura.dto.personas.proveedores;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import java.util.List;

public class ProveedorCatalogosResponse {

    private List<CatalogoItemResponse> tiposDocumento;
    private List<CatalogoItemResponse> tiposPersona;
    private List<CatalogoItemResponse> tiposProveedor;
    private List<CatalogoItemResponse> bancos;

    public List<CatalogoItemResponse> getTiposDocumento() {
        return tiposDocumento;
    }

    public void setTiposDocumento(List<CatalogoItemResponse> tiposDocumento) {
        this.tiposDocumento = tiposDocumento;
    }

    public List<CatalogoItemResponse> getTiposPersona() {
        return tiposPersona;
    }

    public void setTiposPersona(List<CatalogoItemResponse> tiposPersona) {
        this.tiposPersona = tiposPersona;
    }

    public List<CatalogoItemResponse> getTiposProveedor() {
        return tiposProveedor;
    }

    public void setTiposProveedor(List<CatalogoItemResponse> tiposProveedor) {
        this.tiposProveedor = tiposProveedor;
    }

    public List<CatalogoItemResponse> getBancos() {
        return bancos;
    }

    public void setBancos(List<CatalogoItemResponse> bancos) {
        this.bancos = bancos;
    }
}
