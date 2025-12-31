-- MySQL dump 10.13  Distrib 8.4.7, for macos26.1 (arm64)
--
-- Host: database-1.ctkymueckpnp.us-east-2.rds.amazonaws.com    Database: testPermisos
-- ------------------------------------------------------
-- Server version	8.0.43

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `almacen`
--

DROP TABLE IF EXISTS `almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `almacen` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` int DEFAULT NULL,
  `ubicacion` varchar(255) DEFAULT NULL,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL,
  `estado` enum('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  `descripcion` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `almacen_ubicacion`
--

DROP TABLE IF EXISTS `almacen_ubicacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `almacen_ubicacion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `almacen_id` int NOT NULL,
  `codigo` varchar(50) NOT NULL,
  `nombre` varchar(255) NOT NULL,
  `estado` enum('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_almacen_codigo` (`almacen_id`,`codigo`),
  CONSTRAINT `fk_au_almacen` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `banco`
--

DROP TABLE IF EXISTS `banco`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `banco` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) NOT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `categoria`
--

DROP TABLE IF EXISTS `categoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categoria` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) NOT NULL,
  `nombre_normalizado` varchar(255) GENERATED ALWAYS AS (lower(trim(`nombre`))) STORED,
  `detalle` text,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_categoria_nombre_normalizado` (`nombre_normalizado`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `cliente`
--

DROP TABLE IF EXISTS `cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cliente` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo_cliente_id` int NOT NULL,
  `tipo_persona_id` int NOT NULL,
  `tipo_documento_id` int NOT NULL,
  `numero_documento` varchar(30) NOT NULL,
  `ruc` varchar(11) DEFAULT NULL,
  `representante_dni` varchar(8) DEFAULT NULL,
  `representante_nombres` varchar(120) DEFAULT NULL,
  `razon_social` varchar(255) DEFAULT NULL,
  `apellido_paterno` varchar(80) DEFAULT NULL,
  `apellido_materno` varchar(80) DEFAULT NULL,
  `nombres` varchar(120) DEFAULT NULL,
  `sexo` enum('M','F','O') DEFAULT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `departamento_id` int DEFAULT NULL,
  `provincia_id` int DEFAULT NULL,
  `distrito_id` int DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `telefono` varchar(30) DEFAULT NULL,
  `celular` varchar(30) DEFAULT NULL,
  `email` varchar(120) DEFAULT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cliente_doc_principal` (`tipo_documento_id`,`numero_documento`),
  UNIQUE KEY `uk_cliente_rep_dni` (`representante_dni`),
  KEY `fk_cliente_tipo_cliente` (`tipo_cliente_id`),
  KEY `fk_cliente_tipo_persona` (`tipo_persona_id`),
  KEY `fk_cliente_tipo_documento` (`tipo_documento_id`),
  KEY `fk_cliente_creado_por` (`creado_por`),
  KEY `fk_cliente_editado_por` (`editado_por`),
  KEY `fk_cliente_departamento` (`departamento_id`),
  KEY `fk_cliente_provincia` (`provincia_id`),
  KEY `fk_cliente_distrito` (`distrito_id`),
  CONSTRAINT `fk_cliente_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cliente_departamento` FOREIGN KEY (`departamento_id`) REFERENCES `departamento` (`id`),
  CONSTRAINT `fk_cliente_distrito` FOREIGN KEY (`distrito_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_cliente_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cliente_provincia` FOREIGN KEY (`provincia_id`) REFERENCES `provincia` (`id`),
  CONSTRAINT `fk_cliente_tipo_cliente` FOREIGN KEY (`tipo_cliente_id`) REFERENCES `tipo_cliente` (`id`),
  CONSTRAINT `fk_cliente_tipo_documento` FOREIGN KEY (`tipo_documento_id`) REFERENCES `tipo_documento` (`id`),
  CONSTRAINT `fk_cliente_tipo_persona` FOREIGN KEY (`tipo_persona_id`) REFERENCES `tipo_persona` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_cuota`
--

