# Decisión técnica: tabla legada `tbl_voto` (P1-04)

Estado: **propuesta para revisión**. No se ha ejecutado ninguna eliminación ni modificación sobre bases existentes.

## 1. Estado verificado

| Aspecto | Hallazgo |
|---|---|
| Creación (V1) | `tbl_voto(id_voto, voto, fecha_hora_voto, id_usuario, id_debate)` con FK a `usuario` e índice único `(id_usuario, id_debate)`. Asocia ciudadano y opción. |
| Migración V2 | No la elimina. Copia quién votó a `participacion_debate` (con fecha) y las opciones a `voto_debate` con `ORDER BY random()`. Añade `COMMENT ON TABLE` indicando LEGADO. |
| Código productivo | Ninguna entidad JPA ni repositorio mapea `tbl_voto`. `VotoService` escribe en `participacion_debate` y `voto_debate`. |
| Resultados | `ResultadoService` calcula resultados desde `voto_debate` y `voto_propuesta`; no lee `tbl_voto`. |
| Referencias restantes | Solo migraciones V1/V2 y el script manual `db/manual/voto-unico-postgresql.sql`, que no se ejecuta automáticamente. |
| Dependencias | La FK `tbl_voto.id_usuario -> usuario` no tiene `ON DELETE`: una cuenta con votos legados no puede eliminarse físicamente. `CiudadanoService.eliminarCiudadano` no los cuenta; la violación de FK se traduce a 409 con un mensaje que habla de participaciones, no de votos legados. |

Verificado con `MigracionV1ToV2PostgresIT` (datos sintéticos): V1 -> V2 copia las participaciones y opciones de ciudadanos, no duplica, no copia votos de cuentas no ciudadanas y conserva `tbl_voto` intacta.

## 2. Información históricamente expuesta

Mientras `tbl_voto` exista, para votos anteriores a V2 la base relaciona directamente **ciudadano, debate, opción y fecha**. Esa relación no se expone por la API, pero sí está disponible para quien tenga acceso a la base, a copias de seguridad o a registros.

## 3. Limitaciones del anonimato actual

- `participacion_debate` relaciona ciudadano y debate. Es necesario para la regla de voto único y se mantiene.
- `voto_debate` no guarda el ciudadano, pero **ambas tablas usan secuencias que avanzan a la vez**: `VotoService` inserta participación y voto en la misma transacción. La prueba `documentaLaCorrelacionPorOrdenDeInsercionEnVotosDeDebate` demuestra que el k-ésimo participante coincide con el k-ésimo voto por orden de `id`.
- Los votos migrados desde V2 sí se barajan (`ORDER BY random()`), pero los votos nuevos no.
- Separar tablas **no garantiza** que sea imposible correlacionar identidad y voto. No es anonimato criptográfico.

## 4. Opciones

| Opción | Preserva resultados | Integridad de participaciones | Reversible | Privacidad |
|---|---|---|---|---|
| A. Mantener `tbl_voto` | Sí | Sí | Sí | Sin mejora |
| B. Retirar el vínculo (borrador V3) | Sí (recuentos por debate y opción) | Sí | Solo desde respaldo | Elimina la asociación en la tabla legada |
| C. Eliminar `tbl_voto` (futuro V4) | Sí | Sí | No sin respaldo | Máxima en la tabla legada |

## 5. Recomendación

1. **Ahora**: no modificar bases existentes. Mantener el borrador fuera de `db/migration`.
2. **Antes de B**: respaldo cifrado de `tbl_voto` fuera de la base, restauración probada en una base efímera y conciliación de recuentos con `voto_debate`.
3. **Aplicar B** (`Backend/db/borradores/V3__retirar_vinculo_legado_tbl_voto.BORRADOR.sql`). Ya está validado en una base efímera por `MigracionV1ToV2PostgresIT.borradorV3RetiraElVinculoCiudadanoOpcionSinAlterarLosRecuentos`.
4. **Después de B**: decidir C tras un periodo de observación y con autorización explícita.
5. **Mitigar la correlación por orden** en el modelo nuevo (próxima etapa): identificadores de `voto_debate` no derivables del orden de participación (UUID generado al voto) o publicación por lotes aleatorizada al cierre.

## 6. Respaldo y recuperación

- Antes de B o C: `pg_dump` de `tbl_voto` cifrado y almacenado fuera del servidor, con hash registrado.
- Restauración probada en una base efímera antes de cualquier cambio.
- Ventana de reversión: solo mientras exista el respaldo. Sin respaldo, C es irreversible.

## 7. Addendum etapa 4 (A1 y A2)

**A1: correlación por orden.** Un UUID aleatorio para `voto_debate.id` y `voto_propuesta.id` elimina solo la correlación por valor de identificador. No elimina la correlación por orden físico del heap de PostgreSQL ni por orden de confirmación de la transacción, que siguen revelando la secuencia de inserción. Además, el UUID no cambia la relación entre `participacion` (quién votó) y el momento del voto. Decisión: no se implementa migración. Riesgo residual documentado. La mitigación real requiere publicar los votos por lotes en orden aleatorio, lo que cambia el comportamiento del producto y debe decidirse aparte. Propuestas tiene el mismo patrón por código; no se ha probado con una prueba dedicada.

**A2: instalación nueva frente a actualización.** Instalación nueva: V1 y V2 corren sin filas en `tbl_voto` (probado). No hace falta V3 para funcionar. Actualización con datos: respaldo cifrado, conciliación de recuentos y después V3 (borrador validado en base efímera). V4 (eliminar `tbl_voto`) queda para una decisión separada. V1 y V2 no se modifican.

## 8. Próximos pasos que requieren autorización

- Autorizar B en un entorno de staging con copia de datos reales anonimizada.
- Autorizar C solo después de verificar B en producción y con respaldo validado.
