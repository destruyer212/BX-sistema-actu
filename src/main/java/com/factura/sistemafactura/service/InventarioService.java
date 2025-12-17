package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.InventarioProductoResponse;
import java.util.List;

public interface InventarioService {
    List<InventarioProductoResponse> listarInventario();
}
