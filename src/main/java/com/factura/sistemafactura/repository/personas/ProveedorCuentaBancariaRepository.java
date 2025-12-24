package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.ProveedorCuentaBancaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProveedorCuentaBancariaRepository extends JpaRepository<ProveedorCuentaBancaria, Long> {
    Optional<ProveedorCuentaBancaria> findByNumeroCuenta(String numeroCuenta);
}
