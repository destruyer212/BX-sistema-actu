package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.catalogos.Banco;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BancoRepository extends JpaRepository<Banco, Long> {
    List<Banco> findByEstado(EstadoRegistro estado);
}
