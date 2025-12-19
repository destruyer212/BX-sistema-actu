package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.EstadoMovimiento;
import com.factura.sistemafactura.entity.MovimientoStock;

import java.time.LocalDate;
import java.util.List;

public interface MovimientoStockService {
    MovimientoStock registrarMovimiento(MovimientoRequest request);
    MovimientoStock aprobarMovimiento(Long movimientoId, String motivoAprobacion);
    MovimientoStock cancelarMovimiento(Long movimientoId, String motivoCancelacion);
    List<KardexMovimientoResponse> listar(String texto, Long almacenId, LocalDate fechaInicio, LocalDate fechaFin, EstadoMovimiento estado);
    List<String> listarComprobantes(Long movimientoId);
}
