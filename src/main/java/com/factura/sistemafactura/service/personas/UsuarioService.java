package com.factura.sistemafactura.service.personas;

import com.factura.sistemafactura.dto.usuario.UsuarioRequest;
import com.factura.sistemafactura.dto.usuario.UsuarioResponse;
import com.factura.sistemafactura.dto.usuario.UsuarioRolHistorialResponse;
import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UsuarioService {
    Page<UsuarioResponse> listarUsuarios(Pageable pageable);
    UsuarioResponse crearUsuario(UsuarioRequest request);
    UsuarioResponse actualizarUsuario(Long id, UsuarioRequest request);
    UsuarioResponse toggleEstado(Long id);
    UsuarioResponse asignarRol(Long id, Long rolId, String motivo);
    List<UsuarioRolHistorialResponse> obtenerHistorialRol(Long usuarioId);
    List<PermisoResponse> obtenerPermisosDeUsuario(String username);
    boolean existeUsuario(String username, Long excluirId);
}
