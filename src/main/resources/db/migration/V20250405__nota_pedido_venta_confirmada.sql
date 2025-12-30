ALTER TABLE nota_pedido
  ADD COLUMN venta_confirmada TINYINT(1) NOT NULL DEFAULT 0 AFTER motivo_cancelacion,
  ADD COLUMN fecha_venta_confirmada DATETIME NULL AFTER venta_confirmada,
  ADD COLUMN venta_confirmada_por INT NULL AFTER fecha_venta_confirmada,
  ADD COLUMN motivo_venta_confirmada VARCHAR(255) NULL AFTER venta_confirmada_por,
  ADD INDEX idx_np_venta_confirmada (venta_confirmada),
  ADD INDEX fk_np_venta_confirmada_por (venta_confirmada_por),
  ADD CONSTRAINT fk_np_venta_confirmada_por
    FOREIGN KEY (venta_confirmada_por) REFERENCES usuarios(id);
