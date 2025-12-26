package com.factura.sistemafactura.service.pdf;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentDataServicePdfTest {

    @Test
    void pdfComprobanteNoIncluyeMotivoNc() {
        ComprobanteVentaRepository comprobanteVentaRepository = mock(ComprobanteVentaRepository.class);
        NotaPedidoRepository notaPedidoRepository = mock(NotaPedidoRepository.class);
        EmisorProperties emisorProperties = new EmisorProperties();
        emisorProperties.setRuc("20123456789");
        emisorProperties.setRazonSocial("Empresa");
        emisorProperties.setDireccion("Direccion");
        QrService qrService = mock(QrService.class);

        DocumentDataService service = new DocumentDataService(
                comprobanteVentaRepository,
                notaPedidoRepository,
                emisorProperties,
                qrService);

        ComprobanteVenta comprobante = new ComprobanteVenta();
        comprobante.setId(1L);
        comprobante.setTipo(TipoComprobanteVenta.FACTURA);
        comprobante.setSerie("F001");
        comprobante.setCorrelativo(1);
        comprobante.setNumero("F001-00000001");
        comprobante.setEstado(EstadoComprobanteVenta.ANULADO_POR_NC);
        comprobante.setSubtotal(new BigDecimal("100.00"));
        comprobante.setIgv(new BigDecimal("18.00"));
        comprobante.setTotal(new BigDecimal("118.00"));
        comprobante.setSunatHash("");

        Producto producto = new Producto();
        producto.setNombre("Producto");

        ComprobanteVentaDetalle detalle = new ComprobanteVentaDetalle();
        detalle.setComprobanteVenta(comprobante);
        detalle.setProducto(producto);
        detalle.setCantidad(1);
        detalle.setPrecioUnitario(new BigDecimal("100.00"));
        detalle.setSubtotalItem(new BigDecimal("100.00"));
        detalle.setIgvItem(new BigDecimal("18.00"));
        detalle.setTotalItem(new BigDecimal("118.00"));
        detalle.setTotal(new BigDecimal("100.00"));
        detalle.setIgvPorcentaje(new BigDecimal("18.00"));
        detalle.setPrecioIncluyeIgv(false);
        comprobante.setDetalles(List.of(detalle));

        when(comprobanteVentaRepository.findWithDetallesById(1L)).thenReturn(Optional.of(comprobante));

        DocumentPdfDTO dto = service.getFacturaData(1L);

        assertEquals("FACTURA ELECTRONICA", dto.getDocumento().getTipoTexto());
        assertEquals("01", dto.getDocumento().getTipoCodigo());
    }
}
