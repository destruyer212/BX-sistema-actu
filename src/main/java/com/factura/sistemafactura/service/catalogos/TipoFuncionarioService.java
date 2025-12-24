package com.factura.sistemafactura.service.catalogos;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.TipoFuncionarioRequest;
import com.factura.sistemafactura.dto.personas.funcionarios.TipoFuncionarioResponse;

import java.util.List;

public interface TipoFuncionarioService {
    List<CatalogoItemResponse> listarActivos();

    TipoFuncionarioResponse crear(TipoFuncionarioRequest request);
}
