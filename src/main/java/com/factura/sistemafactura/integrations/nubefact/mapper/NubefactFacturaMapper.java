package com.factura.sistemafactura.integrations.nubefact.mapper;

import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactFacturaRequest;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactItemRequest;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactVentaCreditoRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Mapper que convierte ComprobanteVenta al DTO de Nubefact.
 */
@Component
public class NubefactFacturaMapper {

    private static final DateTimeFormatter FECHA_FORMATO = DateTimeFormatter.ofPattern("dd-MM-yyyy"); // formato Nubefact
    private static final BigDecimal IGV_POR_DEFECTO = new BigDecimal("18.00"); // IGV default
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP); // 0.00

    // Mapea comprobante a JSON Nubefact.
    public NubefactFacturaRequest map(ComprobanteVenta c) {

        NubefactFacturaRequest dto = new NubefactFacturaRequest();

        // 1️⃣ CABECERA
        dto.setOperacion("generar_comprobante");
        dto.setTipo_de_comprobante(resolveTipoComprobante(c.getTipo()));
        dto.setSerie(c.getSerie());
        dto.setNumero(c.getCorrelativo());
        dto.setFecha_de_emision(resolveFechaEmision(c));

        // 2️⃣ CLIENTE
        dto.setCliente_tipo_de_documento(parseEntero(c.getReceptorTipoDoc()));
        dto.setCliente_numero_de_documento(c.getReceptorNumDoc());
        dto.setCliente_denominacion(c.getReceptorNombre());
        dto.setCliente_direccion(resolveDireccionCliente(c));
        String emailCliente = resolveEmailCliente(c);
        dto.setCliente_email(emailCliente);
        dto.setEnviar_automaticamente_al_cliente(!emailCliente.isBlank());

        // 3️⃣ TOTALES
        dto.setTotal_gravada(c.getSubtotal());
        dto.setTotal_igv(c.getIgv());
        dto.setTotal(c.getTotal());
        dto.setPorcentaje_de_igv(resolvePorcentajeIgv(c));
        dto.setObservaciones(c.getObservaciones() != null ? c.getObservaciones() : "");

        // 4️⃣ DETALLE (ITEMS)
        List<NubefactItemRequest> items = new ArrayList<>();

        for (ComprobanteVentaDetalle d : c.getDetalles()) {

            NubefactItemRequest item = new NubefactItemRequest();

            item.setUnidad_de_medida("NIU");
            item.setCantidad(d.getCantidad());
            BigDecimal valorUnitario = resolveValorUnitario(d);
            BigDecimal precioUnitario = resolvePrecioUnitario(d);
            item.setValor_unitario(valorUnitario);
            item.setPrecio_unitario(precioUnitario);
            item.setSubtotal(resolveSubtotal(d, valorUnitario));
            item.setTipo_de_igv(resolveTipoIgv(d));
            item.setIgv(d.getIgvItem());
            item.setTotal(resolveTotalItem(d, precioUnitario));

            if (d.getProducto() != null) {
                item.setCodigo(d.getProducto().getCodigoInventario());
                item.setDescripcion(d.getProducto().getNombre());
            }

            item.setCodigo_producto_sunat("10000000");
            items.add(item);
        }

        dto.setItems(items);
        mapearCredito(dto, c);

        return dto;
    }

    // FACTURA/BOLETA -> codigo Nubefact.
    private Integer resolveTipoComprobante(TipoComprobanteVenta tipo) {
        if (tipo == null) {
            return null;
        }
        return tipo == TipoComprobanteVenta.BOLETA ? 2 : 1;
    }

    // Fecha de emision para el JSON.
    private String resolveFechaEmision(ComprobanteVenta c) {
        if (c.getFechaEmisionReal() != null) {
            return FECHA_FORMATO.format(c.getFechaEmisionReal().toLocalDate());
        }
        if (c.getFechaEmision() != null) {
            return FECHA_FORMATO.format(c.getFechaEmision().toLocalDate());
        }
        return "";
    }

    // Direccion del cliente con fallback.
    private String resolveDireccionCliente(ComprobanteVenta c) {
        if (c.getDireccion() != null && !c.getDireccion().isBlank()) {
            return c.getDireccion();
        }
        Cliente cliente = c.getCliente();
        if (cliente != null && cliente.getDireccion() != null) {
            return cliente.getDireccion();
        }
        return "";
    }

    // Email del cliente (vacio si no hay).
    private String resolveEmailCliente(ComprobanteVenta c) {
        Cliente cliente = c.getCliente();
        if (cliente == null) {
            return "";
        }
        String email = cliente.getEmail();
        return email == null ? "" : email.trim();
    }

    // IGV desde detalle, con default.
    private BigDecimal resolvePorcentajeIgv(ComprobanteVenta c) {
        if (c.getDetalles() != null) {
            for (ComprobanteVentaDetalle d : c.getDetalles()) {
                if (d.getIgvPorcentaje() != null) {
                    return d.getIgvPorcentaje();
                }
            }
        }
        return IGV_POR_DEFECTO;
    }

    // Valor unitario sin IGV.
    private BigDecimal resolveValorUnitario(ComprobanteVentaDetalle d) {
        BigDecimal subtotal = d.getSubtotalItem();
        if (subtotal == null && d.getTotalItem() != null && d.getIgvItem() != null) {
            subtotal = d.getTotalItem().subtract(d.getIgvItem());
        }
        if (subtotal != null && d.getCantidad() != null && d.getCantidad() > 0) {
            return subtotal
                .divide(BigDecimal.valueOf(d.getCantidad()), 2, RoundingMode.HALF_UP);
        }
        if (d.getPrecioBase() != null) {
            return d.getPrecioBase();
        }
        return d.getPrecioUnitario();
    }

    // Precio unitario con IGV.
    private BigDecimal resolvePrecioUnitario(ComprobanteVentaDetalle d) {
        BigDecimal total = d.getTotalItem();
        if (total == null) {
            total = d.getTotal();
        }
        if (total != null && d.getCantidad() != null && d.getCantidad() > 0) {
            return total
                .divide(BigDecimal.valueOf(d.getCantidad()), 2, RoundingMode.HALF_UP);
        }
        return d.getPrecioUnitario();
    }

    // Subtotal sin IGV.
    private BigDecimal resolveSubtotal(ComprobanteVentaDetalle d, BigDecimal valorUnitario) {
        if (d.getSubtotalItem() != null) {
            return d.getSubtotalItem();
        }
        if (valorUnitario != null && d.getCantidad() != null) {
            return valorUnitario
                .multiply(BigDecimal.valueOf(d.getCantidad()))
                .setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

    // Total del item.
    private BigDecimal resolveTotalItem(ComprobanteVentaDetalle d, BigDecimal precioUnitario) {
        if (d.getTotalItem() != null) {
            return d.getTotalItem();
        }
        if (d.getTotal() != null) {
            return d.getTotal();
        }
        if (precioUnitario != null && d.getCantidad() != null) {
            return precioUnitario
                .multiply(BigDecimal.valueOf(d.getCantidad()))
                .setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

    // Tipo IGV por producto.
    private Integer resolveTipoIgv(ComprobanteVentaDetalle d) {
        Producto producto = d.getProducto();
        TipoIgv tipo = producto != null ? producto.getTipoIgv() : null;
        if (tipo == null) {
            return 1;
        }
        switch (tipo) {
            case EXONERADO:
                return 8;
            case INAFECTO:
                return 9;
            case GRAVADO:
            default:
                return 1;
        }
    }

    // Convierte texto numerico a entero.
    private Integer parseEntero(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // Genera cuotas y vencimientos para credito.
    private void mapearCredito(NubefactFacturaRequest dto, ComprobanteVenta c) {
        if (c.getFormaPago() != FormaPagoComprobante.CREDITO) {
            return;
        }
        Integer cuotas = c.getCuotas();
        Integer frecuencia = c.getFrecuenciaDias();
        LocalDate fechaPrimera = c.getFechaVencimiento();
        if (cuotas == null || cuotas < 1 || frecuencia == null || frecuencia < 1 || fechaPrimera == null) {
            return;
        }
        BigDecimal total = c.getTotal() != null ? c.getTotal().setScale(2, RoundingMode.HALF_UP) : CERO;
        BigDecimal base = total.divide(BigDecimal.valueOf(cuotas), 2, RoundingMode.HALF_UP);
        List<NubefactVentaCreditoRequest> cuotasReq = new ArrayList<>();
        for (int i = 1; i <= cuotas; i++) {
            LocalDate fecha = fechaPrimera.plusDays((long) frecuencia * (i - 1));
            BigDecimal importe = (i == cuotas)
                ? total.subtract(base.multiply(BigDecimal.valueOf(cuotas - 1)))
                    .setScale(2, RoundingMode.HALF_UP)
                : base;
            NubefactVentaCreditoRequest cuota = new NubefactVentaCreditoRequest();
            cuota.setCuota(i);
            cuota.setFecha_de_pago(FECHA_FORMATO.format(fecha));
            cuota.setImporte(importe);
            cuotasReq.add(cuota);
        }
        dto.setVenta_al_credito(cuotasReq);
        LocalDate fechaFinal = fechaPrimera.plusDays((long) frecuencia * (cuotas - 1));
        dto.setFecha_de_vencimiento(FECHA_FORMATO.format(fechaFinal));
    }
}
