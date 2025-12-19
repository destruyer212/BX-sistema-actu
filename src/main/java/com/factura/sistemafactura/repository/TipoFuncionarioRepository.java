package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoFuncionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TipoFuncionarioRepository extends JpaRepository<TipoFuncionario, Long> {
    List<TipoFuncionario> findByEstado(EstadoRegistro estado);
    Optional<TipoFuncionario> findByCodigoIgnoreCase(String codigo);
}
