package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;

import java.time.LocalDate;
import java.util.List;

public interface MovimientoStockService {
    KardexMovimientoResponse registrarMovimiento(MovimientoRequest request);
    KardexMovimientoResponse aprobarMovimiento(Long movimientoId, String motivoAprobacion);
    KardexMovimientoResponse cancelarMovimiento(Long movimientoId, String motivoCancelacion);
    List<KardexMovimientoResponse> listar(String texto, Long almacenId, LocalDate fechaInicio, LocalDate fechaFin, EstadoMovimiento estado);
    List<String> listarComprobantes(Long movimientoId);
}
