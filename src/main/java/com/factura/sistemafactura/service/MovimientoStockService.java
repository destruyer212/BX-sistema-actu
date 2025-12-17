package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.MovimientoStock;

public interface MovimientoStockService {
    MovimientoStock registrarMovimiento(MovimientoRequest request);
}
