package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.catalogos.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long>, JpaSpecificationExecutor<Categoria> {
    @Query("select count(c) > 0 from Categoria c where lower(trim(c.nombre)) = lower(trim(:nombre))")
    boolean existsByNombreNormalizado(@Param("nombre") String nombre);

    @Query("select count(c) > 0 from Categoria c where lower(trim(c.nombre)) = lower(trim(:nombre)) and c.id <> :excludeId")
    boolean existsByNombreNormalizadoAndIdNot(@Param("nombre") String nombre, @Param("excludeId") Long excludeId);

    @Query("select c from Categoria c where trim(c.nombre) in :nombres")
    List<Categoria> findByNombreTrimmedIn(@Param("nombres") Collection<String> nombres);
}
