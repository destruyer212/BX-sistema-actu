package com.factura.sistemafactura.repository.ubigeo;

import com.factura.sistemafactura.entity.ubigeo.Distrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DistritoRepository extends JpaRepository<Distrito, Long> {
    List<Distrito> findByProvinciaIdAndEstadoOrderByNombreAsc(Long provinciaId, String estado);

    @Query("select d.codigo as ubigeo, d.nombre as distrito, p.nombre as provincia, dep.nombre as departamento, " +
            "p.id as provinciaId, dep.id as departamentoId " +
            "from Distrito d join d.provincia p join p.departamento dep where d.id = :distritoId")
    Optional<UbigeoInfoProjection> findUbigeoInfoByDistritoId(@Param("distritoId") Long distritoId);

    interface UbigeoInfoProjection {
        String getUbigeo();
        String getDistrito();
        String getProvincia();
        String getDepartamento();
        Long getProvinciaId();
        Long getDepartamentoId();
    }
}
