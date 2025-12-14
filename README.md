1ra
https://docs.google.com/document/d/12h5Ek7gN-UIXECOXxj5Jwp_TUgVJINBKaQoVC9Fro2I/edit?usp=sharing
2da
https://docs.google.com/document/d/1hqXEAtBzySRmzj7nU_8RJsqsI0NeFQa_8tdCInMEsfg/edit?usp=sharing
3ra
https://docs.google.com/document/d/1hqXEAtBzySRmzj7nU_8RJsqsI0NeFQa_8tdCInMEsfg/edit?tab=t.0#heading=h.g2g2r4sg8g1s

script base de datos (postgre)

-- Crear tabla de productos
CREATE TABLE productos (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada producto
    categoria VARCHAR(255) NOT NULL,  -- Categoría del producto
    descripcion VARCHAR(255) NOT NULL,  -- Descripción del producto
    cod_inventario VARCHAR(50) UNIQUE NOT NULL,  -- Código único de inventario
    precio_unitario DECIMAL(15, 2) NOT NULL,  -- Precio unitario
    precio_compra DECIMAL(15, 2) NOT NULL,  -- Precio de compra
    precio_mayor DECIMAL(15, 2) NOT NULL,  -- Precio mayorista
    stock INT NOT NULL,  -- Cantidad disponible en inventario
    desc_area VARCHAR(255),  -- Descripción del área de almacenamiento
    estado VARCHAR(50) DEFAULT 'Activo',  -- Estado del producto (Activo, Inactivo)
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,  -- Fecha de creación
    almacen_1 INT DEFAULT 0,  -- Stock en almacén 1
    almacen_2 INT DEFAULT 0,  -- Stock en almacén 2
    almacen_3 INT DEFAULT 0,  -- Stock en almacén 3
    CONSTRAINT stock_no_negativo CHECK (stock >= 0)  -- Asegurar que el stock no sea negativo
);

-- Crear tabla de clientes
CREATE TABLE clientes (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada cliente
    ruc VARCHAR(20) NOT NULL UNIQUE,  -- RUC del cliente (único)
    nombre VARCHAR(255) NOT NULL,  -- Nombre del cliente
    domicilio_fiscal VARCHAR(255),  -- Dirección fiscal
    correo VARCHAR(255),  -- Correo electrónico
    telefono VARCHAR(15),  -- Teléfono de contacto
    estado VARCHAR(50) DEFAULT 'Activo',  -- Estado del cliente
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP  -- Fecha de creación
);

-- Crear tabla de tipos de documento
CREATE TABLE tipos_documento (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada tipo de documento
    codigo VARCHAR(50) NOT NULL UNIQUE,  -- Código del tipo de documento (Ej. "01" para factura)
    nombre VARCHAR(255) NOT NULL  -- Nombre del tipo de documento (Ej. "Factura Electrónica")
);

-- Crear tabla de facturas
CREATE TABLE facturas (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada factura
    serie VARCHAR(10) NOT NULL,  -- Serie de la factura
    numero INT NOT NULL,  -- Número de la factura
    fecha_emision DATE NOT NULL,  -- Fecha de emisión
    cliente_id BIGINT REFERENCES clientes(id) ON DELETE CASCADE,  -- ID del cliente
    total DECIMAL(15, 2) NOT NULL,  -- Total de la factura
    tipo_moneda VARCHAR(5) NOT NULL,  -- Tipo de moneda (Ej. PEN)
    tipo_operacion VARCHAR(5) NOT NULL,  -- Tipo de operación (Ej. 01 Venta Interna)
    estado VARCHAR(50) DEFAULT 'Pendiente',  -- Estado de la factura (Pagada, Pendiente)
    FOREIGN KEY (cliente_id) REFERENCES clientes(id) ON DELETE CASCADE
);

-- Crear tabla de detalles de factura
CREATE TABLE detalles_factura (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada detalle
    factura_id BIGINT REFERENCES facturas(id) ON DELETE CASCADE,  -- ID de la factura
    producto_id BIGINT REFERENCES productos(id) ON DELETE CASCADE,  -- ID del producto
    cantidad DECIMAL(15, 2) NOT NULL,  -- Cantidad de productos vendidos
    precio_unitario DECIMAL(15, 2) NOT NULL,  -- Precio unitario del producto
    subtotal DECIMAL(15, 2) NOT NULL,  -- Subtotal de la línea (cantidad * precio_unitario)
    descuento DECIMAL(15, 2) DEFAULT 0,  -- Descuento aplicado
    igv DECIMAL(15, 2) NOT NULL,  -- IGV aplicado
    monto DECIMAL(15, 2) NOT NULL,  -- Monto total de la línea
    FOREIGN KEY (factura_id) REFERENCES facturas(id) ON DELETE CASCADE,
    FOREIGN KEY (producto_id) REFERENCES productos(id) ON DELETE CASCADE
);

