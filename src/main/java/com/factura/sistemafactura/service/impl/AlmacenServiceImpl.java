package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.almacen.stock.AlmacenRequest;
import com.factura.sistemafactura.dto.almacen.stock.AlmacenResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.mapper.almacen.AlmacenMapper;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.service.almacen.AlmacenService;
import com.factura.sistemafactura.util.AlmacenUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AlmacenServiceImpl implements AlmacenService {

    private final AlmacenRepository almacenRepository;
    private final StockAlmacenRepository stockAlmacenRepository;

    public AlmacenServiceImpl(AlmacenRepository almacenRepository,
                              StockAlmacenRepository stockAlmacenRepository) {
        this.almacenRepository = almacenRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AlmacenResponse> listar(String nombre, String ubicacion, String estado, Pageable pageable) {
        Specification<Almacen> spec = Specification.where(null);

        if (nombre != null && !nombre.isBlank()) {
            String buscado = nombre.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("descripcion")), "%" + buscado + "%"));
        }

        if (ubicacion != null && !ubicacion.isBlank()) {
            String buscado = ubicacion.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("ubicacion")), "%" + buscado + "%"));
        }

        if (estado != null && !estado.isBlank()) {
            String valor = estado.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("estado")), valor));
        }

        Page<Almacen> page = almacenRepository.findAll(spec, pageable);
        List<Long> almacenIds = page.stream()
                .map(Almacen::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Integer> stockPorAlmacen = obtenerStockPorAlmacenes(almacenIds);
        List<AlmacenResponse> contenido = page.stream()
                .map(almacen -> {
                    AlmacenResponse dto = AlmacenMapper.toResponse(almacen);
                    dto.setTotalStock(stockPorAlmacen.getOrDefault(almacen.getId(), 0));
                    return dto;
                })
                .collect(Collectors.toList());
        return new PageImpl<>(contenido, pageable, page.getTotalElements());
    }

    @Override
    @Transactional
    public AlmacenResponse crear(AlmacenRequest request) {
        validarNumeroNuevo(request.getNumero());
        Almacen almacen = new Almacen();
        almacen.setNumero(request.getNumero());
        almacen.setDescripcion(AlmacenUtils.formatearNombre(request.getNumero()));
        almacen.setUbicacion(request.getUbicacion());
        almacen.setEstado("ACTIVO");
        almacen.setFechaBaja(null);
        Almacen almacenGuardado = almacenRepository.save(almacen);
        AlmacenResponse dto = AlmacenMapper.toResponse(almacenGuardado);
        dto.setTotalStock(0);
        return dto;
    }

    @Override
    @Transactional
    public AlmacenResponse actualizar(Long id, AlmacenRequest request) {
        Almacen almacen = almacenRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
        if (!Objects.equals(almacen.getNumero(), request.getNumero())) {
            throw new IllegalArgumentException("No se puede cambiar el número del almacén");
        }
        almacen.setUbicacion(request.getUbicacion());
        Almacen almacenActualizado = almacenRepository.save(almacen);
        AlmacenResponse dto = AlmacenMapper.toResponse(almacenActualizado);
        dto.setTotalStock(obtenerStockActual(almacenActualizado.getId()));
        return dto;
    }

    @Override
    @Transactional
    public AlmacenResponse toggleEstado(Long id) {
        Almacen almacen = almacenRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
        String estadoActual = almacen.getEstado() != null ? almacen.getEstado() : "ACTIVO";
        boolean estaActivo = estadoActual.equalsIgnoreCase("ACTIVO");
        if (estaActivo && obtenerStockActual(almacen.getId()) > 0) {
            throw new IllegalArgumentException("No se puede inactivar el almacén mientras tiene stock disponible");
        }
        almacen.setEstado(estaActivo ? "INACTIVO" : "ACTIVO");
        almacen.setFechaBaja(estaActivo ? LocalDateTime.now() : null);
        Almacen almacenGuardado = almacenRepository.save(almacen);
        AlmacenResponse dto = AlmacenMapper.toResponse(almacenGuardado);
        dto.setTotalStock(obtenerStockActual(almacenGuardado.getId()));
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlmacenResponse> listarActivos() {
        return almacenRepository.findByEstadoIgnoreCase("ACTIVO")
                .stream()
                .map(alm -> {
                    AlmacenResponse dto = AlmacenMapper.toResponse(alm);
                    dto.setTotalStock(obtenerStockActual(alm.getId()));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private void validarNumeroNuevo(Integer numero) {
        if (numero == null || numero < 1) {
            throw new IllegalArgumentException("Ingresa un número válido para el almacén");
        }
        int esperado = obtenerMaxNumeroRegistrado() + 1;
        if (!numero.equals(esperado)) {
            throw new IllegalArgumentException("Debes crear el almacén número " + esperado);
        }
    }

    private int obtenerMaxNumeroRegistrado() {
        Integer max = almacenRepository.findMaxNumero();
        return max == null ? 0 : max;
    }

    private Map<Long, Integer> obtenerStockPorAlmacenes(List<Long> almacenIds) {
        if (almacenIds == null || almacenIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Integer> resultado = new HashMap<>();
        stockAlmacenRepository.sumStockByAlmacenes(almacenIds).forEach(fila -> {
            if (fila == null || fila.length != 2) {
                return;
            }
            Long almacenId = fila[0] instanceof Number ? ((Number) fila[0]).longValue() : null;
            Integer total = fila[1] instanceof Number ? ((Number) fila[1]).intValue() : 0;
            if (almacenId != null) {
                resultado.put(almacenId, total);
            }
        });
        return resultado;
    }

    private int obtenerStockActual(Long almacenId) {
        Integer total = stockAlmacenRepository.sumStockByAlmacenId(almacenId);
        return total == null ? 0 : total;
    }
}
