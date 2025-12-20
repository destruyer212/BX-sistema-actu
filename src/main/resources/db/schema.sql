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
ALTER TABLE nota_pedido_detalle
  ADD COLUMN descuento_tipo ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN descuento_valor DECIMAL(12,2) NOT NULL DEFAULT 0;

ALTER TABLE comprobante_venta_detalle
  ADD COLUMN descuento_tipo ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN descuento_valor DECIMAL(12,2) NOT NULL DEFAULT 0;

ALTER TABLE nota_credito_detalle
  ADD COLUMN descuento_tipo ENUM('MONTO','PORCENTAJE') NULL,
  ADD COLUMN descuento_valor DECIMAL(12,2) NOT NULL DEFAULT 0;

ALTER TABLE nota_pedido_detalle
  ADD COLUMN incremento_tipo ENUM('MONTO','PORCENTAJE') NULL AFTER descuento_valor,
  ADD COLUMN incremento_valor DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER incremento_tipo;

ALTER TABLE comprobante_venta_detalle
  ADD COLUMN incremento_tipo ENUM('MONTO','PORCENTAJE') NULL AFTER descuento_valor,
  ADD COLUMN incremento_valor DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER incremento_tipo;

ALTER TABLE nota_credito_detalle
  ADD COLUMN incremento_tipo ENUM('MONTO','PORCENTAJE') NULL AFTER descuento_valor,
  ADD COLUMN incremento_valor DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER incremento_tipo;

CREATE TABLE nota_pedido_detalle_almacen (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nota_pedido_detalle_id INT NOT NULL,
  almacen_id INT NOT NULL,
  cantidad INT NOT NULL,
  CONSTRAINT fk_npda_det FOREIGN KEY (nota_pedido_detalle_id) REFERENCES nota_pedido_detalle(id),
  CONSTRAINT fk_npda_alm FOREIGN KEY (almacen_id) REFERENCES almacen(id)
);
