package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.NotaPedido;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PedidoRepository extends JpaRepository<NotaPedido, Long> {

    @Query("""
        SELECT p FROM NotaPedido p
        LEFT JOIN FETCH p.cliente
        LEFT JOIN FETCH p.detalles d
        LEFT JOIN FETCH d.producto
        WHERE p.id = :id
    """)
    Optional<NotaPedido> findByIdConTodo(@Param("id") Long id);
}
