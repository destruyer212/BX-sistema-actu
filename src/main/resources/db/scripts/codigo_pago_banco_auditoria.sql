-- Limpia campos de auditoria para registros legacy (sin inferir fuente).
UPDATE comprobante_cuota
SET codigo_pago_banco_fuente = NULL,
    codigo_pago_banco_fecha = NULL,
    codigo_pago_banco_usuario_id = NULL
WHERE codigo_pago_banco IS NOT NULL
  AND TRIM(codigo_pago_banco) <> '';

-- Reporte: cuotas con codigo_pago_banco vacio o NULL.
SELECT cc.id,
       cc.comprobante_id,
       cc.nro_cuota,
       cc.codigo_pago_banco
FROM comprobante_cuota cc
WHERE cc.codigo_pago_banco IS NULL
   OR TRIM(cc.codigo_pago_banco) = '';

-- Reporte: cuotas con codigo_pago_banco lleno y fuente NULL (legacy).
SELECT cc.id,
       cc.comprobante_id,
       cc.nro_cuota,
       cc.codigo_pago_banco
FROM comprobante_cuota cc
WHERE cc.codigo_pago_banco IS NOT NULL
  AND TRIM(cc.codigo_pago_banco) <> ''
  AND cc.codigo_pago_banco_fuente IS NULL;
