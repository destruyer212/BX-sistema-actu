package com.factura.sistemafactura.entity.converter;

import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class TipoPagoComprobanteConverter implements AttributeConverter<TipoPagoComprobante, String> {

    @Override
    public String convertToDatabaseColumn(TipoPagoComprobante attribute) {
        return attribute == null ? null : attribute.name();
    }

    @Override
    public TipoPagoComprobante convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        String valor = dbData.trim();
        if (valor.isEmpty()) {
            return null;
        }
        try {
            return TipoPagoComprobante.valueOf(valor);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
