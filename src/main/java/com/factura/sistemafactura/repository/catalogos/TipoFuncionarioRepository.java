package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoFuncionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TipoFuncionarioRepository extends JpaRepository<TipoFuncionario, Long> {
    List<TipoFuncionario> findByEstado(EstadoRegistro estado);
    Optional<TipoFuncionario> findByCodigoIgnoreCase(String codigo);
}
