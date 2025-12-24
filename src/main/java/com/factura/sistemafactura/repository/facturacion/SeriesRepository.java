package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.Series;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface SeriesRepository extends JpaRepository<Series, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Series> findByTipoAndSerieAndActivoTrue(TipoSerie tipo, String serie);

    Optional<Series> findFirstByTipoAndSerieAndActivoTrue(TipoSerie tipo, String serie);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Series> findFirstByTipoAndActivoTrue(TipoSerie tipo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Series s where s.tipo = :tipo and s.activo = true")
    Optional<Series> findActiveByTipoForUpdate(@Param("tipo") TipoSerie tipo);
}
