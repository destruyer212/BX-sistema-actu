package com.factura.sistemafactura.integrations.nubefact.service;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.integrations.nubefact.client.NubefactClient;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactFacturaRequest;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactFacturaResponse;
import com.factura.sistemafactura.integrations.nubefact.mapper.NubefactFacturaMapper;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

/**
 * Servicio que arma el request Nubefact y valida la respuesta.
 */
@Service
public class NubefactService {

    private final NubefactClient client; // cliente HTTP Nubefact
    private final NubefactFacturaMapper mapper; // mapeo a DTO Nubefact
    private final ComprobanteVentaRepository comprobanteVentaRepository; // acceso a comprobantes
    private final ObjectMapper objectMapper = new ObjectMapper(); // serializador para log

    // Crea el servicio con dependencias inyectadas.
    public NubefactService(
            NubefactClient client,
            NubefactFacturaMapper mapper,
            ComprobanteVentaRepository comprobanteVentaRepository
    ) {
        this.client = client;
        this.mapper = mapper;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
    }

    // Envia un comprobante por id usando los datos guardados.
    public NubefactFacturaResponse enviarFactura(Long comprobanteId) {
        ComprobanteVenta comprobante = comprobanteVentaRepository.findWithDetallesById(comprobanteId)
            .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("Solo se pueden enviar comprobantes emitidos");
        }
        return enviarFactura(comprobante);
    }

    // Envia un comprobante ya cargado.
    public NubefactFacturaResponse enviarFactura(ComprobanteVenta comprobante) {

        try {
            NubefactFacturaRequest dto = mapper.map(comprobante);

            System.out.println("🚀 SE VA A ENVIAR A NUBEFACT");
            System.out.println("===== JSON ENVIADO A NUBEFACT =====");
            System.out.println(
                objectMapper
                    .writerWithDefaultPrettyPrinter()
                    .writeValueAsString(dto)
            );
            System.out.println("==================================");

            NubefactFacturaResponse response = client.enviarFactura(dto);
            if (response == null) {
                throw new RuntimeException("Respuesta vacia de Nubefact");
            }
            if (response.isErrors()) {
                throw new IllegalStateException(buildErrorMessage(response));
            }
            return response;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar factura a Nubefact", e);
        }
    }

    // Construye un mensaje legible de error con datos de Nubefact.
    private String buildErrorMessage(NubefactFacturaResponse response) {
        String codigo = response.getCodigo();
        String descripcion = response.getDescripcion();
        String mensaje = response.getMensaje();
        StringBuilder sb = new StringBuilder("Nubefact devolvio error");
        if (codigo != null && !codigo.isBlank()) {
            sb.append(" codigo=").append(codigo.trim());
        }
        if (descripcion != null && !descripcion.isBlank()) {
            sb.append(" ").append(descripcion.trim());
        } else if (mensaje != null && !mensaje.isBlank()) {
            sb.append(" ").append(mensaje.trim());
        }
        return sb.toString();
    }
}
