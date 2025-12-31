package com.factura.sistemafactura.service.ubigeo;

import com.factura.sistemafactura.config.properties.GuiaRemisionProperties;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.guias.GuiaRemision;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.repository.ubigeo.DistritoRepository;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import org.springframework.stereotype.Service;

@Service
public class UbigeoResolverService {

    private static final String PAIS = "PE";

    private final DistritoRepository distritoRepository;

    public UbigeoResolverService(DistritoRepository distritoRepository) {
        this.distritoRepository = distritoRepository;
    }

    public AddressInfo resolveReceptorFromComprobante(ComprobanteVenta comp) {
        if (comp.getDistrito() == null || comp.getDistrito().getId() == null) {
            throw new IllegalStateException("Falta distrito válido (UBIGEO) para SUNAT");
        }
        if (comp.getDireccion() == null || comp.getDireccion().isBlank()) {
            throw new IllegalStateException("Falta dirección del cliente para SUNAT");
        }
        var info = distritoRepository.findUbigeoInfoByDistritoId(comp.getDistrito().getId())
                .orElseThrow(() -> new IllegalStateException("Falta distrito válido (UBIGEO) para SUNAT"));
        if (info.getUbigeo() == null || info.getUbigeo().length() != 6) {
            throw new IllegalStateException("Distrito sin UBIGEO válido para SUNAT");
        }
        return new AddressInfo(
                comp.getDireccion(),
                info.getUbigeo(),
                info.getDistrito(),
                info.getProvincia(),
                info.getDepartamento(),
                PAIS
        );
    }

    public AddressInfo resolvePartidaFromProperties(GuiaRemisionProperties props) {
        if (props == null || props.getPartida() == null) {
            throw new IllegalStateException("Config partida incompleta en properties");
        }
        var partida = props.getPartida();
        if (partida.getDepartamentoId() == null || partida.getProvinciaId() == null || partida.getDistritoId() == null) {
            throw new IllegalStateException("Config partida incompleta en properties");
        }
        var info = distritoRepository.findUbigeoInfoByDistritoId(partida.getDistritoId())
                .orElseThrow(() -> new IllegalStateException("UBIGEO de partida inválido (ids no existen)"));
        if (!partida.getProvinciaId().equals(info.getProvinciaId())
                || !partida.getDepartamentoId().equals(info.getDepartamentoId())) {
            throw new IllegalStateException("UBIGEO de partida inconsistente (revisar ids en properties)");
        }
        if (info.getUbigeo() == null || info.getUbigeo().length() != 6) {
            throw new IllegalStateException("Distrito de partida sin UBIGEO válido");
        }
        return new AddressInfo(
                partida.getDireccion(),
                info.getUbigeo(),
                info.getDistrito(),
                info.getProvincia(),
                info.getDepartamento(),
                PAIS
        );
    }

    public AddressInfo resolvePartidaFromGuia(GuiaRemision guia) {
        if (guia == null) {
            throw new IllegalStateException("Guia no valida para partida");
        }
        return resolveFromDistrito(guia.getDistritoPartida(), guia.getDireccionPartida(), "partida");
    }

    public AddressInfo resolveLlegadaFromGuia(GuiaRemision guia) {
        if (guia == null) {
            throw new IllegalStateException("Guia no valida para llegada");
        }
        return resolveFromDistrito(guia.getDistritoLlegada(), guia.getDireccionLlegada(), "llegada");
    }

    private AddressInfo resolveFromDistrito(Distrito distrito, String direccion, String label) {
        if (distrito == null || distrito.getId() == null) {
            throw new IllegalStateException("Falta distrito valido (UBIGEO) para " + label);
        }
        if (direccion == null || direccion.isBlank()) {
            throw new IllegalStateException("Falta direccion para " + label);
        }
        var info = distritoRepository.findUbigeoInfoByDistritoId(distrito.getId())
                .orElseThrow(() -> new IllegalStateException("Falta distrito valido (UBIGEO) para " + label));
        if (info.getUbigeo() == null || info.getUbigeo().length() != 6) {
            throw new IllegalStateException("Distrito sin UBIGEO valido para " + label);
        }
        return new AddressInfo(
                direccion,
                info.getUbigeo(),
                info.getDistrito(),
                info.getProvincia(),
                info.getDepartamento(),
                PAIS
        );
    }
}
