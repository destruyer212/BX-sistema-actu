package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.entity.facturacion.Series;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.repository.facturacion.SeriesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeriesService {

    private final SeriesRepository seriesRepository;

    public SeriesService(SeriesRepository seriesRepository) {
        this.seriesRepository = seriesRepository;
    }

    @Transactional
    public int getNextCorrelativoAndUpdate(TipoSerie tipo) {
        Series serie = seriesRepository.findActiveByTipoForUpdate(tipo)
                .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo));
        int nuevo = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
        serie.setCorrelativoActual(nuevo);
        seriesRepository.save(serie);
        return nuevo;
    }

    @Transactional
    public int getNextCorrelativoAndUpdate(TipoSerie tipo, String seriePreferida) {
        if (seriePreferida == null || seriePreferida.isBlank()) {
            return getNextCorrelativoAndUpdate(tipo);
        }
        Series serie = seriesRepository.findByTipoAndSerieAndActivoTrue(tipo, seriePreferida.trim())
                .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo + " " + seriePreferida.trim()));
        int nuevo = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
        serie.setCorrelativoActual(nuevo);
        seriesRepository.save(serie);
        return nuevo;
    }

    @Transactional(readOnly = true)
    public int peekNextCorrelativo(TipoSerie tipo, String seriePreferida) {
        Series serie = seriePreferida != null && !seriePreferida.isBlank()
                ? seriesRepository.findFirstByTipoAndSerieAndActivoTrue(tipo, seriePreferida.trim())
                        .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo + " " + seriePreferida.trim()))
                : seriesRepository.findFirstByTipoAndActivoTrue(tipo)
                        .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo));
        return (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
    }

    @Transactional
    public NumeroDocumento siguiente(TipoSerie tipo, String seriePreferida) {
        Series serie = seriePreferida != null && !seriePreferida.isBlank()
                ? seriesRepository.findByTipoAndSerieAndActivoTrue(tipo, seriePreferida.trim())
                        .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo + " " + seriePreferida.trim()))
                : seriesRepository.findFirstByTipoAndActivoTrue(tipo)
                        .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo));
        int nuevo = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
        serie.setCorrelativoActual(nuevo);
        seriesRepository.save(serie);
        String numero = serie.getSerie() + "-" + String.format("%08d", nuevo);
        return new NumeroDocumento(serie.getSerie(), nuevo, numero);
    }

    @Transactional
    public NumeroDocumento siguienteActivo(TipoSerie tipo) {
        Series serie = seriesRepository.findActiveByTipoForUpdate(tipo)
                .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo));
        int nuevo = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
        serie.setCorrelativoActual(nuevo);
        seriesRepository.save(serie);
        String numero = serie.getSerie() + "-" + String.format("%08d", nuevo);
        return new NumeroDocumento(serie.getSerie(), nuevo, numero);
    }

    @Transactional(readOnly = true)
    public Series obtenerSerieActiva(TipoSerie tipo) {
        return seriesRepository.findFirstByTipoAndActivoTrue(tipo)
                .orElseThrow(() -> new IllegalArgumentException("No hay serie activa configurada para " + tipo));
    }

}
