package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.CatalogoItemResponse;
import com.factura.sistemafactura.dto.TipoFuncionarioRequest;
import com.factura.sistemafactura.dto.TipoFuncionarioResponse;

import java.util.List;

public interface TipoFuncionarioService {
    List<CatalogoItemResponse> listarActivos();

    TipoFuncionarioResponse crear(TipoFuncionarioRequest request);
}
