package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.TipoFuncionarioRequest;
import com.factura.sistemafactura.dto.personas.funcionarios.TipoFuncionarioResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoFuncionario;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.catalogos.TipoFuncionarioRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.catalogos.TipoFuncionarioService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TipoFuncionarioServiceImpl implements TipoFuncionarioService {

    private final TipoFuncionarioRepository tipoFuncionarioRepository;
    private final UsuarioRepository usuarioRepository;

    public TipoFuncionarioServiceImpl(TipoFuncionarioRepository tipoFuncionarioRepository,
                                      UsuarioRepository usuarioRepository) {
        this.tipoFuncionarioRepository = tipoFuncionarioRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarActivos() {
        return tipoFuncionarioRepository.findByEstado(EstadoRegistro.ACTIVO).stream()
                .map(this::mapToCatalogo)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TipoFuncionarioResponse crear(TipoFuncionarioRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Se requiere información del tipo de funcionario");
        }
        String codigo = request.getCodigo() == null ? "" : request.getCodigo().trim();
        String nombre = request.getNombre() == null ? "" : request.getNombre().trim();
        if (codigo.isEmpty() || nombre.isEmpty()) {
            throw new IllegalArgumentException("Código y nombre son obligatorios");
        }
        tipoFuncionarioRepository.findByCodigoIgnoreCase(codigo)
                .ifPresent(t -> { throw new IllegalArgumentException("Ya existe un tipo con ese código"); });
        Usuario actual = obtenerUsuarioActual();
        if (actual == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        TipoFuncionario entity = new TipoFuncionario();
        entity.setCodigo(codigo);
        entity.setNombre(nombre);
        entity.setCreadoPor(actual);
        entity.setEditadoPor(actual);
        TipoFuncionario guardado = tipoFuncionarioRepository.save(entity);
        return mapToResponse(guardado);
    }

    private CatalogoItemResponse mapToCatalogo(TipoFuncionario tipoFuncionario) {
        return new CatalogoItemResponse(tipoFuncionario.getId(), tipoFuncionario.getCodigo(), tipoFuncionario.getNombre());
    }

    private TipoFuncionarioResponse mapToResponse(TipoFuncionario tipoFuncionario) {
        TipoFuncionarioResponse response = new TipoFuncionarioResponse();
        response.setId(tipoFuncionario.getId());
        response.setCodigo(tipoFuncionario.getCodigo());
        response.setNombre(tipoFuncionario.getNombre());
        response.setEstado(tipoFuncionario.getEstado() != null ? tipoFuncionario.getEstado().getValue() : null);
        response.setFechaCreacion(tipoFuncionario.getFechaCreacion());
        response.setFechaEdicion(tipoFuncionario.getFechaEdicion());
        return response;
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails) {
            Usuario usuario = ((CustomUserDetails) principal).getUsuario();
            if (usuario != null && usuario.getId() != null) {
                return usuarioRepository.findById(usuario.getId()).orElse(usuario);
            }
            return usuario;
        }
        return null;
    }
}
