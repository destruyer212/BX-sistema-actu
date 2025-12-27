package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import org.springframework.stereotype.Service;

@Service
public class ReceptorSnapshotService {

    public void aplicarSnapshot(ComprobanteVenta comp, Cliente cliente, NotaPedido notaPedido) {
        ClienteReceptorMapper.ReceptorSnapshot receptor = ClienteReceptorMapper.map(cliente, comp.getTipo());
        if (comp.getReceptorTipoDoc() == null || !comp.getReceptorTipoDoc().equals(receptor.getTipoDoc())) {
            comp.setReceptorTipoDoc(receptor.getTipoDoc());
        }
        if (comp.getReceptorNumDoc() == null || !comp.getReceptorNumDoc().equals(receptor.getNumDoc())) {
            comp.setReceptorNumDoc(receptor.getNumDoc());
        }
        if (comp.getReceptorNombre() == null || !comp.getReceptorNombre().equals(receptor.getNombre())) {
            comp.setReceptorNombre(receptor.getNombre());
        }

        if (comp.getDireccion() == null || comp.getDireccion().isBlank()) {
            String direccion = notaPedido != null && notaPedido.getDireccion() != null
                    ? notaPedido.getDireccion()
                    : cliente.getDireccion();
            comp.setDireccion(direccion);
        }
        if (comp.getDistrito() == null) {
            comp.setDistrito(notaPedido != null && notaPedido.getDistrito() != null
                    ? notaPedido.getDistrito()
                    : cliente.getDistrito());
        }
    }

    public void aplicarSnapshot(NotaPedido nota, Cliente cliente) {
        if (nota.getDireccion() == null || nota.getDireccion().isBlank()) {
            nota.setDireccion(cliente.getDireccion());
        }
        if (nota.getDistrito() == null) {
            nota.setDistrito(cliente.getDistrito());
        }
    }
}
