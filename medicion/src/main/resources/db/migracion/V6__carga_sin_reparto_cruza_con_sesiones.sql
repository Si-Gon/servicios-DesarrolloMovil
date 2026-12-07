-- La carga se puede guardar sin repartir por acceso (id_acceso NULL).
-- Con el cruce anterior, exigir sv.id_acceso = ci.id_acceso dejaba esos bloques
-- siempre en 'sin información', aunque hubiera una sesión validada medida en ese
-- mismo bloque. Ahora, si la carga no está repartida, la sesión del bloque aplica
-- sin importar por qué acceso se midió.
CREATE OR REPLACE VIEW v_transito_bloque AS
SELECT ci.fecha, td.tipo_dia, ci.id_acceso, ci.id_bloque, ci.cantidad AS ingresos,
       MAX(CASE WHEN sv.fecha = ci.fecha THEN sv.pct_transito END) AS pct_sesion,
       ROUND(AVG(CASE WHEN sv.fecha < ci.fecha THEN sv.pct_transito END), 1) AS pct_promedio,
       CASE WHEN MAX(CASE WHEN sv.fecha = ci.fecha THEN sv.pct_transito END) IS NOT NULL THEN 'medido'
            WHEN AVG(CASE WHEN sv.fecha < ci.fecha THEN sv.pct_transito END) IS NOT NULL THEN 'estimado'
            ELSE 'sin información' END AS origen,
       ROUND(ci.cantidad * COALESCE(MAX(CASE WHEN sv.fecha = ci.fecha THEN sv.pct_transito END),
                                    AVG(CASE WHEN sv.fecha < ci.fecha THEN sv.pct_transito END)) / 100) AS transito_estimado
FROM conteo_ingreso ci
JOIN v_tipo_dia td ON td.fecha = ci.fecha
LEFT JOIN v_sesion_proporcion sv
       ON sv.estado = 'Validada'
      AND (ci.id_acceso IS NULL OR sv.id_acceso = ci.id_acceso)
      AND ( (sv.fecha = ci.fecha AND sv.id_bloque = ci.id_bloque)
         OR (sv.fecha < ci.fecha AND sv.fecha >= DATE_SUB(ci.fecha, INTERVAL 28 DAY)
             AND EXISTS (SELECT 1 FROM v_tipo_dia t2 WHERE t2.fecha = sv.fecha AND t2.tipo_dia = td.tipo_dia)) )
GROUP BY ci.fecha, td.tipo_dia, ci.id_acceso, ci.id_bloque, ci.cantidad;
