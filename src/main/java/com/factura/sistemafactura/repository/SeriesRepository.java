package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Series;
import com.factura.sistemafactura.entity.TipoSerie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface SeriesRepository extends JpaRepository<Series, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Series> findByTipoAndSerieAndActivoTrue(TipoSerie tipo, String serie);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Series> findFirstByTipoAndActivoTrue(TipoSerie tipo);
}
