ALTER TABLE nota_pedido
  ADD COLUMN fecha_cancelacion DATETIME NULL AFTER fecha_aprobacion,
  ADD COLUMN cancelado_por INT NULL AFTER fecha_cancelacion,
  ADD COLUMN motivo_cancelacion VARCHAR(255) NULL AFTER cancelado_por,
  ADD INDEX fk_np_cancelado_por (cancelado_por),
  ADD CONSTRAINT fk_np_cancelado_por
    FOREIGN KEY (cancelado_por) REFERENCES usuarios(id);
