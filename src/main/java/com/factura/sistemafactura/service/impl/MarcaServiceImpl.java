package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.MarcaRequest;
import com.factura.sistemafactura.dto.catalogos.MarcaResponse;
import com.factura.sistemafactura.entity.catalogos.Marca;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.mapper.catalogos.MarcaMapper;
import com.factura.sistemafactura.repository.catalogos.MarcaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.catalogos.MarcaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class MarcaServiceImpl implements MarcaService {

    private final MarcaRepository marcaRepository;
    private final UsuarioRepository usuarioRepository;

    public MarcaServiceImpl(MarcaRepository marcaRepository,
                            UsuarioRepository usuarioRepository) {
        this.marcaRepository = marcaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MarcaResponse> listar(String nombre, String estado, Pageable pageable) {
        Specification<Marca> spec = Specification.where(null);

        if (nombre != null && !nombre.isBlank()) {
            String texto = nombre.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("nombre")), "%" + texto + "%"));
        }
        if (estado != null && !estado.isBlank()) {
            boolean activo = esActivo(estado);
            spec = spec.and((root, query, cb) ->
                    activo ? cb.isNull(root.get("fechaBaja")) : cb.isNotNull(root.get("fechaBaja")));
        }

        return marcaRepository.findAll(spec, pageable).map(MarcaMapper::toResponse);
    }

    @Override
    @Transactional
    public MarcaResponse crear(MarcaRequest request) {
        String nombreNormalizado = normalizarNombre(request.getNombre());
        if (nombreNormalizado == null || nombreNormalizado.isBlank()) {
            throw new IllegalArgumentException("Nombre de marca obligatorio");
        }
        if (existeNombre(nombreNormalizado, null)) {
            throw new ConflictException("Marca ya existe");
        }
        request.setNombre(nombreNormalizado);
        Marca marca = new Marca();
        MarcaMapper.updateEntityFromRequest(request, marca);
        marca.setUsuario(obtenerUsuarioActual());
        if (!esActivo(request.getEstado())) {
            marca.setFechaBaja(LocalDateTime.now());
        }
        return MarcaMapper.toResponse(marcaRepository.save(marca));
    }

    @Override
    @Transactional
    public MarcaResponse actualizar(Long id, MarcaRequest request) {
        Marca marca = marcaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Marca no encontrada"));
        String nombreNormalizado = normalizarNombre(request.getNombre());
        if (nombreNormalizado == null || nombreNormalizado.isBlank()) {
            throw new IllegalArgumentException("Nombre de marca obligatorio");
        }
        if (existeNombre(nombreNormalizado, id)) {
            throw new ConflictException("Marca ya existe");
        }
        request.setNombre(nombreNormalizado);
        MarcaMapper.updateEntityFromRequest(request, marca);
        if (esActivo(request.getEstado())) {
            marca.setFechaBaja(null);
        } else if (marca.getFechaBaja() == null) {
            marca.setFechaBaja(LocalDateTime.now());
        }
        return MarcaMapper.toResponse(marcaRepository.save(marca));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeNombre(String nombre, Long excluirId) {
        String clave = normalizarClave(nombre);
        if (clave == null || clave.isBlank()) {
            return false;
        }
        List<Object[]> rows = marcaRepository.findAllIdNombre();
        for (Object[] row : rows) {
            if (row == null || row.length < 2) continue;
            Long id = (Long) row[0];
            if (excluirId != null && excluirId.equals(id)) {
                continue;
            }
            String nombreDb = (String) row[1];
            if (clave.equals(normalizarClave(nombreDb))) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional
    public MarcaResponse toggleEstado(Long id) {
        Marca marca = marcaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Marca no encontrada"));
        boolean activar = marca.getFechaBaja() != null;
        marca.setFechaBaja(activar ? null : LocalDateTime.now());
        return MarcaMapper.toResponse(marcaRepository.save(marca));
    }

    private boolean esActivo(String estado) {
        return estado == null || estado.trim().equalsIgnoreCase("activo");
    }

    private String normalizarNombre(String nombre) {
        if (nombre == null) {
            return null;
        }
        String trimmed = nombre.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.replaceAll("\\s+", " ");
    }

    private String normalizarClave(String nombre) {
        String normalizado = normalizarNombre(nombre);
        return normalizado == null ? null : normalizado.toLowerCase(Locale.ROOT);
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
