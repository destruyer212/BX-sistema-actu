package com.factura.sistemafactura.service.ubigeo;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;

import java.util.List;

public interface UbigeoService {
    List<CatalogoItemResponse> listarDepartamentos();

    List<CatalogoItemResponse> listarProvincias(Long departamentoId);

    List<CatalogoItemResponse> listarDistritos(Long provinciaId);
}
