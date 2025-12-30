CREATE TABLE operacion_compra (
  id INT NOT NULL AUTO_INCREMENT,
  origen ENUM('COMPRA_DIRECTA','INVENTARIO') NOT NULL,
  proveedor_id INT NULL,
  fecha_operacion TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  creado_por INT NOT NULL,
  observacion VARCHAR(255) DEFAULT NULL,
  regularizado_por INT NULL,
  fecha_regularizacion TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_oc_fecha (fecha_operacion),
  KEY idx_oc_proveedor (proveedor_id),
  KEY fk_oc_creado_por (creado_por),
  KEY fk_oc_regularizado_por (regularizado_por),
  CONSTRAINT fk_oc_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedor (id),
  CONSTRAINT fk_oc_creado_por FOREIGN KEY (creado_por) REFERENCES usuarios (id),
  CONSTRAINT fk_oc_regularizado_por FOREIGN KEY (regularizado_por) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE movimiento_stock
  ADD COLUMN operacion_compra_id INT NULL,
  ADD KEY idx_mov_operacion_compra (operacion_compra_id),
  ADD CONSTRAINT fk_mov_operacion_compra FOREIGN KEY (operacion_compra_id) REFERENCES operacion_compra (id);

ALTER TABLE movimiento_compra
  MODIFY COLUMN proveedor_id INT NULL,
  MODIFY COLUMN costo_unitario DECIMAL(10,2) NULL,
  ADD COLUMN regularizado_por INT NULL,
  ADD COLUMN fecha_regularizacion TIMESTAMP NULL DEFAULT NULL,
  ADD KEY fk_mc_regularizado_por (regularizado_por),
  ADD CONSTRAINT fk_mc_regularizado_por FOREIGN KEY (regularizado_por) REFERENCES usuarios (id);

ALTER TABLE movimiento_compra_comprobante
  ADD COLUMN operacion_compra_id INT NULL,
  ADD KEY idx_mcc_operacion (operacion_compra_id),
  ADD CONSTRAINT fk_mcc_operacion FOREIGN KEY (operacion_compra_id) REFERENCES operacion_compra (id);
