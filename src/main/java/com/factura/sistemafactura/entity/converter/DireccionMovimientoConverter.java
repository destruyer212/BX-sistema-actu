package com.factura.sistemafactura.entity.converter;

import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class DireccionMovimientoConverter implements AttributeConverter<DireccionMovimiento, String> {

    @Override
    public String convertToDatabaseColumn(DireccionMovimiento attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public DireccionMovimiento convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return "salida".equalsIgnoreCase(dbData) ? DireccionMovimiento.SALIDA : DireccionMovimiento.ENTRADA;
    }
}
