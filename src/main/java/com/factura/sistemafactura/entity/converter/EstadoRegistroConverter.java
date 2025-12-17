package com.factura.sistemafactura.entity.converter;

import com.factura.sistemafactura.entity.EstadoRegistro;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class EstadoRegistroConverter implements AttributeConverter<EstadoRegistro, String> {
    @Override
    public String convertToDatabaseColumn(EstadoRegistro attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public EstadoRegistro convertToEntityAttribute(String dbData) {
        return dbData == null ? null : EstadoRegistro.from(dbData);
    }
}
