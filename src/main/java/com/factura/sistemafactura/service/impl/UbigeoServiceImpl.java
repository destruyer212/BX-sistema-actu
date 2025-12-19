package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.CatalogoItemResponse;
import com.factura.sistemafactura.entity.Distrito;
import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.Provincia;
import com.factura.sistemafactura.repository.DepartamentoRepository;
import com.factura.sistemafactura.repository.DistritoRepository;
import com.factura.sistemafactura.repository.ProvinciaRepository;
import com.factura.sistemafactura.service.UbigeoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UbigeoServiceImpl implements UbigeoService {

    private final DepartamentoRepository departamentoRepository;
    private final ProvinciaRepository provinciaRepository;
    private final DistritoRepository distritoRepository;

    public UbigeoServiceImpl(DepartamentoRepository departamentoRepository,
                             ProvinciaRepository provinciaRepository,
                             DistritoRepository distritoRepository) {
        this.departamentoRepository = departamentoRepository;
        this.provinciaRepository = provinciaRepository;
        this.distritoRepository = distritoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarDepartamentos() {
        return departamentoRepository.findByEstadoOrderByNombreAsc(EstadoRegistro.ACTIVO.getValue())
                .stream()
                .map(departamento -> new CatalogoItemResponse(departamento.getId(),
                        departamento.getCodigo(),
                        departamento.getNombre()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarProvincias(Long departamentoId) {
        if (departamentoId == null) {
            throw new IllegalArgumentException("Se requiere el identificador del departamento");
        }
        return provinciaRepository.findByDepartamentoIdAndEstadoOrderByNombreAsc(departamentoId, EstadoRegistro.ACTIVO.getValue())
                .stream()
                .map(this::mapProvincia)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarDistritos(Long provinciaId) {
        if (provinciaId == null) {
            throw new IllegalArgumentException("Se requiere el identificador de la provincia");
        }
        return distritoRepository.findByProvinciaIdAndEstadoOrderByNombreAsc(provinciaId, EstadoRegistro.ACTIVO.getValue())
                .stream()
                .map(this::mapDistrito)
                .collect(Collectors.toList());
    }

    private CatalogoItemResponse mapProvincia(Provincia provincia) {
        return new CatalogoItemResponse(provincia.getId(), provincia.getCodigo(), provincia.getNombre());
    }

    private CatalogoItemResponse mapDistrito(Distrito distrito) {
        return new CatalogoItemResponse(distrito.getId(), distrito.getCodigo(), distrito.getNombre());
    }
}
