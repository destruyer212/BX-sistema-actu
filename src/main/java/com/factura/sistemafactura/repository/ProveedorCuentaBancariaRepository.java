package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ProveedorCuentaBancaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProveedorCuentaBancariaRepository extends JpaRepository<ProveedorCuentaBancaria, Long> {
    Optional<ProveedorCuentaBancaria> findByNumeroCuenta(String numeroCuenta);
}
