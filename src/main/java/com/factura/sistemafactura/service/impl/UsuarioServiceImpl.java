package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.UsuarioRequest;
import com.factura.sistemafactura.dto.UsuarioResponse;
import com.factura.sistemafactura.entity.Usuario;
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
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::from);
    }

    @Override
    @Transactional
    public UsuarioResponse crearUsuario(UsuarioRequest request) {
        Usuario usuario = new Usuario();
        usuario.setUsuario(request.getUsuario());
        usuario.setPersona(request.getPersona());
        usuario.setRol(request.getRol());
        usuario.setEstado(request.getEstado());
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        LocalDateTime now = LocalDateTime.now();
        usuario.setFechaCreacion(now);
        usuario.setFechaActualizacion(now);
        usuario.setUltimoLogin(now);
        usuario.setUltimaActividad(now);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse actualizarUsuario(Long id, UsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setUsuario(request.getUsuario());
        usuario.setPersona(request.getPersona());
        usuario.setRol(request.getRol());
        usuario.setEstado(request.getEstado());
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        LocalDateTime now = LocalDateTime.now();
        usuario.setFechaActualizacion(now);
        usuario.setUltimaActividad(now);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse toggleEstado(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        boolean activar = "Inactivo".equalsIgnoreCase(usuario.getEstado());
        usuario.setEstado(activar ? "Activo" : "Inactivo");
        usuario.setFechaBaja(activar ? null : LocalDateTime.now());
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }
}
