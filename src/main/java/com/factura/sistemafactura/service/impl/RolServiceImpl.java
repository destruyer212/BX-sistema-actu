package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.PermisoResponse;
import com.factura.sistemafactura.dto.RolResponse;
import com.factura.sistemafactura.repository.PermisoRepository;
import com.factura.sistemafactura.repository.RolRepository;
import com.factura.sistemafactura.service.RolService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
}
