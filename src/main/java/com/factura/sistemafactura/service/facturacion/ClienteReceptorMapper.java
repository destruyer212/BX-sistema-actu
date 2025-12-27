package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;

import java.util.Locale;

public final class ClienteReceptorMapper {

    private ClienteReceptorMapper() {
    }

    public static ReceptorSnapshot map(Cliente cliente, TipoComprobanteVenta tipoComprobante) {
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente no encontrado");
        }
        if (tipoComprobante == null) {
            throw new IllegalArgumentException("Tipo de comprobante inválido");
        }
        TipoPersona tipoPersona = cliente.getTipoPersona();
        String personaCodigo = tipoPersona != null && tipoPersona.getCodigo() != null
                ? tipoPersona.getCodigo().trim().toUpperCase(Locale.ROOT)
                : "";
        if (personaCodigo.isEmpty()) {
            throw new IllegalArgumentException("Tipo de persona del cliente inválido");
        }

        if ("JURIDICA".equals(personaCodigo)) {
            if (tipoComprobante != TipoComprobanteVenta.FACTURA) {
                throw new IllegalArgumentException("Clientes jurídicos solo pueden emitir FACTURA");
            }
            String ruc = normalizar(cliente.getNumeroDocumento());
            if (!ruc.matches("\\d{11}")) {
                throw new IllegalArgumentException("El RUC del cliente jurídico es inválido");
            }
            String razonSocial = normalizar(cliente.getRazonSocial());
            if (razonSocial.isEmpty()) {
                throw new IllegalArgumentException("Razón social requerida");
            }
            return new ReceptorSnapshot("6", ruc, razonSocial);
        }

        String nombreCompleto = buildNombreCompleto(cliente);
        if (nombreCompleto.isEmpty()) {
            throw new IllegalArgumentException("Nombre receptor requerido");
        }
        if (tipoComprobante == TipoComprobanteVenta.FACTURA) {
            String ruc = normalizar(cliente.getRuc());
            if (!ruc.matches("\\d{11}")) {
                throw new IllegalArgumentException("Factura requiere RUC (11 dígitos)");
            }
            return new ReceptorSnapshot("6", ruc, nombreCompleto);
        }
        String dni = normalizar(cliente.getNumeroDocumento());
        if (!dni.matches("\\d{8}")) {
            throw new IllegalArgumentException("Boleta requiere DNI (8 dígitos)");
        }
        return new ReceptorSnapshot("1", dni, nombreCompleto);
    }

    private static String buildNombreCompleto(Cliente cliente) {
        String apellidoPaterno = normalizar(cliente.getApellidoPaterno());
        String apellidoMaterno = normalizar(cliente.getApellidoMaterno());
        String nombres = normalizar(cliente.getNombres());
        StringBuilder sb = new StringBuilder();
        if (!apellidoPaterno.isEmpty()) {
            sb.append(apellidoPaterno);
        }
        if (!apellidoMaterno.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(apellidoMaterno);
        }
        if (!nombres.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(nombres);
        }
        return sb.toString().trim();
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    public static final class ReceptorSnapshot {
        private final String tipoDoc;
        private final String numDoc;
        private final String nombre;

        public ReceptorSnapshot(String tipoDoc, String numDoc, String nombre) {
            this.tipoDoc = tipoDoc;
            this.numDoc = numDoc;
            this.nombre = nombre;
        }

        public String getTipoDoc() {
            return tipoDoc;
        }

        public String getNumDoc() {
            return numDoc;
        }

        public String getNombre() {
            return nombre;
        }
    }
}
