package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import com.factura.sistemafactura.dto.usuario.UsuarioRequest;
import com.factura.sistemafactura.dto.usuario.UsuarioResponse;
import com.factura.sistemafactura.dto.usuario.UsuarioRolHistorialResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.seguridad.Rol;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.personas.UsuarioRolHistorial;
import com.factura.sistemafactura.mapper.personas.UsuarioMapper;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.repository.seguridad.RolRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRolHistorialRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.personas.UsuarioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final UsuarioRolHistorialRepository usuarioRolHistorialRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            UsuarioRolHistorialRepository usuarioRolHistorialRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.usuarioRolHistorialRepository = usuarioRolHistorialRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listarUsuarios(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioMapper::toResponse);
    }

    @Override
    @Transactional
    public UsuarioResponse crearUsuario(UsuarioRequest request) {
        String username = normalizarUsuario(request != null ? request.getUsuario() : null);
        if (username == null) {
            throw new IllegalArgumentException("Usuario obligatorio");
        }
        if (existeUsuario(username, null)) {
            throw new ConflictException("El nombre de usuario ya existe");
        }
        request.setUsuario(username);
        Usuario usuario = new Usuario();
        UsuarioMapper.updateEntityFromRequest(request, usuario);
        usuario.setRol(getRolOrThrow(request.getRolId()));
        if (usuario.getEstado() == null) {
            usuario.setEstado(EstadoRegistro.ACTIVO);
        }
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        LocalDateTime now = LocalDateTime.now();
        usuario.setFechaCreacion(now);
        usuario.setFechaActualizacion(now);
        usuario.setUltimoLogin(now);
        usuario.setUltimaActividad(now);
        return UsuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse actualizarUsuario(Long id, UsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        String username = normalizarUsuario(request != null ? request.getUsuario() : null);
        if (username == null) {
            throw new IllegalArgumentException("Usuario obligatorio");
        }
        if (existeUsuario(username, id)) {
            throw new ConflictException("El nombre de usuario ya existe");
        }
        request.setUsuario(username);
        UsuarioMapper.updateEntityFromRequest(request, usuario);
        usuario.setRol(getRolOrThrow(request.getRolId()));
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        LocalDateTime now = LocalDateTime.now();
        usuario.setFechaActualizacion(now);
        usuario.setUltimaActividad(now);
        return UsuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse toggleEstado(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        boolean activar = EstadoRegistro.INACTIVO.equals(usuario.getEstado());
        usuario.setEstado(activar ? EstadoRegistro.ACTIVO : EstadoRegistro.INACTIVO);
        usuario.setFechaBaja(activar ? null : LocalDateTime.now());
        return UsuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse asignarRol(Long id, Long rolId, String motivo) {
        Usuario usuario = usuarioRepository.findWithRolAndPermisosById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Rol nuevoRol = getRolOrThrow(rolId);
        Rol rolAnterior = usuario.getRol();
        if (rolAnterior != null && rolAnterior.getId().equals(nuevoRol.getId())) {
            return UsuarioMapper.toResponse(usuario);
        }
        usuario.setRol(nuevoRol);
        usuario.setFechaActualizacion(LocalDateTime.now());

        Usuario cambiadoPor = obtenerUsuarioAutenticado()
                .orElseThrow(() -> new IllegalStateException("No se pudo determinar el usuario autenticado"));

        UsuarioRolHistorial historial = new UsuarioRolHistorial();
        historial.setUsuario(usuario);
        historial.setRolAnterior(rolAnterior);
        historial.setRolNuevo(nuevoRol);
        historial.setCambiadoPor(cambiadoPor);
        historial.setMotivo(motivo);
        usuarioRolHistorialRepository.save(historial);

        return UsuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioRolHistorialResponse> obtenerHistorialRol(Long usuarioId) {
        return usuarioRolHistorialRepository.findByUsuarioIdOrderByFechaCambioDesc(usuarioId)
                .stream()
                .map(UsuarioRolHistorialResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermisoResponse> obtenerPermisosDeUsuario(String username) {
        String resolvedUsername = Optional.ofNullable(username)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .orElseGet(() -> obtenerUsuarioAutenticado()
                        .map(Usuario::getUsuario)
                        .orElse(null));
        if (resolvedUsername == null) {
            return List.of();
        }
        Usuario usuario = usuarioRepository.findOneWithRolAndPermisosByUsuario(resolvedUsername)
                .orElse(null);
        if (usuario == null) {
            return List.of();
        }
        Rol rol = usuario.getRol();
        if (rol == null || rol.getPermisos() == null) {
            return List.of();
        }
        return rol.getPermisos().stream()
                .map(PermisoResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeUsuario(String username, Long excluirId) {
        String normalizado = normalizarUsuario(username);
        if (normalizado == null) {
            return false;
        }
        Optional<Usuario> existente = usuarioRepository.findByUsuarioIgnoreCase(normalizado);
        if (existente.isEmpty()) {
            return false;
        }
        if (excluirId != null && excluirId.equals(existente.get().getId())) {
            return false;
        }
        return true;
    }

    private Rol getRolOrThrow(Long rolId) {
        if (rolId == null) {
            throw new IllegalArgumentException("Rol obligatorio");
        }
        return rolRepository.findById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("Rol no encontrado"));
    }

    private String normalizarUsuario(String usuario) {
        if (usuario == null) {
            return null;
        }
        String limpio = usuario.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private Optional<Usuario> obtenerUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            return Optional.empty();
        }
        return usuarioRepository.findByUsuarioIgnoreCase(authentication.getName());
    }
}
