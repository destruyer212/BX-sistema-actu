package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.EstadoMovimiento;

import java.time.LocalDate;
import java.util.List;

public interface MovimientoStockService {
    KardexMovimientoResponse registrarMovimiento(MovimientoRequest request);
    KardexMovimientoResponse aprobarMovimiento(Long movimientoId, String motivoAprobacion);
    KardexMovimientoResponse cancelarMovimiento(Long movimientoId, String motivoCancelacion);
    List<KardexMovimientoResponse> listar(String texto, Long almacenId, LocalDate fechaInicio, LocalDate fechaFin, EstadoMovimiento estado);
    List<String> listarComprobantes(Long movimientoId);
}
