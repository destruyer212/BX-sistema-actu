package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import org.springframework.stereotype.Service;

@Service
public class ReceptorSnapshotService {

    public void aplicarSnapshot(ComprobanteVenta comp, Cliente cliente, NotaPedido notaPedido) {
        if (comp.getReceptorTipoDoc() == null || comp.getReceptorTipoDoc().isBlank()) {
            String ruc = cliente.getRuc();
            String numDoc = cliente.getNumeroDocumento();
            if (ruc != null && ruc.trim().length() == 11) {
                comp.setReceptorTipoDoc("6");
            } else if (numDoc != null && numDoc.trim().length() == 11) {
                comp.setReceptorTipoDoc("6");
            } else if (numDoc != null && numDoc.trim().length() == 8) {
                comp.setReceptorTipoDoc("1");
            } else {
                throw new IllegalStateException("Documento receptor inválido");
            }
        }

        if (comp.getReceptorNumDoc() == null || comp.getReceptorNumDoc().isBlank()) {
            String tipoDoc = comp.getReceptorTipoDoc();
            String ruc = cliente.getRuc();
            String numDoc = cliente.getNumeroDocumento();
            if ("6".equals(tipoDoc)) {
                if (ruc != null && ruc.trim().length() == 11) {
                    comp.setReceptorNumDoc(ruc.trim());
                } else if (numDoc != null && numDoc.trim().length() == 11) {
                    comp.setReceptorNumDoc(numDoc.trim());
                } else {
                    throw new IllegalStateException("Documento receptor inválido");
                }
            } else {
                if (numDoc != null && numDoc.trim().length() == 8) {
                    comp.setReceptorNumDoc(numDoc.trim());
                } else {
                    throw new IllegalStateException("Documento receptor inválido");
                }
            }
        }

        if (comp.getReceptorNombre() == null || comp.getReceptorNombre().isBlank()) {
            if ("6".equals(comp.getReceptorTipoDoc())) {
                String razon = cliente.getRazonSocial();
                if (razon == null || razon.isBlank()) {
                    throw new IllegalStateException("Razón social requerida");
                }
                comp.setReceptorNombre(razon);
            } else {
                String nombres = cliente.getNombres();
                String apP = cliente.getApellidoPaterno();
                String apM = cliente.getApellidoMaterno();
                String nombre = String.join(" ",
                        nombres == null ? "" : nombres.trim(),
                        apP == null ? "" : apP.trim(),
                        apM == null ? "" : apM.trim()).trim();
                if (nombre.isBlank()) {
                    throw new IllegalStateException("Nombre receptor requerido");
                }
                comp.setReceptorNombre(nombre);
            }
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
