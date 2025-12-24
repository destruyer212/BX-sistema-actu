package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.ModeloRequest;
import com.factura.sistemafactura.dto.catalogos.ModeloResponse;
import com.factura.sistemafactura.entity.catalogos.Marca;
import com.factura.sistemafactura.entity.catalogos.Modelo;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.mapper.catalogos.ModeloMapper;
import com.factura.sistemafactura.repository.catalogos.MarcaRepository;
import com.factura.sistemafactura.repository.catalogos.ModeloRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.catalogos.ModeloService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class ModeloServiceImpl implements ModeloService {

    private final ModeloRepository modeloRepository;
    private final MarcaRepository marcaRepository;
    private final UsuarioRepository usuarioRepository;

    public ModeloServiceImpl(ModeloRepository modeloRepository,
                             MarcaRepository marcaRepository,
                             UsuarioRepository usuarioRepository) {
        this.modeloRepository = modeloRepository;
        this.marcaRepository = marcaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ModeloResponse> listar(String nombre, String estado, Long marcaId, Pageable pageable) {
        Specification<Modelo> spec = Specification.where(null);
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
        if (marcaId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("marca").get("id"), marcaId));
        }
        return modeloRepository.findAll(spec, pageable).map(ModeloMapper::toResponse);
    }

    @Override
    @Transactional
    public ModeloResponse crear(ModeloRequest request) {
        Marca marca = marcaRepository.findById(request.getMarcaId())
                .orElseThrow(() -> new IllegalArgumentException("Marca no encontrada"));
        if (!marca.isActivo()) {
            throw new IllegalArgumentException("La marca seleccionada está inactiva");
        }
        if (modeloRepository.existsByMarcaIdAndNombreIgnoreCase(marca.getId(), request.getNombre())) {
            throw new IllegalArgumentException("El modelo ya existe en la marca seleccionada");
        }
        Modelo modelo = new Modelo();
        modelo.setMarca(marca);
        modelo.setUsuario(obtenerUsuarioActual());
        ModeloMapper.updateEntityFromRequest(request, modelo);
        if (!esActivo(request.getEstado())) {
            modelo.setFechaBaja(LocalDateTime.now());
        }
        return ModeloMapper.toResponse(modeloRepository.save(modelo));
    }

    @Override
    @Transactional
    public ModeloResponse actualizar(Long id, ModeloRequest request) {
        Modelo modelo = modeloRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Modelo no encontrado"));
        Marca marca = marcaRepository.findById(request.getMarcaId())
                .orElseThrow(() -> new IllegalArgumentException("Marca no encontrada"));
        if (!marca.isActivo()) {
            throw new IllegalArgumentException("La marca seleccionada está inactiva");
        }
        if (modeloRepository.existsByMarcaIdAndNombreIgnoreCaseAndIdNot(marca.getId(), request.getNombre(), id)) {
            throw new IllegalArgumentException("El modelo ya existe en la marca seleccionada");
        }
        modelo.setMarca(marca);
        ModeloMapper.updateEntityFromRequest(request, modelo);
        if (esActivo(request.getEstado())) {
            modelo.setFechaBaja(null);
        } else if (modelo.getFechaBaja() == null) {
            modelo.setFechaBaja(LocalDateTime.now());
        }
        return ModeloMapper.toResponse(modeloRepository.save(modelo));
    }

    @Override
    @Transactional
    public ModeloResponse toggleEstado(Long id) {
        Modelo modelo = modeloRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Modelo no encontrado"));
        boolean activar = modelo.getFechaBaja() != null;
        modelo.setFechaBaja(activar ? null : LocalDateTime.now());
        return ModeloMapper.toResponse(modeloRepository.save(modelo));
    }

    private boolean esActivo(String estado) {
        return estado == null || estado.trim().equalsIgnoreCase("activo");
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
