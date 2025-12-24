package com.factura.sistemafactura.service.personas;

import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioCatalogosResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioRequest;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioResponse;

import java.util.List;

public interface FuncionarioService {
    List<FuncionarioResponse> listar(String termino, String estado);

    FuncionarioCatalogosResponse obtenerCatalogos();

    FuncionarioResponse crear(FuncionarioRequest request);

    FuncionarioResponse actualizar(Long id, FuncionarioRequest request);

    FuncionarioResponse toggleEstado(Long id);

    FuncionarioResponse obtenerPorId(Long id);
}
