package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.entity.Series;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.repository.SeriesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeriesService {

    private final SeriesRepository seriesRepository;

    public SeriesService(SeriesRepository seriesRepository) {
        this.seriesRepository = seriesRepository;
    }

    @Transactional
    public NumeroDocumento siguiente(TipoSerie tipo, String seriePreferida) {
        Series serie = seriePreferida != null && !seriePreferida.isBlank()
                ? seriesRepository.findByTipoAndSerieAndActivoTrue(tipo, seriePreferida.trim())
                        .orElseThrow(() -> new IllegalStateException("Serie no encontrada o inactiva: " + seriePreferida))
                : seriesRepository.findFirstByTipoAndActivoTrue(tipo)
                        .orElseThrow(() -> new IllegalStateException("No hay series activas para: " + tipo));
        int nuevo = (serie.getCorrelativoActual() == null ? 0 : serie.getCorrelativoActual()) + 1;
        serie.setCorrelativoActual(nuevo);
        seriesRepository.save(serie);
        String numero = serie.getSerie() + "-" + String.format("%08d", nuevo);
        return new NumeroDocumento(serie.getSerie(), nuevo, numero);
    }
}
