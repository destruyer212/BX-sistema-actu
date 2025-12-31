package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteCuotaLetra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComprobanteCuotaLetraRepository extends JpaRepository<ComprobanteCuotaLetra, Long> {
    Optional<ComprobanteCuotaLetra> findByCuotaId(Long cuotaId);

    List<ComprobanteCuotaLetra> findByCuotaIdIn(List<Long> cuotaIds);

    boolean existsByCuotaIdIn(List<Long> cuotaIds);

    void deleteByCuotaIdIn(List<Long> cuotaIds);
}
