ALTER TABLE comprobante_cuota
  ADD COLUMN codigo_pago_banco_fuente ENUM('MANUAL_CUOTA','AUTOCOMPLETADO_PAGO') NULL AFTER codigo_pago_banco,
  ADD COLUMN codigo_pago_banco_fecha DATETIME NULL AFTER codigo_pago_banco_fuente,
  ADD COLUMN codigo_pago_banco_usuario_id INT NULL AFTER codigo_pago_banco_fecha,
  ADD CONSTRAINT fk_cc_codigo_pago_banco_usuario
    FOREIGN KEY (codigo_pago_banco_usuario_id) REFERENCES usuarios(id);
