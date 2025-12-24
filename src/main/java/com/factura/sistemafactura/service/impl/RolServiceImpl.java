package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import com.factura.sistemafactura.dto.usuario.RolResponse;
import com.factura.sistemafactura.repository.seguridad.PermisoRepository;
import com.factura.sistemafactura.repository.seguridad.RolRepository;
import com.factura.sistemafactura.service.seguridad.RolService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RolServiceImpl implements RolService {

    private final RolRepository rolRepository;
    private final PermisoRepository permisoRepository;

    public RolServiceImpl(RolRepository rolRepository, PermisoRepository permisoRepository) {
        this.rolRepository = rolRepository;
        this.permisoRepository = permisoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RolResponse> listarRoles() {
        return rolRepository.findAll(Sort.by("nombre"))
                .stream()
                .map(RolResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermisoResponse> listarPermisos() {
        return permisoRepository.findAll(Sort.by("codigo"))
                .stream()
                .map(PermisoResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RolResponse actualizarPermisos(Long rolId, List<Long> permisoIds) {
        if (rolId == null) {
            throw new IllegalArgumentException("Rol obligatorio");
        }

        Set<Long> ids = permisoIds == null ? Set.of() : permisoIds.stream().collect(Collectors.toSet());

        var rol = rolRepository.findWithPermisosById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("Rol no encontrado"));

        var nuevosPermisos = ids.isEmpty()
                ? Set.<com.factura.sistemafactura.entity.seguridad.Permiso>of()
                : permisoRepository.findAllById(ids).stream().collect(Collectors.toSet());

        rol.getPermisos().clear();
        rol.getPermisos().addAll(nuevosPermisos);

        return RolResponse.from(rolRepository.save(rol));
    }
}
