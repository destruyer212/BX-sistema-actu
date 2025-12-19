package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Banco;
import com.factura.sistemafactura.entity.EstadoRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BancoRepository extends JpaRepository<Banco, Long> {
    List<Banco> findByEstado(EstadoRegistro estado);
}
