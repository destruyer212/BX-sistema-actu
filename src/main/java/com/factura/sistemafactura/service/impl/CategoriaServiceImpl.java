package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.catalogos.CategoriaRequest;
import com.factura.sistemafactura.dto.catalogos.CategoriaResponse;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.mapper.catalogos.CategoriaMapper;
import com.factura.sistemafactura.repository.catalogos.CategoriaRepository;
import com.factura.sistemafactura.service.catalogos.CategoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaServiceImpl(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CategoriaResponse> listar(String nombre, String estado, Pageable pageable) {
        Specification<Categoria> spec = Specification.where(null);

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

        return categoriaRepository.findAll(spec, pageable).map(CategoriaMapper::toResponse);
    }

    @Override
    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        validarNombreUnico(request.getNombre(), null);
        Categoria categoria = new Categoria();
        CategoriaMapper.updateEntityFromRequest(request, categoria);
        if (!esActivo(request.getEstado())) {
            categoria.setFechaBaja(LocalDateTime.now());
        }
        return CategoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));
        validarNombreUnico(request.getNombre(), id);
        CategoriaMapper.updateEntityFromRequest(request, categoria);
        if (esActivo(request.getEstado())) {
            categoria.setFechaBaja(null);
        } else if (categoria.getFechaBaja() == null) {
            categoria.setFechaBaja(LocalDateTime.now());
        }
        return CategoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional
    public CategoriaResponse toggleEstado(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));
        boolean activar = categoria.getFechaBaja() != null;
        categoria.setFechaBaja(activar ? null : LocalDateTime.now());
        return CategoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeNombre(String nombre, Long excludeId) {
        if (nombre == null || nombre.isBlank()) {
            return false;
        }
        if (excludeId == null) {
            return categoriaRepository.existsByNombreNormalizado(nombre);
        }
        return categoriaRepository.existsByNombreNormalizadoAndIdNot(nombre, excludeId);
    }

    private void validarNombreUnico(String nombre, Long excludeId) {
        if (nombre == null || nombre.isBlank()) {
            return;
        }
        boolean existe = existeNombre(nombre, excludeId);
        if (existe) {
            throw new ConflictException("Ya existe una categoría con ese nombre");
        }
    }

    private boolean esActivo(String estado) {
        return estado == null || estado.trim().equalsIgnoreCase("activo");
    }
}
