CREATE TABLE tipo_cliente (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(50) NOT NULL,
  descripcion VARCHAR(255) NULL,
  estado ENUM('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


CREATE TABLE cliente (
  id INT AUTO_INCREMENT PRIMARY KEY,
  tipo_cliente_id INT NOT NULL,
  tipo_persona_id INT NOT NULL,
  tipo_documento_id INT NOT NULL,
  numero_documento VARCHAR(30) NOT NULL,
  ruc VARCHAR(30) NULL,
  razon_social VARCHAR(255) NULL,
  apellido_paterno VARCHAR(80) NULL,
  apellido_materno VARCHAR(80) NULL,
  nombres VARCHAR(120) NULL,
  sexo ENUM('M','F','O') NULL,
  fecha_nacimiento DATE NULL,
  departamento_id INT NULL,
  provincia_id INT NULL,
  distrito_id INT NULL,
  direccion VARCHAR(255) NULL,
  telefono VARCHAR(30) NULL,
  celular VARCHAR(30) NULL,
  email VARCHAR(120) NULL,
  estado ENUM('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  creado_por INT NOT NULL,
  editado_por INT NULL,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_edicion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_cliente_tipo_cliente FOREIGN KEY (tipo_cliente_id) REFERENCES tipo_cliente(id),
  CONSTRAINT fk_cliente_tipo_persona FOREIGN KEY (tipo_persona_id) REFERENCES tipo_persona(id),
  CONSTRAINT fk_cliente_tipo_documento FOREIGN KEY (tipo_documento_id) REFERENCES tipo_documento(id),
  CONSTRAINT fk_cliente_departamento FOREIGN KEY (departamento_id) REFERENCES departamento(id),
  CONSTRAINT fk_cliente_provincia FOREIGN KEY (provincia_id) REFERENCES provincia(id),
  CONSTRAINT fk_cliente_distrito FOREIGN KEY (distrito_id) REFERENCES distrito(id),
  CONSTRAINT fk_cliente_creado_por FOREIGN KEY (creado_por) REFERENCES usuarios(id),
  CONSTRAINT fk_cliente_editado_por FOREIGN KEY (editado_por) REFERENCES usuarios(id)
);

-- Descuentos por ítem
ALTER TABLE nota_pedido
  ADD COLUMN ajuste_tipo ENUM('DESCUENTO','INCREMENTO') NULL,
  ADD COLUMN ajuste_forma ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN ajuste_valor DECIMAL(12,2) NULL,
  ADD COLUMN ajuste_monto DECIMAL(12,2) NOT NULL DEFAULT 0;

ALTER TABLE comprobante_venta
  ADD COLUMN ajuste_tipo ENUM('DESCUENTO','INCREMENTO') NULL,
  ADD COLUMN ajuste_forma ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN ajuste_valor DECIMAL(12,2) NULL,
  ADD COLUMN ajuste_monto DECIMAL(12,2) NOT NULL DEFAULT 0;

-- Permitir numeración nula en borradores
ALTER TABLE comprobante_venta
  MODIFY serie VARCHAR(4) NULL,
  MODIFY correlativo INT NULL,
  MODIFY numero VARCHAR(20) NULL;

ALTER TABLE nota_credito
  ADD COLUMN ajuste_tipo ENUM('DESCUENTO','INCREMENTO') NULL,
  ADD COLUMN ajuste_forma ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN ajuste_valor DECIMAL(12,2) NULL,
  ADD COLUMN ajuste_monto DECIMAL(12,2) NOT NULL DEFAULT 0;

  
CREATE TABLE nota_pedido_detalle_almacen (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nota_pedido_detalle_id INT NOT NULL,
  almacen_id INT NOT NULL,
  cantidad INT NOT NULL,
  CONSTRAINT fk_npda_det FOREIGN KEY (nota_pedido_detalle_id) REFERENCES nota_pedido_detalle(id),
  CONSTRAINT fk_npda_alm FOREIGN KEY (almacen_id) REFERENCES almacen(id)
);

CREATE TABLE conductores (
  id INT AUTO_INCREMENT PRIMARY KEY,
  tipo_persona_id INT NOT NULL,
  tipo_documento_id INT NOT NULL,
  numero_documento VARCHAR(20) NOT NULL,
  nombres VARCHAR(120) NOT NULL,
  apellidos VARCHAR(120) NOT NULL,
  telefono VARCHAR(20) NULL,
  celular VARCHAR(20) NULL,
  email VARCHAR(120) NULL,
  direccion VARCHAR(200) NULL,
  numero_licencia VARCHAR(30) NOT NULL,
  categoria_licencia VARCHAR(20) NULL,
  fecha_emision_licencia DATE NULL,
  fecha_vencimiento_licencia DATE NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  fecha_baja TIMESTAMP NULL DEFAULT NULL,
  creado_por INT NOT NULL,
  editado_por INT NULL,
  inactivado_por INT NULL,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_conductor_documento
    UNIQUE (tipo_documento_id, numero_documento),
  CONSTRAINT uk_conductor_licencia
    UNIQUE (numero_licencia),
  CONSTRAINT fk_conductor_tipo_persona
    FOREIGN KEY (tipo_persona_id) REFERENCES tipo_persona(id),
  CONSTRAINT fk_conductor_tipo_documento
    FOREIGN KEY (tipo_documento_id) REFERENCES tipo_documento(id),
  CONSTRAINT fk_conductor_creado_por
    FOREIGN KEY (creado_por) REFERENCES usuarios(id),
  CONSTRAINT fk_conductor_editado_por
    FOREIGN KEY (editado_por) REFERENCES usuarios(id),
  CONSTRAINT fk_conductor_inactivado_por
    FOREIGN KEY (inactivado_por) REFERENCES usuarios(id)
);

-- Guia de remision: estado + numeracion nullable para borrador
ALTER TABLE guia_remision
  MODIFY estado ENUM('REGISTRADA','EMITIDA','ANULADA') NOT NULL DEFAULT 'REGISTRADA',
  MODIFY serie VARCHAR(10) NULL,
  MODIFY correlativo INT NULL;

ALTER TABLE guia_remision
  ADD COLUMN origen_tipo ENUM('NOTA_PEDIDO','COMPROBANTE') NOT NULL AFTER cliente_id,
  ADD COLUMN origen_id INT NOT NULL AFTER origen_tipo;

-- Inventario pendientes (jobs)
CREATE TABLE inventario_job (
  id INT AUTO_INCREMENT PRIMARY KEY,
  estado VARCHAR(20) NOT NULL,
  total INT NOT NULL DEFAULT 0,
  done INT NOT NULL DEFAULT 0,
  error_msg VARCHAR(255) NULL,
  creado_por INT NOT NULL,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_inventario_job_creado_por FOREIGN KEY (creado_por) REFERENCES usuarios(id)
);

CREATE TABLE inventario_job_item (
  id INT AUTO_INCREMENT PRIMARY KEY,
  job_id INT NOT NULL,
  movimiento_stock_id INT NOT NULL,
  estado VARCHAR(20) NOT NULL,
  error_msg VARCHAR(255) NULL,
  fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_inventario_job_item_job FOREIGN KEY (job_id) REFERENCES inventario_job(id),
  CONSTRAINT fk_inventario_job_item_mov FOREIGN KEY (movimiento_stock_id) REFERENCES movimiento_stock(id),
  INDEX idx_inventario_job_item_job (job_id)
);
