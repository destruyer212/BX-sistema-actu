ALTER TABLE comprobante_cuota
  ADD COLUMN origen_override TINYINT(1) NOT NULL DEFAULT 0 AFTER origen_deuda,
  ADD COLUMN origen_real ENUM('LETRAS','ABONOS') NULL AFTER origen_override,
  ADD COLUMN origen_override_usuario_id INT NULL AFTER origen_real,
  ADD COLUMN origen_override_fecha DATETIME NULL AFTER origen_override_usuario_id,
  ADD CONSTRAINT fk_cc_origen_override_usuario
    FOREIGN KEY (origen_override_usuario_id) REFERENCES usuarios(id);
