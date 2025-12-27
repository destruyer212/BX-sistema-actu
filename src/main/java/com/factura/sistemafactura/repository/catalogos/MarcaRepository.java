package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.catalogos.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MarcaRepository extends JpaRepository<Marca, Long>, JpaSpecificationExecutor<Marca> {
    Optional<Marca> findByNombreIgnoreCase(String nombre);

    @Query("select m.id, m.nombre from Marca m")
    List<Object[]> findAllIdNombre();
}
