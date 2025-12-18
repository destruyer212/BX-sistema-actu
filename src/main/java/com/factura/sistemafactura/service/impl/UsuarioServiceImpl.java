package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.UsuarioRequest;
import com.factura.sistemafactura.dto.UsuarioResponse;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.mapper.UsuarioMapper;
import com.factura.sistemafactura.repository.UsuarioRepository;
import com.factura.sistemafactura.service.UsuarioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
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
        Usuario usuario = new Usuario();
        UsuarioMapper.updateEntityFromRequest(request, usuario);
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
        UsuarioMapper.updateEntityFromRequest(request, usuario);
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
}
