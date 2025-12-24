package com.factura.sistemafactura.dto.personas.funcionarios;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import java.util.List;

public class FuncionarioCatalogosResponse {

    private List<CatalogoItemResponse> tiposFuncionario;
    private List<CatalogoItemResponse> tiposPersona;
    private List<CatalogoItemResponse> tiposDocumento;

    public List<CatalogoItemResponse> getTiposFuncionario() {
        return tiposFuncionario;
    }

    public void setTiposFuncionario(List<CatalogoItemResponse> tiposFuncionario) {
        this.tiposFuncionario = tiposFuncionario;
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
