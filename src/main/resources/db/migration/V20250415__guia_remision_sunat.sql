ALTER TABLE guia_remision
  ADD COLUMN sunat_estado ENUM('PENDIENTE','ENVIADO','ACEPTADO','OBSERVADO','RECHAZADO','ERROR') DEFAULT 'PENDIENTE' AFTER estado,
  ADD COLUMN sunat_ticket VARCHAR(50) NULL AFTER sunat_estado,
  ADD COLUMN sunat_hash TEXT NULL AFTER sunat_ticket,
  ADD COLUMN sunat_cdr_nombre VARCHAR(255) NULL AFTER sunat_hash,
  ADD COLUMN sunat_cdr_path VARCHAR(512) NULL AFTER sunat_cdr_nombre,
  ADD COLUMN sunat_xml_path VARCHAR(512) NULL AFTER sunat_cdr_path,
  ADD COLUMN sunat_zip_path VARCHAR(512) NULL AFTER sunat_xml_path,
  ADD COLUMN sunat_mensaje VARCHAR(255) NULL AFTER sunat_zip_path,
  ADD COLUMN sunat_fecha_envio DATETIME NULL AFTER sunat_mensaje,
  ADD COLUMN sunat_fecha_respuesta DATETIME NULL AFTER sunat_fecha_envio;