-- Crear tabla de notas de crédito
CREATE TABLE notas_credito (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada nota de crédito
    factura_id BIGINT REFERENCES facturas(id) ON DELETE CASCADE,  -- ID de la factura a la que pertenece la nota de crédito
    fecha_emision DATE NOT NULL,  -- Fecha de emisión
    monto DECIMAL(15, 2) NOT NULL,  -- Monto de la nota de crédito
    motivo VARCHAR(255),  -- Motivo de la nota de crédito
    FOREIGN KEY (factura_id) REFERENCES facturas(id) ON DELETE CASCADE
);

-- Crear tabla de configuración del sistema
CREATE TABLE configuracion_sistema (
    id SERIAL PRIMARY KEY,  -- Identificador único
    nombre VARCHAR(100) NOT NULL,  -- Nombre de la configuración (Ej. "Serie Inicial")
    valor VARCHAR(255) NOT NULL  -- Valor de la configuración (Ej. "F001")
);

-- Crear tabla de resumen de facturas
CREATE TABLE resumen_facturas (
    id SERIAL PRIMARY KEY,  -- Identificador único para el resumen
    fecha DATE NOT NULL,  -- Fecha del resumen
    total DECIMAL(15, 2) NOT NULL,  -- Total de las facturas en ese resumen
    enviado BOOLEAN DEFAULT FALSE,  -- Si se ha enviado a SUNAT
    fecha_envio DATE  -- Fecha de envío a SUNAT (si aplica)
);

-- Crear tabla de facturas de resumen
CREATE TABLE facturas_resumen (
    id SERIAL PRIMARY KEY,  -- Identificador único para la relación
    resumen_id BIGINT REFERENCES resumen_facturas(id) ON DELETE CASCADE,  -- ID del resumen
    factura_id BIGINT REFERENCES facturas(id) ON DELETE CASCADE  -- ID de la factura
);

-- Crear tabla de series de facturación
CREATE TABLE series_facturacion (
    id SERIAL PRIMARY KEY,  -- Identificador único
    empresa_id BIGINT NOT NULL,  -- ID de la empresa
    serie VARCHAR(50) NOT NULL,  -- Serie de la factura
    ultimo_numero INT NOT NULL,  -- Último número utilizado para la serie
    tipo_documento VARCHAR(50) NOT NULL  -- Tipo de documento (Factura, Boleta, etc.)
);

-- Crear tabla de tipos de moneda
CREATE TABLE tipos_moneda (
    id SERIAL PRIMARY KEY,  -- Identificador único
    codigo VARCHAR(5) NOT NULL,  -- Código del tipo de moneda (Ej. "PEN")
    nombre VARCHAR(50) NOT NULL  -- Nombre de la moneda (Ej. "Nuevo Sol")
);

-- Crear tabla de almacenes
CREATE TABLE almacenes (
    id SERIAL PRIMARY KEY,  -- Identificador único
    nombre VARCHAR(255) NOT NULL  -- Nombre del almacén (Ej. "Almacén Central")
);

-- Crear tabla de movimientos de productos entre almacenes
CREATE TABLE movimientos_almacen (
    id SERIAL PRIMARY KEY,  -- Identificador único para cada movimiento
    producto_id BIGINT REFERENCES productos(id) ON DELETE CASCADE,  -- ID del producto
    almacen_origen_id BIGINT REFERENCES almacenes(id) ON DELETE CASCADE,  -- Almacén de origen
    almacen_destino_id BIGINT REFERENCES almacenes(id) ON DELETE CASCADE,  -- Almacén destino
    cantidad DECIMAL(15, 2) NOT NULL,  -- Cantidad transferida
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- Fecha y hora del movimiento
    tipo_movimiento VARCHAR(50) NOT NULL  -- Tipo de movimiento (Entrada, Salida)
);
