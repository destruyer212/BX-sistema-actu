ALTER TABLE comprobante_cuota
  ADD COLUMN origen_deuda ENUM('LETRAS','ABONOS') NOT NULL DEFAULT 'LETRAS' AFTER estado,
  ADD INDEX idx_cc_origen_deuda (origen_deuda);
