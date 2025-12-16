package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.UsuarioRequest;
import com.factura.sistemafactura.dto.UsuarioResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UsuarioService {
    Page<UsuarioResponse> listarUsuarios(Pageable pageable);
    UsuarioResponse crearUsuario(UsuarioRequest request);
    UsuarioResponse actualizarUsuario(Long id, UsuarioRequest request);
    UsuarioResponse toggleEstado(Long id);
}