DROP TABLE IF EXISTS `comprobante_cuota`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_cuota` (
  `id` int NOT NULL AUTO_INCREMENT,
  `comprobante_id` int NOT NULL,
  `nro_cuota` int NOT NULL,
  `fecha_vencimiento` date NOT NULL,
  `monto` decimal(12,2) NOT NULL,
  `estado` enum('PENDIENTE','PAGADA','VENCIDA','ANULADA') NOT NULL DEFAULT 'PENDIENTE',
  `origen_deuda` enum('LETRAS','ABONOS') NOT NULL DEFAULT 'LETRAS',
  `origen_override` tinyint(1) NOT NULL DEFAULT '0',
  `origen_real` enum('LETRAS','ABONOS') DEFAULT NULL,
  `origen_override_usuario_id` int DEFAULT NULL,
  `origen_override_fecha` datetime DEFAULT NULL,
  `codigo_pago_banco` varchar(60) DEFAULT NULL,
  `codigo_pago_banco_fuente` enum('MANUAL_CUOTA','AUTOCOMPLETADO_PAGO') DEFAULT NULL,
  `codigo_pago_banco_fecha` datetime DEFAULT NULL,
  `codigo_pago_banco_usuario_id` int DEFAULT NULL,
  `monto_pagado` decimal(12,2) NOT NULL DEFAULT '0.00',
  `fecha_pago` date DEFAULT NULL,
  `referencia_pago` varchar(120) DEFAULT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  `creado_por` int NOT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cc_comp_cuota` (`comprobante_id`,`nro_cuota`),
  KEY `fk_cc_user` (`creado_por`),
  KEY `fk_cc_codigo_pago_banco_usuario` (`codigo_pago_banco_usuario_id`),
  KEY `fk_cc_origen_override_usuario` (`origen_override_usuario_id`),
  KEY `idx_cc_origen_deuda` (`origen_deuda`),
  KEY `idx_cc_estado_venc` (`estado`,`fecha_vencimiento`),
  CONSTRAINT `fk_cc_comp` FOREIGN KEY (`comprobante_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_cc_codigo_pago_banco_usuario` FOREIGN KEY (`codigo_pago_banco_usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cc_origen_override_usuario` FOREIGN KEY (`origen_override_usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cc_user` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=48 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_cuota_letra`
--

DROP TABLE IF EXISTS `comprobante_cuota_letra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_cuota_letra` (
  `id` int NOT NULL AUTO_INCREMENT,
  `cuota_id` int NOT NULL,
  `estado` enum('ASIGNADA','ANULADA') NOT NULL DEFAULT 'ASIGNADA',
  `fecha_asignacion` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `asignada_por` int DEFAULT NULL,
  `anulado_por` int DEFAULT NULL,
  `fecha_anulacion` datetime DEFAULT NULL,
  `anulado_motivo` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ccl_cuota` (`cuota_id`),
  KEY `fk_ccl_asignada_por` (`asignada_por`),
  KEY `fk_ccl_anulado_por` (`anulado_por`),
  CONSTRAINT `fk_ccl_cuota` FOREIGN KEY (`cuota_id`) REFERENCES `comprobante_cuota` (`id`),
  CONSTRAINT `fk_ccl_asignada_por` FOREIGN KEY (`asignada_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_ccl_anulado_por` FOREIGN KEY (`anulado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=501 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_nota`
--

DROP TABLE IF EXISTS `comprobante_nota`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_nota` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo` enum('CREDITO','DEBITO') NOT NULL,
  `serie` varchar(4) NOT NULL,
  `correlativo` int NOT NULL,
  `numero` varchar(30) GENERATED ALWAYS AS (concat(`serie`,_utf8mb4'-',lpad(`correlativo`,8,_utf8mb4'0'))) STORED,
  `comprobante_ref_id` int NOT NULL,
  `comprobante_ref_tipo` enum('FACTURA','BOLETA') NOT NULL,
  `comprobante_ref_serie` varchar(4) NOT NULL,
  `comprobante_ref_correlativo` int NOT NULL,
  `comprobante_ref_numero` varchar(30) NOT NULL,
  `motivo_codigo` varchar(4) NOT NULL,
  `motivo_descripcion` varchar(255) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `moneda` enum('PEN','USD') NOT NULL DEFAULT 'PEN',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `estado` enum('BORRADOR','EMITIDA','ANULADA','ANULADO_POR_NC') NOT NULL DEFAULT 'BORRADOR',
  `sunat_estado` enum('PENDIENTE','ACEPTADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  `sunat_ticket` varchar(50) DEFAULT NULL,
  `sunat_hash` varchar(1024) DEFAULT NULL,
  `sunat_mensaje` varchar(255) DEFAULT NULL,
  `fecha_envio_sunat` timestamp NULL DEFAULT NULL,
  `fecha_respuesta_sunat` timestamp NULL DEFAULT NULL,
  `fecha_emision` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `usuario_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cn_serie_correlativo` (`serie`,`correlativo`),
  KEY `fk_cn_ref` (`comprobante_ref_id`),
  KEY `fk_cn_usuario` (`usuario_id`),
  CONSTRAINT `fk_cn_ref` FOREIGN KEY (`comprobante_ref_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_cn_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_nota_detalle`
--

DROP TABLE IF EXISTS `comprobante_nota_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_nota_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_id` int NOT NULL,
  `producto_id` int NOT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `subtotal_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `precio_incluye_igv` tinyint(1) NOT NULL DEFAULT '1',
  `comprobante_detalle_ref_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_cnd_nota` (`nota_id`),
  KEY `fk_cnd_producto` (`producto_id`),
  CONSTRAINT `fk_cnd_nota` FOREIGN KEY (`nota_id`) REFERENCES `comprobante_nota` (`id`),
  CONSTRAINT `fk_cnd_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_pago`
--

DROP TABLE IF EXISTS `comprobante_pago`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_pago` (
  `id` int NOT NULL AUTO_INCREMENT,
  `cliente_id` int NOT NULL,
  `comprobante_id` int DEFAULT NULL,
  `fecha_pago` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `moneda` enum('PEN','USD') NOT NULL DEFAULT 'PEN',
  `monto_total` decimal(12,2) NOT NULL,
  `referencia_banco` varchar(80) NOT NULL,
  `banco` varchar(60) DEFAULT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  `registrado_por` int NOT NULL,
  `evidencia_url` varchar(500) DEFAULT NULL,
  `evidencia_nombre` varchar(255) DEFAULT NULL,
  `evidencia_mime` varchar(80) DEFAULT NULL,
  `evidencia_fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `evidencia_usuario_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_cp_cliente` (`cliente_id`),
  KEY `fk_cp_comprobante` (`comprobante_id`),
  KEY `fk_cp_usuario` (`registrado_por`),
  KEY `fk_cp_evidencia_usuario` (`evidencia_usuario_id`),
  CONSTRAINT `fk_cp_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_cp_comprobante` FOREIGN KEY (`comprobante_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_cp_evidencia_usuario` FOREIGN KEY (`evidencia_usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cp_usuario` FOREIGN KEY (`registrado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_pago_detalle`
--

DROP TABLE IF EXISTS `comprobante_pago_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_pago_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `pago_id` int NOT NULL,
  `cuota_id` int NOT NULL,
  `monto_aplicado` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pago_cuota` (`pago_id`,`cuota_id`),
  KEY `fk_cpd_cuota` (`cuota_id`),
  CONSTRAINT `fk_cpd_cuota` FOREIGN KEY (`cuota_id`) REFERENCES `comprobante_cuota` (`id`),
  CONSTRAINT `fk_cpd_pago` FOREIGN KEY (`pago_id`) REFERENCES `comprobante_pago` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `comprobante_venta`
--

DROP TABLE IF EXISTS `comprobante_venta`;
/*!40101 SET @sav ed_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_venta` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo` enum('FACTURA','BOLETA') NOT NULL,
  `serie` varchar(4) DEFAULT NULL,
  `correlativo` int DEFAULT NULL,
  `numero` varchar(30) DEFAULT NULL,
  `nota_pedido_id` int DEFAULT NULL,
  `cliente_id` int NOT NULL,
  `receptor_tipo_doc` varchar(2) DEFAULT NULL,
  `receptor_num_doc` varchar(15) DEFAULT NULL,
  `receptor_nombre` varchar(255) DEFAULT NULL,
  `almacen_id` int NOT NULL,
  `estado` enum('BORRADOR','EMITIDA','ANULADO_POR_BAJA','ANULADO_POR_NC') NOT NULL DEFAULT 'BORRADOR',
  `sunat_estado` enum('PENDIENTE','ACEPTADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  `sunat_ticket` varchar(50) DEFAULT NULL,
  `sunat_hash` text DEFAULT NULL,
  `sunat_baja_ticket` varchar(50) DEFAULT NULL,
  `sunat_baja_estado` enum('PENDIENTE','ACEPTADA','RECHAZADA') DEFAULT NULL,
  `sunat_baja_mensaje` varchar(255) DEFAULT NULL,
  `sunat_baja_ra_serie` varchar(20) DEFAULT NULL,
  `sunat_baja_ra_correlativo` varchar(10) DEFAULT NULL,
  `sunat_baja_motivo_codigo` varchar(4) DEFAULT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  `igv` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `usuario_id` int NOT NULL,
  `funcionario_id` int DEFAULT NULL,
  `fecha_emision` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `ajuste_tipo` enum('DESCUENTO','INCREMENTO') DEFAULT NULL,
  `ajuste_forma` enum('MONTO','PORCENTAJE') DEFAULT NULL,
  `ajuste_valor` decimal(12,2) DEFAULT NULL,
  `ajuste_monto` decimal(12,2) NOT NULL DEFAULT '0.00',
  `sunat_mensaje` varchar(255) DEFAULT NULL,
  `fecha_envio_baja` timestamp NULL DEFAULT NULL,
  `fecha_respuesta_baja` timestamp NULL DEFAULT NULL,
  `fecha_envio_sunat` timestamp NULL DEFAULT NULL,
  `fecha_respuesta_sunat` timestamp NULL DEFAULT NULL,
  `forma_pago` enum('CONTADO','CREDITO') NOT NULL DEFAULT 'CONTADO',
  `tipo_pago` enum('EFECTIVO','TRANSFERENCIA','YAPE','PLIN','DEPOSITO','LETRAS','ABONOS') NOT NULL,
  `numero_cuotas` int DEFAULT NULL,
  `dias_entre_cuotas` int DEFAULT NULL,
  `fecha_primer_vencimiento` date DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `cuotas` int DEFAULT NULL,
  `frecuencia_dias` int DEFAULT NULL,
  `observaciones_pago` varchar(255) DEFAULT NULL,
  `observaciones` varchar(500) DEFAULT NULL,
  `motivo_anulacion` varchar(255) DEFAULT NULL,
  `motivo_baja` varchar(255) DEFAULT NULL,
  `fecha_borrador` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_emision_real` timestamp NULL DEFAULT NULL,
  `fecha_anulacion` timestamp NULL DEFAULT NULL,
  `emitido_por` int DEFAULT NULL,
  `anulado_por` int DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `distrito_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cv_serie_correlativo` (`serie`,`correlativo`),
  KEY `fk_cv_cliente` (`cliente_id`),
  KEY `fk_cv_usuario` (`usuario_id`),
  KEY `fk_cv_almacen` (`almacen_id`),
  KEY `idx_cv_funcionario` (`funcionario_id`),
  KEY `fk_cv_emitido_por` (`emitido_por`),
  KEY `fk_cv_anulado_por` (`anulado_por`),
  KEY `fk_cv_distrito` (`distrito_id`),
  KEY `idx_comp_venta_nota_estado` (`nota_pedido_id`,`estado`),
  KEY `idx_cv_nota_estado_id` (`nota_pedido_id`,`estado`,`id`),
  KEY `idx_cv_nota_sunat_estado_id` (`nota_pedido_id`,`sunat_estado`,`id`),
  KEY `idx_comp_venta_estado_emision` (`estado`,`fecha_emision_real`,`fecha_emision`,`id`),
  KEY `idx_cv_estado_fecha_id` (`estado`,`fecha_emision_real`,`fecha_emision`,`id`),
  KEY `idx_cv_estado_sunat_fecha` (`estado`,`sunat_estado`,`fecha_envio_sunat`,`id`),
  CONSTRAINT `fk_cv_almacen` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`),
  CONSTRAINT `fk_cv_anulado_por` FOREIGN KEY (`anulado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cv_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_cv_distrito` FOREIGN KEY (`distrito_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_cv_emitido_por` FOREIGN KEY (`emitido_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_cv_funcionario` FOREIGN KEY (`funcionario_id`) REFERENCES `funcionario` (`id`),
  CONSTRAINT `fk_cv_nota` FOREIGN KEY (`nota_pedido_id`) REFERENCES `nota_pedido` (`id`),
  CONSTRAINT `fk_cv_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `chk_cv_cuotas_pos` CHECK (((`cuotas` is null) or (`cuotas` >= 1))),
  CONSTRAINT `chk_cv_freq_pos` CHECK (((`frecuencia_dias` is null) or (`frecuencia_dias` >= 1)))
) ENGINE=InnoDB AUTO_INCREMENT=44 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

-- Migration: mapear estados legacy ANULADA (si existieran) a ANULADO_POR_NC
UPDATE comprobante_venta SET estado='ANULADO_POR_NC' WHERE estado='ANULADA';

--
-- Table structure for table `comprobante_venta_detalle`
--

DROP TABLE IF EXISTS `comprobante_venta_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_venta_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `comprobante_id` int NOT NULL,
  `producto_id` int NOT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `subtotal_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `precio_incluye_igv` tinyint(1) NOT NULL DEFAULT '1',
  `total` decimal(12,2) NOT NULL,
  `precio_tipo` enum('UNITARIO','MAYOR','PREFERENCIAL','OFERTA','R') NOT NULL DEFAULT 'UNITARIO',
  `precio_base` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_cvd_comp` (`comprobante_id`),
  KEY `fk_cvd_producto` (`producto_id`),
  CONSTRAINT `fk_cvd_comp` FOREIGN KEY (`comprobante_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_cvd_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=87 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `conductores`
--

DROP TABLE IF EXISTS `conductores`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conductores` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo_persona_id` int NOT NULL,
  `tipo_documento_id` int NOT NULL,
  `numero_documento` varchar(20) NOT NULL,
  `ruc` varchar(11) DEFAULT NULL,
  `nombres` varchar(120) NOT NULL,
  `apellidos` varchar(120) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `celular` varchar(20) DEFAULT NULL,
  `email` varchar(120) DEFAULT NULL,
  `direccion` varchar(200) DEFAULT NULL,
  `numero_licencia` varchar(30) NOT NULL,
  `categoria_licencia` varchar(20) DEFAULT NULL,
  `fecha_emision_licencia` date DEFAULT NULL,
  `fecha_vencimiento_licencia` date DEFAULT NULL,
  `estado` enum('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `inactivado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conductor_documento` (`tipo_documento_id`,`numero_documento`),
  UNIQUE KEY `uk_conductor_licencia` (`numero_licencia`),
  UNIQUE KEY `uk_conductores_ruc` (`ruc`),
  UNIQUE KEY `uk_conductor_ruc` (`ruc`),
  KEY `fk_conductor_tipo_persona` (`tipo_persona_id`),
  KEY `fk_conductor_creado_por` (`creado_por`),
  KEY `fk_conductor_editado_por` (`editado_por`),
  KEY `fk_conductor_inactivado_por` (`inactivado_por`),
  CONSTRAINT `fk_conductor_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_conductor_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_conductor_inactivado_por` FOREIGN KEY (`inactivado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_conductor_tipo_documento` FOREIGN KEY (`tipo_documento_id`) REFERENCES `tipo_documento` (`id`),
  CONSTRAINT `fk_conductor_tipo_persona` FOREIGN KEY (`tipo_persona_id`) REFERENCES `tipo_persona` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `departamento`
--

DROP TABLE IF EXISTS `departamento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `departamento` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(10) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `distrito`
--

DROP TABLE IF EXISTS `distrito`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `distrito` (
  `id` int NOT NULL AUTO_INCREMENT,
  `provincia_id` int NOT NULL,
  `codigo` varchar(10) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_provincia_distrito` (`provincia_id`,`codigo`),
  CONSTRAINT `fk_distrito_provincia` FOREIGN KEY (`provincia_id`) REFERENCES `provincia` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2048 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `funcionario`
--

DROP TABLE IF EXISTS `funcionario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `funcionario` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo_funcionario_id` int NOT NULL,
  `tipo_persona_id` int NOT NULL,
  `tipo_documento_id` int NOT NULL,
  `numero_documento` varchar(30) NOT NULL,
  `ruc` varchar(30) DEFAULT NULL,
  `apellido_paterno` varchar(80) NOT NULL,
  `apellido_materno` varchar(80) NOT NULL,
  `nombres` varchar(120) NOT NULL,
  `sexo` enum('M','F','O') DEFAULT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `departamento_id` int DEFAULT NULL,
  `provincia_id` int DEFAULT NULL,
  `distrito_id` int DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `telefono` varchar(30) DEFAULT NULL,
  `celular` varchar(30) DEFAULT NULL,
  `email` varchar(120) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_funcionario_tipo_funcionario` (`tipo_funcionario_id`),
  KEY `fk_funcionario_tipo_persona` (`tipo_persona_id`),
  KEY `fk_funcionario_tipo_documento` (`tipo_documento_id`),
  KEY `fk_funcionario_departamento` (`departamento_id`),
  KEY `fk_funcionario_provincia` (`provincia_id`),
  KEY `fk_funcionario_distrito` (`distrito_id`),
  KEY `fk_funcionario_creado_por` (`creado_por`),
  KEY `fk_funcionario_editado_por` (`editado_por`),
  CONSTRAINT `fk_funcionario_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_funcionario_departamento` FOREIGN KEY (`departamento_id`) REFERENCES `departamento` (`id`),
  CONSTRAINT `fk_funcionario_distrito` FOREIGN KEY (`distrito_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_funcionario_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_funcionario_provincia` FOREIGN KEY (`provincia_id`) REFERENCES `provincia` (`id`),
  CONSTRAINT `fk_funcionario_tipo_documento` FOREIGN KEY (`tipo_documento_id`) REFERENCES `tipo_documento` (`id`),
  CONSTRAINT `fk_funcionario_tipo_funcionario` FOREIGN KEY (`tipo_funcionario_id`) REFERENCES `tipo_funcionario` (`id`),
  CONSTRAINT `fk_funcionario_tipo_persona` FOREIGN KEY (`tipo_persona_id`) REFERENCES `tipo_persona` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `guia_remision`
--

DROP TABLE IF EXISTS `guia_remision`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guia_remision` (
  `id` int NOT NULL AUTO_INCREMENT,
  `serie` varchar(10) DEFAULT NULL,
  `correlativo` int DEFAULT NULL,
  `numero` varchar(30) DEFAULT NULL,
  `cliente_id` int NOT NULL COMMENT 'FK -> cliente.id',
  `origen_tipo` enum('NOTA_PEDIDO','COMPROBANTE') NOT NULL,
  `origen_id` int NOT NULL,
  `funcionario_id` int DEFAULT NULL,
  `direccion_partida` varchar(255) NOT NULL COMMENT 'Dirección de partida (empresa)',
  `departamento_partida_id` int NOT NULL,
  `provincia_partida_id` int NOT NULL,
  `distrito_partida_id` int NOT NULL,
  `direccion_llegada` varchar(255) NOT NULL COMMENT 'Dirección de llegada (cliente)',
  `departamento_llegada_id` int NOT NULL,
  `provincia_llegada_id` int NOT NULL,
  `distrito_llegada_id` int NOT NULL,
  `modalidad_traslado` enum('PRIVADA','PUBLICA') NOT NULL,
  `conductor_id` int DEFAULT NULL,
  `placa_vehiculo` varchar(10) DEFAULT NULL,
  `empresa_transporte` varchar(150) DEFAULT NULL,
  `empresa_transporte_ruc` varchar(11) DEFAULT NULL,
  `empresa_transporte_direccion` varchar(255) DEFAULT NULL,
  `fecha_inicio_traslado` date NOT NULL,
  `peso_bruto_total` decimal(10,2) NOT NULL,
  `unidad_medida` varchar(5) NOT NULL DEFAULT 'KGM',
  `motivo_traslado` enum('VENTA','CONSIGNACION') NOT NULL,
  `descripcion_motivo` varchar(255) DEFAULT NULL,
  `estado` enum('REGISTRADA','EMITIDA','ANULADA') NOT NULL DEFAULT 'REGISTRADA',
  `sunat_estado` enum('PENDIENTE','ENVIADO','ACEPTADO','OBSERVADO','RECHAZADO','ERROR') DEFAULT 'PENDIENTE',
  `sunat_ticket` varchar(50) DEFAULT NULL,
  `sunat_hash` text DEFAULT NULL,
  `sunat_cdr_nombre` varchar(255) DEFAULT NULL,
  `sunat_cdr_path` varchar(512) DEFAULT NULL,
  `sunat_xml_path` varchar(512) DEFAULT NULL,
  `sunat_zip_path` varchar(512) DEFAULT NULL,
  `sunat_mensaje` varchar(255) DEFAULT NULL,
  `sunat_fecha_envio` timestamp NULL DEFAULT NULL,
  `sunat_fecha_respuesta` timestamp NULL DEFAULT NULL,
  `creado_por` int NOT NULL,
  `creado_en` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `actualizado_por` int DEFAULT NULL,
  `actualizado_en` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `anulado_por` int DEFAULT NULL,
  `anulado_en` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gr_origen` (`origen_tipo`,`origen_id`),
  UNIQUE KEY `uk_guia_serie_correlativo` (`serie`,`correlativo`),
  UNIQUE KEY `uk_gr_numero` (`numero`),
  KEY `fk_guia_cliente` (`cliente_id`),
  KEY `fk_guia_departamento_partida` (`departamento_partida_id`),
  KEY `fk_guia_provincia_partida` (`provincia_partida_id`),
  KEY `fk_guia_distrito_partida` (`distrito_partida_id`),
  KEY `fk_guia_departamento_llegada` (`departamento_llegada_id`),
  KEY `fk_guia_provincia_llegada` (`provincia_llegada_id`),
  KEY `fk_guia_distrito_llegada` (`distrito_llegada_id`),
  KEY `fk_guia_conductor` (`conductor_id`),
  KEY `fk_guia_creado_por` (`creado_por`),
  KEY `fk_guia_actualizado_por` (`actualizado_por`),
  KEY `fk_guia_anulado_por` (`anulado_por`),
  KEY `fk_guia_funcionario` (`funcionario_id`),
  CONSTRAINT `fk_guia_actualizado_por` FOREIGN KEY (`actualizado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_guia_anulado_por` FOREIGN KEY (`anulado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_guia_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_guia_conductor` FOREIGN KEY (`conductor_id`) REFERENCES `conductores` (`id`),
  CONSTRAINT `fk_guia_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_guia_departamento_llegada` FOREIGN KEY (`departamento_llegada_id`) REFERENCES `departamento` (`id`),
  CONSTRAINT `fk_guia_departamento_partida` FOREIGN KEY (`departamento_partida_id`) REFERENCES `departamento` (`id`),
  CONSTRAINT `fk_guia_distrito_llegada` FOREIGN KEY (`distrito_llegada_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_guia_distrito_partida` FOREIGN KEY (`distrito_partida_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_guia_funcionario` FOREIGN KEY (`funcionario_id`) REFERENCES `funcionario` (`id`),
  CONSTRAINT `fk_guia_provincia_llegada` FOREIGN KEY (`provincia_llegada_id`) REFERENCES `provincia` (`id`),
  CONSTRAINT `fk_guia_provincia_partida` FOREIGN KEY (`provincia_partida_id`) REFERENCES `provincia` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `guia_remision_detalle`
--

DROP TABLE IF EXISTS `guia_remision_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guia_remision_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `guia_remision_id` int NOT NULL,
  `producto_id` int NOT NULL,
  `cantidad` decimal(10,2) NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL,
  `subtotal` decimal(10,2) NOT NULL,
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_grd_guia` (`guia_remision_id`),
  KEY `fk_grd_producto` (`producto_id`),
  KEY `fk_grd_creado_por` (`creado_por`),
  KEY `fk_grd_editado_por` (`editado_por`),
  CONSTRAINT `fk_grd_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_grd_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_grd_guia` FOREIGN KEY (`guia_remision_id`) REFERENCES `guia_remision` (`id`),
  CONSTRAINT `fk_grd_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `marca`
--

DROP TABLE IF EXISTS `marca`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `marca` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) NOT NULL,
  `detalle` text,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `usuario_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_marca_usuario` (`usuario_id`),
  CONSTRAINT `fk_marca_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `modelo`
--

DROP TABLE IF EXISTS `modelo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `modelo` (
  `id` int NOT NULL AUTO_INCREMENT,
  `marca_id` int NOT NULL,
  `nombre` varchar(255) NOT NULL,
  `detalle` text,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `usuario_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_modelo_marca_nombre` (`marca_id`,`nombre`),
  KEY `idx_modelo_marca_id` (`marca_id`),
  KEY `fk_modelo_usuario` (`usuario_id`),
  CONSTRAINT `fk_modelo_marca` FOREIGN KEY (`marca_id`) REFERENCES `marca` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_modelo_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `operacion_compra`
--

DROP TABLE IF EXISTS `operacion_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operacion_compra` (
  `id` int NOT NULL AUTO_INCREMENT,
  `origen` enum('COMPRA_DIRECTA','INVENTARIO') NOT NULL,
  `proveedor_id` int DEFAULT NULL,
  `fecha_operacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `creado_por` int NOT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  `regularizado_por` int DEFAULT NULL,
  `fecha_regularizacion` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_oc_fecha` (`fecha_operacion`),
  KEY `idx_oc_proveedor` (`proveedor_id`),
  KEY `fk_oc_creado_por` (`creado_por`),
  KEY `fk_oc_regularizado_por` (`regularizado_por`),
  CONSTRAINT `fk_oc_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_oc_proveedor` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedor` (`id`),
  CONSTRAINT `fk_oc_regularizado_por` FOREIGN KEY (`regularizado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `movimiento_compra`
--

DROP TABLE IF EXISTS `movimiento_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_compra` (
  `movimiento_stock_id` int NOT NULL,
  `proveedor_id` int DEFAULT NULL,
  `costo_unitario` decimal(10,2) DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `creado_por` int NOT NULL,
  `regularizado_por` int DEFAULT NULL,
  `fecha_regularizacion` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`movimiento_stock_id`),
  KEY `fk_mc_user` (`creado_por`),
  KEY `idx_mc_proveedor` (`proveedor_id`),
  KEY `fk_mc_regularizado_por` (`regularizado_por`),
  CONSTRAINT `fk_mc_mov` FOREIGN KEY (`movimiento_stock_id`) REFERENCES `movimiento_stock` (`id`),
  CONSTRAINT `fk_mc_prov` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedor` (`id`),
  CONSTRAINT `fk_mc_regularizado_por` FOREIGN KEY (`regularizado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_mc_user` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `movimiento_compra_comprobante`
--

DROP TABLE IF EXISTS `movimiento_compra_comprobante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_compra_comprobante` (
  `id` int NOT NULL AUTO_INCREMENT,
  `movimiento_stock_id` int NOT NULL,
  `operacion_compra_id` int DEFAULT NULL,
  `archivo` varchar(255) NOT NULL,
  `fecha_subida` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `subido_por` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_mcc_mov_archivo` (`movimiento_stock_id`,`archivo`),
  KEY `subido_por` (`subido_por`),
  KEY `idx_mcc_mov` (`movimiento_stock_id`),
  KEY `idx_mcc_operacion` (`operacion_compra_id`),
  CONSTRAINT `movimiento_compra_comprobante_ibfk_1` FOREIGN KEY (`movimiento_stock_id`) REFERENCES `movimiento_stock` (`id`),
  CONSTRAINT `movimiento_compra_comprobante_ibfk_3` FOREIGN KEY (`operacion_compra_id`) REFERENCES `operacion_compra` (`id`),
  CONSTRAINT `movimiento_compra_comprobante_ibfk_2` FOREIGN KEY (`subido_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `movimiento_compra_precio`
--

DROP TABLE IF EXISTS `movimiento_compra_precio`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_compra_precio` (
  `id` int NOT NULL AUTO_INCREMENT,
  `movimiento_stock_id` int NOT NULL,
  `producto_id` int NOT NULL,
  `proveedor_id` int NOT NULL,
  `precio` decimal(10,2) NOT NULL,
  `fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `registrado_por` int NOT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_mcp_mov` (`movimiento_stock_id`),
  KEY `fk_mcp_prov` (`proveedor_id`),
  KEY `fk_mcp_user` (`registrado_por`),
  KEY `idx_mcp_prod_prov_fecha` (`producto_id`,`proveedor_id`,`fecha`),
  CONSTRAINT `fk_mcp_mov` FOREIGN KEY (`movimiento_stock_id`) REFERENCES `movimiento_stock` (`id`),
  CONSTRAINT `fk_mcp_prod` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `fk_mcp_prov` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedor` (`id`),
  CONSTRAINT `fk_mcp_user` FOREIGN KEY (`registrado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `movimiento_stock`
--

DROP TABLE IF EXISTS `movimiento_stock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_stock` (
  `id` int NOT NULL AUTO_INCREMENT,
  `producto_id` int NOT NULL,
  `almacen_id` int NOT NULL,
  `cantidad` int NOT NULL,
  `tipo_movimiento_id` int NOT NULL,
  `documento_tipo` enum('NOTA_PEDIDO','BOLETA','FACTURA','NOTA_CREDITO') DEFAULT NULL,
  `documento_id` bigint DEFAULT NULL,
  `motivo` varchar(255) DEFAULT NULL,
  `usuario_id` int DEFAULT NULL,
  `fecha_movimiento` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `detalle` varchar(255) DEFAULT NULL,
  `direccion` enum('entrada','salida') NOT NULL,
  `stock_anterior` int NOT NULL,
  `stock_acumulado` int NOT NULL,
  `estado` enum('PENDIENTE','APROBADO','CANCELADO') NOT NULL DEFAULT 'PENDIENTE',
  `aprobado_por` int DEFAULT NULL,
  `fecha_aprobacion` timestamp NULL DEFAULT NULL,
  `motivo_aprobacion` varchar(255) DEFAULT NULL,
  `cancelado_por` int DEFAULT NULL,
  `fecha_cancelacion` timestamp NULL DEFAULT NULL,
  `motivo_cancelacion` varchar(255) DEFAULT NULL,
  `comprobante_venta_id` int DEFAULT NULL,
  `nota_credito_id` int DEFAULT NULL,
  `ubicacion_id` int DEFAULT NULL,
  `operacion_compra_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `producto_id` (`producto_id`),
  KEY `almacen_id` (`almacen_id`),
  KEY `tipo_movimiento_id` (`tipo_movimiento_id`),
  KEY `fk_mov_aprobado_por` (`aprobado_por`),
  KEY `fk_mov_cancelado_por` (`cancelado_por`),
  KEY `fk_mov_creado_por` (`usuario_id`),
  KEY `idx_mov_estado_fecha` (`estado`,`fecha_movimiento`),
  KEY `idx_mov_producto_fecha` (`producto_id`,`fecha_movimiento`),
  KEY `idx_mov_almacen_fecha` (`almacen_id`,`fecha_movimiento`),
  KEY `idx_mov_tipo_fecha` (`tipo_movimiento_id`,`fecha_movimiento`),
  KEY `idx_mov_doc` (`documento_tipo`,`documento_id`),
  KEY `fk_mov_cv` (`comprobante_venta_id`),
  KEY `fk_mov_nc` (`nota_credito_id`),
  UNIQUE KEY `uq_mov_nc_tipo_producto_almacen` (`nota_credito_id`,`tipo_movimiento_id`,`producto_id`,`almacen_id`),
  UNIQUE KEY `uq_mov_cv_tipo_producto_almacen` (`comprobante_venta_id`,`tipo_movimiento_id`,`producto_id`,`almacen_id`),
  KEY `idx_mov_ubicacion` (`ubicacion_id`),
  KEY `idx_mov_operacion_compra` (`operacion_compra_id`),
  CONSTRAINT `fk_mov_aprobado_por` FOREIGN KEY (`aprobado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_mov_cancelado_por` FOREIGN KEY (`cancelado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_mov_creado_por` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_mov_cv` FOREIGN KEY (`comprobante_venta_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_mov_nc` FOREIGN KEY (`nota_credito_id`) REFERENCES `nota_credito` (`id`),
  CONSTRAINT `fk_mov_ubicacion` FOREIGN KEY (`ubicacion_id`) REFERENCES `almacen_ubicacion` (`id`),
  CONSTRAINT `fk_mov_operacion_compra` FOREIGN KEY (`operacion_compra_id`) REFERENCES `operacion_compra` (`id`),
  CONSTRAINT `movimiento_stock_ibfk_1` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `movimiento_stock_ibfk_2` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`),
  CONSTRAINT `movimiento_stock_ibfk_3` FOREIGN KEY (`tipo_movimiento_id`) REFERENCES `tipo_movimiento` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=225 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_credito`
--

DROP TABLE IF EXISTS `nota_credito`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_credito` (
  `id` int NOT NULL AUTO_INCREMENT,
  `serie` varchar(4) DEFAULT NULL,
  `correlativo` int DEFAULT NULL,
  `numero` varchar(20) GENERATED ALWAYS AS (concat(`serie`,_utf8mb4'-',lpad(`correlativo`,8,_utf8mb4'0'))) STORED,
  `comprobante_id` int NOT NULL,
  `motivo_codigo` varchar(10) NOT NULL,
  `motivo_descripcion` varchar(255) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  `igv` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `sunat_estado` enum('PENDIENTE','ACEPTADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  `sunat_ticket` varchar(50) DEFAULT NULL,
  `sunat_hash` text DEFAULT NULL,
  `usuario_id` int NOT NULL,
  `fecha_emision` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `ajuste_tipo` enum('DESCUENTO','INCREMENTO') DEFAULT NULL,
  `ajuste_forma` enum('MONTO','PORCENTAJE') DEFAULT NULL,
  `ajuste_valor` decimal(12,2) DEFAULT NULL,
  `ajuste_monto` decimal(12,2) NOT NULL DEFAULT '0.00',
  `estado` enum('BORRADOR','EMITIDA','ANULADA') NOT NULL DEFAULT 'BORRADOR',
  `modo` enum('GLOBAL','ITEM') DEFAULT NULL,
  `afecta_stock` tinyint(1) NOT NULL DEFAULT '0',
  `almacen_id` int DEFAULT NULL,
  `sunat_mensaje` varchar(255) DEFAULT NULL,
  `fecha_envio_sunat` datetime DEFAULT NULL,
  `fecha_respuesta_sunat` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_nc_serie_correlativo` (`serie`,`correlativo`),
  KEY `fk_nc_usuario` (`usuario_id`),
  KEY `idx_nc_comp` (`comprobante_id`),
  KEY `fk_nota_credito_almacen` (`almacen_id`),
  CONSTRAINT `fk_nc_comp` FOREIGN KEY (`comprobante_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_nc_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_nota_credito_almacen` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_credito_detalle`
--

DROP TABLE IF EXISTS `nota_credito_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_credito_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_credito_id` int NOT NULL,
  `producto_id` int DEFAULT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `subtotal_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `precio_incluye_igv` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  KEY `fk_ncd_nc` (`nota_credito_id`),
  KEY `fk_ncd_producto` (`producto_id`),
  CONSTRAINT `fk_ncd_nc` FOREIGN KEY (`nota_credito_id`) REFERENCES `nota_credito` (`id`),
  CONSTRAINT `fk_ncd_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_debito`
--

DROP TABLE IF EXISTS `nota_debito`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_debito` (
  `id` int NOT NULL AUTO_INCREMENT,
  `serie` varchar(4) DEFAULT NULL,
  `correlativo` int DEFAULT NULL,
  `numero` varchar(20) GENERATED ALWAYS AS (concat(`serie`,_utf8mb4'-',lpad(`correlativo`,8,_utf8mb4'0'))) STORED,
  `comprobante_id` int NOT NULL,
  `motivo_codigo` varchar(10) NOT NULL,
  `motivo_descripcion` varchar(255) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  `igv` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `estado` enum('BORRADOR','EMITIDA','ANULADA') NOT NULL DEFAULT 'BORRADOR',
  `modo` enum('GLOBAL','ITEM') DEFAULT NULL,
  `sunat_estado` enum('PENDIENTE','ACEPTADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  `sunat_ticket` varchar(50) DEFAULT NULL,
  `sunat_hash` text DEFAULT NULL,
  `sunat_mensaje` varchar(255) DEFAULT NULL,
  `fecha_envio_sunat` datetime DEFAULT NULL,
  `fecha_respuesta_sunat` datetime DEFAULT NULL,
  `usuario_id` int NOT NULL,
  `fecha_emision` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_nd_serie_correlativo` (`serie`,`correlativo`),
  KEY `fk_nota_debito_comprobante` (`comprobante_id`),
  KEY `fk_nota_debito_usuario` (`usuario_id`),
  CONSTRAINT `fk_nota_debito_comprobante` FOREIGN KEY (`comprobante_id`) REFERENCES `comprobante_venta` (`id`),
  CONSTRAINT `fk_nota_debito_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_debito_detalle`
--

DROP TABLE IF EXISTS `nota_debito_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_debito_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_debito_id` int NOT NULL,
  `producto_id` int DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `subtotal_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `precio_incluye_igv` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  KEY `fk_nota_debito_detalle_nota` (`nota_debito_id`),
  KEY `fk_nota_debito_detalle_producto` (`producto_id`),
  CONSTRAINT `fk_nota_debito_detalle_nota` FOREIGN KEY (`nota_debito_id`) REFERENCES `nota_debito` (`id`),
  CONSTRAINT `fk_nota_debito_detalle_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_pedido`
--

DROP TABLE IF EXISTS `nota_pedido`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_pedido` (
  `id` int NOT NULL AUTO_INCREMENT,
  `serie` varchar(4) DEFAULT NULL,
  `correlativo` int DEFAULT NULL,
  `numero` varchar(20) GENERATED ALWAYS AS (concat(`serie`,_utf8mb4'-',lpad(`correlativo`,8,_utf8mb4'0'))) STORED,
  `cliente_id` int NOT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `distrito_id` int DEFAULT NULL,
  `estado` enum('PENDIENTE','CONFIRMADA','CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
  `subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `usuario_id` int NOT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `ajuste_tipo` enum('DESCUENTO','INCREMENTO') DEFAULT NULL,
  `ajuste_forma` enum('MONTO','PORCENTAJE') DEFAULT NULL,
  `ajuste_valor` decimal(12,2) DEFAULT NULL,
  `ajuste_monto` decimal(12,2) NOT NULL DEFAULT '0.00',
  `funcionario_id` int DEFAULT NULL,
  `fecha_aprobacion` timestamp NULL DEFAULT NULL,
  `fecha_cancelacion` timestamp NULL DEFAULT NULL,
  `cancelado_por` int DEFAULT NULL,
  `motivo_cancelacion` varchar(255) DEFAULT NULL,
  `venta_confirmada` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_venta_confirmada` datetime DEFAULT NULL,
  `venta_confirmada_por` int DEFAULT NULL,
  `motivo_venta_confirmada` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_np_serie_correlativo` (`serie`,`correlativo`),
  KEY `fk_np_usuario` (`usuario_id`),
  KEY `fk_np_cancelado_por` (`cancelado_por`),
  KEY `idx_np_venta_confirmada` (`venta_confirmada`),
  KEY `fk_np_venta_confirmada_por` (`venta_confirmada_por`),
  KEY `fk_np_funcionario` (`funcionario_id`),
  KEY `fk_np_distrito` (`distrito_id`),
  KEY `idx_nota_pedido_fecha_id` (`fecha_creacion` DESC,`id` DESC),
  KEY `idx_np_fecha_id` (`fecha_creacion`,`id`),
  KEY `idx_np_estado_fecha_id` (`estado`,`fecha_creacion`,`id`),
  KEY `idx_np_cliente_fecha_id` (`cliente_id`,`fecha_creacion`,`id`),
  CONSTRAINT `fk_np_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_np_cancelado_por` FOREIGN KEY (`cancelado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_np_venta_confirmada_por` FOREIGN KEY (`venta_confirmada_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_np_distrito` FOREIGN KEY (`distrito_id`) REFERENCES `distrito` (`id`),
  CONSTRAINT `fk_np_funcionario` FOREIGN KEY (`funcionario_id`) REFERENCES `funcionario` (`id`),
  CONSTRAINT `fk_np_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=73 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_pedido_detalle`
--

DROP TABLE IF EXISTS `nota_pedido_detalle`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_pedido_detalle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_pedido_id` int NOT NULL,
  `producto_id` int NOT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `subtotal_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_item` decimal(12,2) NOT NULL DEFAULT '0.00',
  `igv_porcentaje` decimal(5,2) NOT NULL DEFAULT '18.00',
  `precio_incluye_igv` tinyint(1) NOT NULL DEFAULT '1',
  `total` decimal(12,2) NOT NULL,
  `descuento_tipo` enum('MONTO','PORCENTAJE') DEFAULT NULL,
  `descuento_valor` decimal(12,2) NOT NULL DEFAULT '0.00',
  `incremento_tipo` enum('MONTO','PORCENTAJE') DEFAULT NULL,
  `incremento_valor` decimal(12,2) NOT NULL DEFAULT '0.00',
  `precio_tipo` enum('UNITARIO','MAYOR','PREFERENCIAL','OFERTA','R') NOT NULL DEFAULT 'UNITARIO',
  `precio_base` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_npd_producto` (`producto_id`),
  KEY `idx_npd_nota_producto` (`nota_pedido_id`,`producto_id`),
  CONSTRAINT `fk_npd_np` FOREIGN KEY (`nota_pedido_id`) REFERENCES `nota_pedido` (`id`),
  CONSTRAINT `fk_npd_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=136 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_pedido_detalle_almacen`
--

DROP TABLE IF EXISTS `nota_pedido_detalle_almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_pedido_detalle_almacen` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_pedido_detalle_id` int NOT NULL,
  `almacen_id` int NOT NULL,
  `cantidad` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_npda_det` (`nota_pedido_detalle_id`),
  KEY `fk_npda_alm` (`almacen_id`),
  CONSTRAINT `fk_npda_alm` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`),
  CONSTRAINT `fk_npda_det` FOREIGN KEY (`nota_pedido_detalle_id`) REFERENCES `nota_pedido_detalle` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `nota_pedido_retiro`
--

DROP TABLE IF EXISTS `nota_pedido_retiro`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_pedido_retiro` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nota_pedido_detalle_id` int NOT NULL,
  `almacen_id` int NOT NULL,
  `cantidad` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `nota_pedido_detalle_id` (`nota_pedido_detalle_id`),
  KEY `almacen_id` (`almacen_id`),
  CONSTRAINT `nota_pedido_retiro_ibfk_1` FOREIGN KEY (`nota_pedido_detalle_id`) REFERENCES `nota_pedido_detalle` (`id`),
  CONSTRAINT `nota_pedido_retiro_ibfk_2` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=135 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `permisos`
--

DROP TABLE IF EXISTS `permisos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `permisos` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(80) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `modulo` varchar(50) DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` int DEFAULT NULL,
  `editado_por` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`),
  KEY `fk_permisos_creado_por` (`creado_por`),
  KEY `fk_permisos_editado_por` (`editado_por`),
  CONSTRAINT `fk_permisos_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_permisos_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=59 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `producto`
--

DROP TABLE IF EXISTS `producto`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) NOT NULL,
  `detalle` varchar(255) DEFAULT NULL,
  `categoria_id` int NOT NULL,
  `modelo_id` int DEFAULT NULL,
  `codigo_inventario` varchar(50) NOT NULL,
  `estado` enum('activo','inactivo') NOT NULL,
  `precio_compra` decimal(10,2) NOT NULL,
  `precio_mayor` decimal(10,2) NOT NULL,
  `precio_preferencial` decimal(10,2) NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL,
  `precio_r` decimal(10,2) DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `usuario_id` int NOT NULL,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `foto` varchar(255) DEFAULT NULL,
  `precio_oferta` decimal(10,2) DEFAULT NULL,
  `afecto_igv` tinyint(1) NOT NULL DEFAULT '1',
  `tipo_igv` enum('GRAVADO','EXONERADO','INAFECTO') NOT NULL DEFAULT 'GRAVADO',
  PRIMARY KEY (`id`),
  KEY `categoria_id` (`categoria_id`),
  KEY `usuario_id` (`usuario_id`),
  KEY `idx_producto_modelo_id` (`modelo_id`),
  CONSTRAINT `fk_producto_modelo` FOREIGN KEY (`modelo_id`) REFERENCES `modelo` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `producto_ibfk_1` FOREIGN KEY (`categoria_id`) REFERENCES `categoria` (`id`),
  CONSTRAINT `producto_ibfk_2` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `proveedor`
--

DROP TABLE IF EXISTS `proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedor` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo_proveedor_id` int NOT NULL,
  `tipo_persona_id` int NOT NULL,
  `tipo_documento_id` int NOT NULL,
  `numero_documento` varchar(30) NOT NULL,
  `nombre` varchar(255) DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `telefono` varchar(30) DEFAULT NULL,
  `celular` varchar(30) DEFAULT NULL,
  `correo` varchar(100) DEFAULT NULL,
  `pagina_web` varchar(150) DEFAULT NULL,
  `responsable` varchar(150) DEFAULT NULL,
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_proveedor_tipo_proveedor` (`tipo_proveedor_id`),
  KEY `fk_proveedor_tipo_persona` (`tipo_persona_id`),
  KEY `fk_proveedor_creado_por` (`creado_por`),
  KEY `fk_proveedor_editado_por` (`editado_por`),
  KEY `idx_proveedor_tipo_documento` (`tipo_documento_id`),
  CONSTRAINT `fk_proveedor_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_proveedor_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_proveedor_tipo_documento` FOREIGN KEY (`tipo_documento_id`) REFERENCES `tipo_documento` (`id`),
  CONSTRAINT `fk_proveedor_tipo_persona` FOREIGN KEY (`tipo_persona_id`) REFERENCES `tipo_persona` (`id`),
  CONSTRAINT `fk_proveedor_tipo_proveedor` FOREIGN KEY (`tipo_proveedor_id`) REFERENCES `tipo_proveedor` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `proveedor_cuenta_bancaria`
--

DROP TABLE IF EXISTS `proveedor_cuenta_bancaria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedor_cuenta_bancaria` (
  `id` int NOT NULL AUTO_INCREMENT,
  `proveedor_id` int NOT NULL,
  `banco_id` int NOT NULL,
  `numero_cuenta` varchar(50) DEFAULT NULL,
  `numero_cci` varchar(50) DEFAULT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_proveedor_banco_cuenta` (`proveedor_id`,`banco_id`,`numero_cuenta`),
  KEY `banco_id` (`banco_id`),
  KEY `creado_por` (`creado_por`),
  KEY `editado_por` (`editado_por`),
  CONSTRAINT `proveedor_cuenta_bancaria_ibfk_1` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedor` (`id`),
  CONSTRAINT `proveedor_cuenta_bancaria_ibfk_2` FOREIGN KEY (`banco_id`) REFERENCES `banco` (`id`),
  CONSTRAINT `proveedor_cuenta_bancaria_ibfk_3` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `proveedor_cuenta_bancaria_ibfk_4` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=30 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `provincia`
--

DROP TABLE IF EXISTS `provincia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provincia` (
  `id` int NOT NULL AUTO_INCREMENT,
  `departamento_id` int NOT NULL,
  `codigo` varchar(10) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_departamento_provincia` (`departamento_id`,`codigo`),
  CONSTRAINT `fk_provincia_departamento` FOREIGN KEY (`departamento_id`) REFERENCES `departamento` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=311 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `rol_permiso`
--

DROP TABLE IF EXISTS `rol_permiso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rol_permiso` (
  `rol_id` int NOT NULL,
  `permiso_id` int NOT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` int DEFAULT NULL,
  `editado_por` int DEFAULT NULL,
  PRIMARY KEY (`rol_id`,`permiso_id`),
  KEY `fk_rolpermiso_permiso` (`permiso_id`),
  KEY `fk_rolpermiso_creado_por` (`creado_por`),
  KEY `fk_rolpermiso_editado_por` (`editado_por`),
  CONSTRAINT `fk_rolpermiso_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_rolpermiso_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_rolpermiso_permiso` FOREIGN KEY (`permiso_id`) REFERENCES `permisos` (`id`),
  CONSTRAINT `fk_rolpermiso_rol` FOREIGN KEY (`rol_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `roles`
--

DROP TABLE IF EXISTS `roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` int DEFAULT NULL,
  `editado_por` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `nombre` (`nombre`),
  KEY `fk_roles_creado_por` (`creado_por`),
  KEY `fk_roles_editado_por` (`editado_por`),
  CONSTRAINT `fk_roles_creado_por` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_roles_editado_por` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `series`
--

DROP TABLE IF EXISTS `series`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `series` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tipo` enum('FACTURA','BOLETA','NOTA_CREDITO','NOTA_DEBITO','GUIA_REMISION','NOTA_PEDIDO') NOT NULL,
  `serie` varchar(4) NOT NULL,
  `correlativo_actual` int NOT NULL DEFAULT '0',
  `activo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tipo_serie` (`tipo`,`serie`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `stock_almacen`
--

DROP TABLE IF EXISTS `stock_almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stock_almacen` (
  `id` int NOT NULL AUTO_INCREMENT,
  `producto_id` int NOT NULL,
  `almacen_id` int NOT NULL,
  `stock` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `producto_id` (`producto_id`),
  KEY `almacen_id` (`almacen_id`),
  CONSTRAINT `stock_almacen_ibfk_1` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `stock_almacen_ibfk_2` FOREIGN KEY (`almacen_id`) REFERENCES `almacen` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=86 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_cliente`
--

DROP TABLE IF EXISTS `tipo_cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_cliente` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_documento`
--

DROP TABLE IF EXISTS `tipo_documento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_documento` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(10) NOT NULL,
  `nombre` varchar(50) NOT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_funcionario`
--

DROP TABLE IF EXISTS `tipo_funcionario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_funcionario` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(30) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `estado` enum('Activo','Inactivo') NOT NULL DEFAULT 'Activo',
  `creado_por` int NOT NULL,
  `editado_por` int DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_edicion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`),
  KEY `creado_por` (`creado_por`),
  KEY `editado_por` (`editado_por`),
  CONSTRAINT `tipo_funcionario_ibfk_1` FOREIGN KEY (`creado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `tipo_funcionario_ibfk_2` FOREIGN KEY (`editado_por`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_movimiento`
--

DROP TABLE IF EXISTS `tipo_movimiento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_movimiento` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(30) NOT NULL,
  `detalle` text,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_persona`
--

DROP TABLE IF EXISTS `tipo_persona`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_persona` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(10) NOT NULL,
  `nombre` varchar(50) NOT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tipo_proveedor`
--

DROP TABLE IF EXISTS `tipo_proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_proveedor` (
  `id` int NOT NULL AUTO_INCREMENT,
  `codigo` varchar(20) NOT NULL,
  `nombre` varchar(50) NOT NULL,
  `estado` enum('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `usuario_rol_historial`
--

DROP TABLE IF EXISTS `usuario_rol_historial`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuario_rol_historial` (
  `id` int NOT NULL AUTO_INCREMENT,
  `usuario_id` int NOT NULL,
  `rol_anterior_id` int DEFAULT NULL,
  `rol_nuevo_id` int NOT NULL,
  `cambiado_por` int NOT NULL,
  `fecha_cambio` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `motivo` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_historial_usuario` (`usuario_id`),
  KEY `fk_historial_rol_anterior` (`rol_anterior_id`),
  KEY `fk_historial_rol_nuevo` (`rol_nuevo_id`),
  KEY `fk_historial_cambiado_por` (`cambiado_por`),
  CONSTRAINT `fk_historial_cambiado_por` FOREIGN KEY (`cambiado_por`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `fk_historial_rol_anterior` FOREIGN KEY (`rol_anterior_id`) REFERENCES `roles` (`id`),
  CONSTRAINT `fk_historial_rol_nuevo` FOREIGN KEY (`rol_nuevo_id`) REFERENCES `roles` (`id`),
  CONSTRAINT `fk_historial_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `usuarios`
--

DROP TABLE IF EXISTS `usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` int NOT NULL AUTO_INCREMENT,
  `usuario` varchar(255) NOT NULL,
  `persona` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `estado` enum('Activo','Inactivo') DEFAULT 'Activo',
  `ultimo_login` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `ultima_actividad` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `f_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `f_actualizacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_baja` timestamp NULL DEFAULT NULL,
  `rol_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_usuarios_roles` (`rol_id`),
  CONSTRAINT `fk_usuarios_roles` FOREIGN KEY (`rol_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping events for database 'testPermisos'
--

--
-- Dumping routines for database 'testPermisos'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2025-12-24 17:21:54
