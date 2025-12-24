package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.inventario.pendientes.InventarioProductoResponse;
import java.util.List;

public interface InventarioService {
    List<InventarioProductoResponse> listarInventario();
}
