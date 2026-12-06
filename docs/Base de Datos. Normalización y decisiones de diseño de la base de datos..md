**Proyecto:** Ejercicio 7 — Registro de vehículos de un parqueo particular (Equipo 4)
**Motor:** PostgreSQL, acceso por JDBC desde una capa DAO independiente.

---
## 0. Resumen

Partimos de todo lo que el parqueador anota en la libreta como si fuera una sola tabla gigante y la fuimos separando hasta que cada dato quedó en un único lugar:

1. **1FN:** los abonos eran un grupo repetido (un vehículo tiene muchos), así que pasaron a su propia tabla.
2. **2FN:** casi se cumple sola, porque las claves de las tablas son simples. Solo había que cuidar la clave `(chapa, mes, anio)` de los abonos.
3. **3FN:** aquí estuvo el trabajo real. Eliminamos las dependencias transitivas y salieron `vehiculos`, `turnos` y `cuentas`. Los datos de configuración (`tarifas`, `capacidad`) quedaron aislados en tablas de una sola fila.

Después tomamos decisiones conscientes que se apartan de la teoría pura (guardar `importe` y totales aunque sean derivados, guardar `tarifa_aplicada` como valor, no poner clave foránea en `abonos`). Cada una está justificada en la sección 8.

**Frase para recordar las tres formas normales:**
*Cada atributo depende de la clave, de toda la clave y de nada más que la clave.*

---

## 1. El problema, en lo que importa para la base de datos

| Dato del enunciado | Qué implica para el modelo |
|---|---|
| La chapa es única y el vehículo tiene tipo, marca, color, propietario y teléfono | Entidad `vehiculos` con clave natural `chapa` |
| Cada estancia es un servicio con entrada, salida, tarifa, importe y turno | Entidad `servicios` |
| Los turnos se abren y cierran con el total recaudado | Entidad `turnos` |
| El parqueador y el dueño usan el sistema con contraseña | Entidad `cuentas` con `password_hash` |
| El dueño configura tarifas y capacidad (40 autos, 30 motos) | Tablas de configuración `tarifas` y `capacidad` |
| Algunos clientes pagan un abono mensual (número, vehículo, mes, año, importe) | Entidad `abonos` |
| El dueño revisa la caja al final | Entidad `cuadres_dia` |
| Un vehículo presente es el que aún no ha salido | No hay tabla ni campo "presente": es `hora_salida IS NULL` |
| El triciclo ocupa espacio de auto | Se resuelve con el dominio de `tipo` y la lógica del DAO (decisión D6) |

---

## 2. Las tres reglas de normalización

| Forma | Regla | Pregunta que nos hacemos |
|---|---|---|
| **1FN** | Valores atómicos, sin grupos repetidos y con clave primaria | ¿Hay algo que se repita en la misma fila o una celda con varios valores? |
| **2FN** | Cumple 1FN y ningún atributo depende de solo una parte de una clave compuesta | Si la clave tiene varias columnas, ¿todo depende de todas? |
| **3FN** | Cumple 2FN y ningún atributo no clave depende de otro atributo no clave | ¿Hay un dato que realmente lo determina otro dato que no es la clave? |

---

## 3. Punto de partida: la hoja única

Todo lo que se anota y se calcula, en una sola relación `R`. Las llaves `{ }` marcan un grupo repetido:

```
R( servicio_id, chapa, tipo, marca, color, propietario, telefono,
   hora_entrada, hora_salida, tarifa_aplicada, importe,
   turno_id, fecha_turno, hora_inicio, hora_fin, total_turno,
   parqueador_id, nombre, usuario, password_hash, rol,
   tarifa_auto, tarifa_moto, tarifa_nocturna, capacidad_autos, capacidad_motos,
   { abono_id, mes, anio, importe_abono } )
```

### Por qué esta hoja es un problema (anomalías)

| Anomalía | Ejemplo en el parqueo |
|---|---|
| **Actualización** | Un cliente cambia de teléfono: hay que corregirlo en todos los servicios de su chapa. Si se olvida uno, los datos se contradicen. |
| **Inserción** | No se puede registrar un vehículo, una cuenta o un turno hasta que exista un servicio que los use. |
| **Eliminación** | Si se borra el único servicio de un vehículo, desaparecen también su propietario, su marca y su color. |
| **Redundancia de configuración** | Las tarifas y la capacidad se repetirían en cada fila de servicio. Cambiar un precio obligaría a tocar todas. |

---

## 4. Primera forma normal (1FN)

**Problema detectado:** el grupo repetido `{ abono_id, mes, anio, importe_abono }`. Un vehículo tiene un abono por cada mes, así que no cabe en una sola fila.

**Solución:** los abonos pasan a una relación propia con una fila por abono.

**Atomicidad del resto de campos** (decisiones pequeñas que conviene saber explicar):

- `propietario` queda como un solo campo, porque el enunciado no pide buscar por nombre o apellido por separado.
- `hora_entrada` y `hora_salida` son `timestamp`: el cálculo del importe trabaja con instantes (horas completas, horario nocturno), no con fecha y hora por separado.

**Resultado:**

```
R1( servicio_id, chapa, tipo, marca, ..., rol, tarifa_auto, ..., capacidad_motos )
ABONOS( abono_id, chapa, mes, anio, importe )
```

---

## 5. Segunda forma normal (2FN)

Aquí la 2FN casi se cumple sola:

- `R1` tiene una clave de un solo atributo (`servicio_id`). No puede haber dependencias parciales.
- `ABONOS` tiene como clave candidata `(chapa, mes, anio)`, y `importe` depende de la clave completa.

**Cómo se vería una violación real:** si pusiéramos `marca` dentro de `ABONOS`, la marca dependería solo de `chapa`, que es una parte de la clave candidata. Eso es una dependencia parcial, y es justo lo que la 2FN prohíbe.

> **Para la exposición:** conviene decir con honestidad que la 2FN no obligó a separar nada nuevo. El trabajo fuerte está en la 3FN.

---

## 6. Tercera forma normal (3FN)

Buscamos **dependencias transitivas**: cadenas `clave → atributo no clave → otros atributos`.

```mermaid
flowchart LR
  subgraph C1["Cadena 1"]
    A1["servicio_id"] --> B1["chapa"] --> D1["marca, color,<br/>propietario, teléfono, tipo"]
  end
  D1 --> T1(["tabla nueva: vehiculos"])
  subgraph C2["Cadena 2"]
    A2["servicio_id"] --> B2["turno_id"] --> D2["fecha, hora_inicio,<br/>hora_fin, total, parqueador_id"]
  end
  D2 --> T2(["tabla nueva: turnos"])
  subgraph C3["Cadena 3"]
    A3["turno_id"] --> B3["parqueador_id"] --> D3["nombre, usuario,<br/>password_hash, rol"]
  end
  D3 --> T3(["tabla nueva: cuentas"])
```

### Dependencias funcionales del problema

| Determinante                      | Determina                                                            | Tabla resultante |
| --------------------------------- | -------------------------------------------------------------------- | ---------------- |
| `chapa`                           | tipo, marca, color, propietario, teléfono                            | `vehiculos`      |
| `servicio_id`                     | chapa, hora_entrada, hora_salida, tarifa_aplicada, importe, turno_id | `servicios`      |
| `turno_id`                        | fecha, hora_inicio, hora_fin, total, parqueador_id                   | `turnos`         |
| `parqueador_id` (cuenta)          | nombre, usuario, password_hash, rol                                  | `cuentas`        |
| `abono_id` o `(chapa, mes, anio)` | importe (y el otro identificador)                                    | `abonos`         |
| `id` (fila única)                 | tarifa_auto, tarifa_moto, tarifa_nocturna                            | `tarifas`        |
| `id` (fila única)                 | capacidad_autos, capacidad_motos                                     | `capacidad`      |
| `fecha`                           | total, creado_en                                                     | `cuadres_dia`    |

### Dos casos que merecen explicación

**El tipo de vehículo y las tarifas.** En teoría hay una cadena `chapa → tipo → categoría (auto o moto) → tarifa`. No creamos tablas para `tipo` ni para `categoría` porque el conjunto es **cerrado** (auto, moto, triciclo) y lo controla un `CHECK` en `vehiculos.tipo`. Ningún atributo depende de `tipo` dentro de `vehiculos`, así que no hay redundancia almacenada. El triciclo paga la tarifa de auto y ocupa espacio de auto: esa correspondencia vive en el DAO (ver D6).

**El parqueador del servicio.** `servicios` no tiene `parqueador_id`. Como el importe se suma al turno de quien registra la salida, el parqueador que cobró es el del turno. Guardarlo también en `servicios` sería una dependencia transitiva (`servicio_id → turno_id → parqueador_id`).

---
### Modelo físico en PostgreSQL)

| Tabla         | Columnas                                                                                                                                                                                                                                                                             |
| ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `cuentas`     | `id bigint` PK · `creado_en timestamp` (por defecto la hora local) · `nombre varchar(120)` · `password_hash varchar(255)` · `rol varchar(10)` · `usuario varchar(60)` único                                                                                                          |
| `turnos`      | `id bigint` PK · `fecha date` (por defecto hoy) · `hora_inicio timestamp` · `hora_fin timestamp` (admite nulo mientras el turno está abierto) · `parqueador_id bigint` FK → `cuentas` · `total numeric(12,2)` por defecto 0                                                          |
| `servicios`   | `id bigint` PK · `chapa varchar(7)` FK → `vehiculos` · `hora_entrada timestamp` · `hora_salida timestamp` (nulo mientras el vehículo está dentro) · `importe numeric(12,2)` por defecto 0 · `tarifa_aplicada numeric(10,2)` · `turno_id bigint` FK → `turnos` (nulo hasta la salida) |
| `vehiculos`   | `chapa varchar(7)` PK · `color varchar(50)` · `marca varchar(70)` · `propietario varchar(120)` · `telefono varchar(30)` · `tipo varchar(10)`                                                                                                                                         |
| `abonos`      | `id bigint` PK · `chapa varchar(7)` · `mes smallint` · `anio smallint` · `importe numeric(12,2)` · único `(chapa, mes, anio)`                                                                                                                                                        |
| `tarifas`     | `id smallint` PK · `tarifa_auto numeric(10,2)` (100) · `tarifa_moto numeric(10,2)` (50) · `tarifa_nocturna numeric(10,2)` (20)                                                                                                                                                       |
| `capacidad`   | `id smallint` PK · `capacidad_autos integer` (40) · `capacidad_motos integer` (30)                                                                                                                                                                                                   |
| `cuadres_dia` | `fecha date` PK · `total numeric(12,2)` · `creado_en timestamp`                                                                                                                                                                                                                      |

### 7.3 Verificación de 3FN, tabla por tabla

| Tabla | Claves | Atributos que dependen de la clave | Comprobación |
|---|---|---|---|
| `cuentas` | `id`, `usuario` (única) | nombre, password_hash, rol, creado_en | Dos claves candidatas y ninguna dependencia entre atributos. |
| `turnos` | `id` | fecha, hora_inicio, hora_fin, total, parqueador_id | Del parqueador solo se guarda la FK, no su nombre. |
| `servicios` | `id` | chapa, hora_entrada, hora_salida, tarifa_aplicada, importe, turno_id | Del vehículo solo está la FK y del parqueador nada (se deriva del turno). |
| `vehiculos` | `chapa` | tipo, marca, color, propietario, telefono | `tipo` es un dominio cerrado y ningún atributo depende de él. |
| `abonos` | `id`, `(chapa, mes, anio)` | importe | Dos claves candidatas, e `importe` depende de ambas. |
| `tarifas` | `id` | las tres tarifas | Tabla de una sola fila. Cada columna depende solo de `id`. |
| `capacidad` | `id` | capacidad_autos, capacidad_motos | Igual que `tarifas`. |
| `cuadres_dia` | `fecha` | total, creado_en | Cada cuadre se identifica por su fecha. |

---

## 8. Decisiones de diseño y cómo defenderlas

Cada decisión tiene: **qué hicimos**, **qué alternativa había**, **por qué elegimos esta** y **qué responder si preguntan**.

### D1. Parqueador del servicio = quien registra la salida

- **Qué hicimos:** `servicios` guarda `turno_id` y no `parqueador_id`. El parqueador se obtiene por `servicios → turnos → cuentas`.
- **Alternativa:** guardar el parqueador también en `servicios`.
- **Por qué:** evita una dependencia transitiva. Además `turno_id` queda nulo mientras el vehículo está dentro y se asigna al registrar la salida.
- **Si preguntan:** "El enunciado habla del parqueador que atendió el servicio. Para nosotros es quien cobra, o sea quien registra la salida, y ese dato ya está en el turno."

### D2. `tarifa_aplicada` es un valor, no una FK a `tarifas`

- **Qué hicimos:** al registrar la salida se copia al servicio la tarifa por hora que se le cobró. Si el dueño cambia los precios, los servicios antiguos no se tocan.
- **Alternativa:** versionar las tarifas con fecha de vigencia y guardar una FK en cada servicio.
- **Por qué:** `tarifas` solo guarda los precios vigentes, sin historial. Por eso ningún otro dato determina el precio cobrado aquel día: es un hecho propio del servicio y depende solo de su `id`. No hay redundancia, es una fotografía.
- **Limitación a reconocer:** se guarda solo el precio por hora. El `importe` sí queda completo, así que el historial del dinero no se pierde. Lo que no se puede reproducir con exactitud es el desglose si la tarifa nocturna cambió después.
- **Si preguntan:** "No es una dependencia transitiva porque la tabla de tarifas no conserva el pasado: el precio cobrado solo se puede saber guardándolo en el servicio."

### D3. El triciclo paga la tarifa de auto y ocupa espacio de auto

- **Qué hicimos:** `vehiculos.tipo` admite auto, moto y triciclo (controlado por un `CHECK`). Para cobrar y para contar espacios, el DAO trata el triciclo como auto.
- **Alternativa:** tablas `tipo_vehiculo` y `categoria` con la capacidad por categoría.
- **Por qué:** el conjunto de tipos es cerrado y pequeño. Las tablas extra habrían añadido uniones sin eliminar ninguna redundancia real.
- **Si preguntan:** "Si el parqueo agregara tipos nuevos, `tipo` pasaría a ser una tabla y las tarifas pasarían a filas. Con tres tipos fijos, el `CHECK` es suficiente."

### D4. `tarifas` y `capacidad` son tablas de una sola fila, con columnas por categoría

- **Qué hicimos:** una fila con `tarifa_auto`, `tarifa_moto` y `tarifa_nocturna`, y otra con `capacidad_autos` y `capacidad_motos`.
- **Posible objeción:** "Las columnas por categoría son un grupo repetido en horizontal, ¿no viola 1FN?"
- **Respuesta:** formalmente cada columna depende solo de `id`, así que cumple 3FN. Es cierto que las columnas por categoría son una decisión práctica: añadir una categoría exigiría un `ALTER TABLE`. Se acepta porque las categorías son un conjunto cerrado de dos (auto y moto), y a cambio las consultas y la pantalla de configuración son más simples. Si el conjunto creciera, la categoría pasaría a ser la clave y cada una sería una fila.

### D5. Una sola tarifa nocturna

- **Qué hicimos:** `tarifa_nocturna` es un único valor para todos los tipos.
- **Qué dice el enunciado:** un precio nocturno fijo para cada tipo de vehículo.
- **⚠ Confirmar:** dejar escrita en la memoria del proyecto la interpretación del cobro nocturno que usa el código (qué se cobra, en qué franja y si es por hora o fijo por estancia), y mencionar si el profesor ya la validó. Es el punto donde el modelo se separa más de la letra del enunciado, así que debe poder explicarse sin dudas.

### D6. `importe`, `turnos.total` y `cuadres_dia.total` son datos derivados que se guardan

- **Qué hicimos:** se guardan aunque podrían calcularse. El importe sale de entrada, salida, tarifa y abono. El total del turno es la suma de los importes de sus servicios. El total del día es la suma de los turnos.
- **Por qué:** el enunciado pide registrarlos. Además, la caja no debe cambiar si mañana cambian las reglas de cobro, y el cierre del turno se hace una vez: `TurnoDAO.cerrar` suma los importes de los servicios con ese `turno_id`.
- **Cómo lo controlamos:** consultas de verificación (sección 10, V1 y V2) que detectan cualquier desajuste.
- **Si preguntan:** "Es redundancia controlada y deliberada. No es un descuido de normalización."

### D7. "Vehículo presente" no es un campo: es `hora_salida IS NULL`

- **Qué hicimos:** no existe un campo booleano `dentro`. Un vehículo está dentro mientras su servicio no tiene `hora_salida`.
- **Por qué:** un booleano duplicaría la información de `hora_salida` y podrían contradecirse.
- **Garantía en la base de datos:** el índice único parcial `uq_servicio_activo_por_chapa` sobre `servicios(chapa)` donde `hora_salida IS NULL` impide que una chapa esté dos veces dentro.

### D8. Un solo turno abierto por parqueador

- **Qué hicimos:** el índice único parcial `uq_turno_abierto_por_parqueador` sobre `turnos(parqueador_id)` donde `hora_fin IS NULL`.
- **Por qué:** impide abrir un segundo turno sin cerrar el anterior, y se garantiza en la base de datos y no solo en la pantalla.

### D9. ABONO es una entidad fuerte y no tiene FK hacia `vehiculos`

- **Qué hicimos:** `abonos` tiene su propio `id`, una restricción única `(chapa, mes, anio)` y no referencia a `vehiculos`. El vínculo es por el valor de la chapa.
- **Por qué:** un cliente puede abonar su chapa **antes** de que el vehículo entre por primera vez y quede en el registro global. Con una FK, ese abono sería imposible.
- **Qué garantiza igual:** la restricción única evita dos abonos de la misma chapa el mismo mes. Los `CHECK` validan formato de chapa, mes, año e importe.
- **Riesgo que hay que reconocer:** una chapa mal escrita crea un abono que nadie podrá usar, y la base de datos no lo detecta. La mitigación está en la interfaz: validar el formato y mostrar un mensaje claro. La chapa debe normalizarse igual (mayúsculas) en `abonos` y en `vehiculos`.
- **Si preguntan:** "Es una entidad fuerte porque no depende de que el vehículo exista. En el MER lo representamos con una relación opcional por valor, y así se refleja en el script."

### D10. `cuadres_dia` no guarda quién cuadró

- **Qué hicimos:** la tabla tiene `fecha`, `total` y `creado_en`. No se relaciona con `cuentas`.
- **Por qué:** el enunciado solo dice que el dueño revisa la caja. No pide registrar quién lo hizo. Solo un usuario administrador puede ejecutar el cuadre, y eso es un **control de acceso** que valida la capa de servicio con el rol de la sesión, no un dato que haya que guardar.
- **Lo que se pierde:** si hubiera varios administradores, no se sabría después cuál cuadró cada día. Es una decisión válida mientras no se exija auditoría.
- **⚠ Confirmar:** qué ocurre si se intenta cuadrar una fecha que ya tiene cuadre (¿se rechaza con un mensaje o se reemplaza el total?) y si, tras el cuadre, los turnos de esa fecha quedan congelados. Hay que dejar escrita la respuesta y usarla en el caso de prueba.

### D11. Claves primarias: sustitutas y naturales

- **Sustitutas (`id bigint`)** en `cuentas`, `turnos`, `servicios` y `abonos`, que no tienen un identificador natural estable.
- **Naturales** en `vehiculos` (`chapa`, única según el enunciado) y en `cuadres_dia` (`fecha`, un cuadre por día).
- **`usuario`** es clave alterna de `cuentas`, con un índice que no distingue mayúsculas de minúsculas (`uq_cuentas_usuario_sin_distinguir_mayusculas`).

### D12. Contraseñas

- **Qué hicimos:** `cuentas` guarda `password_hash varchar(255)`, nunca la contraseña.
- **⚠ Confirmar:** el algoritmo exacto que usa el código (por ejemplo SHA-256 con sal o BCrypt) para poder nombrarlo en la exposición.

### D13. Reglas que resuelve la base de datos y reglas que resuelve el DAO

| Regla | Dónde se garantiza |
|---|---|
| Una chapa no puede estar dos veces dentro | Índice único parcial `uq_servicio_activo_por_chapa` |
| Un solo turno abierto por parqueador | Índice único parcial `uq_turno_abierto_por_parqueador` |
| `usuario` único sin distinguir mayúsculas | Índice sobre `LOWER(usuario)` |
| Formato de chapa, tipo, rol, importes y fechas | Restricciones `CHECK` (`CK_vehiculos_chapa`, `CK_vehiculos_tipo`, `CK_cuentas_rol`, `CK_servicios_*`, `CK_turnos_*`, `CK_abonos_*`, `CK_tarifas_*`, `CK_capacidad_*`, `CK_cuadres_total`) |
| Coherencia entre salida y turno de un servicio | Restricción `servicios_turno_coherente` |
| No exceder la capacidad por categoría | DAO, dentro de una transacción: `ServicioDAO.registrarEntrada` bloquea la fila de `capacidad` con `FOR UPDATE` y cuenta los servicios activos antes de insertar |
| Suma del turno al cierre | DAO: `TurnoDAO.cerrar` suma los importes de los servicios con ese `turno_id` |
| Horas completas y tarifa nocturna | Cálculo en la capa de negocio |
| Solo el administrador cuadra el día | Capa de servicio, validando el rol de la sesión |

---

## 9. El MER (diagrama entidad-relación)

Notación: las líneas punteadas son relaciones normales. La relación entre `VEHICULO` y `ABONO` es **por valor de la chapa**, sin clave foránea, con participación opcional del vehículo. `TARIFA`, `CAPACIDAD` y `CUADRE_DIA` no se relacionan con otras entidades.

```
cuentas     ( *id, nombre, usuario, password_hash, rol, creado_en )

turnos      ( *id, fecha, hora_inicio, hora_fin, total, #parqueador_id )

servicios   ( *id, #chapa, hora_entrada, hora_salida, tarifa_aplicada, importe, #turno_id )

vehiculos   ( *chapa, tipo, marca, color, propietario, telefono )

abonos      ( *id, chapa, mes, anio, importe )          -- UNIQUE(chapa, mes, anio), sin FK

tarifas     ( *id, tarifa_auto, tarifa_moto, tarifa_nocturna )

capacidad   ( *id, capacidad_autos, capacidad_motos )

cuadres_dia ( *fecha, total, creado_en )

```

### Cardinalidades

| Relación            | Cardinalidad        | Lectura                                                                                                      |
| ------------------- | ------------------- | ------------------------------------------------------------------------------------------------------------ |
| CUENTA – TURNO      | 1 : N               | Una cuenta (parqueador) abre muchos turnos y cada turno lo abre una.                                         |
| TURNO – SERVICIO    | 0..1 : N            | Un turno cobra muchos servicios. Un servicio no tiene turno mientras el vehículo sigue dentro.               |
| VEHICULO – SERVICIO | 1 : N               | Un vehículo puede tener muchas estancias.                                                                    |
| VEHICULO – ABONO    | 0..1 : N, por valor | Un vehículo puede tener muchos abonos, pero un abono puede existir antes de que el vehículo esté registrado. |

### Correspondencia MER y tablas

| Entidad del MER | Tabla física |
|---|---|
| CUENTA | `cuentas` |
| TURNO | `turnos` |
| SERVICIO | `servicios` |
| VEHICULO | `vehiculos` |
| ABONO | `abonos` |
| TARIFA | `tarifas` |
| CAPACIDAD | `capacidad` |
| CUADRE_DIA | `cuadres_dia` |

---

## 10. Consultas SQL de reporte y de verificación

> Los signos `?` son parámetros de JDBC (`PreparedStatement`).
> ⚠ **Confirmar:** los literales de `tipo` y `rol` (aquí `'auto'`, `'triciclo'`, `'moto'`) deben coincidir con los de los `CHECK` del script.

**R1. Vehículos presentes** (en orden de llegada más reciente primero, como la lista enlazada):

```sql
SELECT s.id, s.chapa, v.tipo, v.marca, v.color, v.propietario, s.hora_entrada
FROM servicios s
JOIN vehiculos v ON v.chapa = s.chapa
WHERE s.hora_salida IS NULL
ORDER BY s.hora_entrada DESC;
```

**R2. Espacios libres por categoría** (el triciclo cuenta como auto):

```sql
SELECT c.capacidad_autos - p.autos AS libres_autos,
       c.capacidad_motos - p.motos AS libres_motos
FROM capacidad c
CROSS JOIN (
  SELECT COUNT(*) FILTER (WHERE LOWER(v.tipo) IN ('auto', 'triciclo')) AS autos,
         COUNT(*) FILTER (WHERE LOWER(v.tipo) = 'moto') AS motos
  FROM servicios s
  JOIN vehiculos v ON v.chapa = s.chapa
  WHERE s.hora_salida IS NULL
) p;
```

**R3. ¿Está dentro esta chapa?**

```sql
SELECT EXISTS (
  SELECT 1 FROM servicios WHERE chapa = ? AND hora_salida IS NULL
) AS esta_dentro;
```

**R4. Vehículos con más de 24 horas de estancia** (respecto a la fecha y hora indicada):

```sql
SELECT s.chapa, v.tipo, v.propietario, v.telefono, s.hora_entrada,
       ROUND(EXTRACT(EPOCH FROM (?::timestamp - s.hora_entrada)) / 3600, 1) AS horas
FROM servicios s
JOIN vehiculos v ON v.chapa = s.chapa
WHERE s.hora_salida IS NULL
  AND s.hora_entrada < ?::timestamp - INTERVAL '24 hours'
ORDER BY s.hora_entrada;
```

**R5. ¿Tiene esta chapa un abono vigente este mes?**

```sql
SELECT EXISTS (
  SELECT 1 FROM abonos WHERE chapa = ? AND mes = ? AND anio = ?
) AS abonado;
```

**R6. Caja por turno:**

```sql
SELECT t.id, t.fecha, c.nombre AS parqueador, t.hora_inicio, t.hora_fin, t.total
FROM turnos t
JOIN cuentas c ON c.id = t.parqueador_id
ORDER BY t.fecha DESC, t.hora_inicio DESC;
```

**R7. Servicios cobrados en un turno:**

```sql
SELECT s.id, s.chapa, s.hora_entrada, s.hora_salida, s.tarifa_aplicada, s.importe
FROM servicios s
WHERE s.turno_id = ?
ORDER BY s.hora_salida;
```

**R8. Días con turnos pero sin cuadre** (la caja que el administrador aún no revisó):

```sql
SELECT t.fecha, SUM(t.total) AS total_pendiente
FROM turnos t
LEFT JOIN cuadres_dia c ON c.fecha = t.fecha
WHERE c.fecha IS NULL
GROUP BY t.fecha
ORDER BY t.fecha;
```

**V1. Verificación: el total de cada turno cerrado coincide con la suma de sus servicios** (respalda la decisión D6):

```sql
SELECT t.id, t.total, COALESCE(SUM(s.importe), 0) AS suma_real
FROM turnos t
LEFT JOIN servicios s ON s.turno_id = t.id
WHERE t.hora_fin IS NOT NULL
GROUP BY t.id, t.total
HAVING t.total <> COALESCE(SUM(s.importe), 0);
```

**V2. Verificación: cada cuadre coincide con la suma de los turnos de su fecha:**

```sql
SELECT c.fecha, c.total, COALESCE(SUM(t.total), 0) AS suma_turnos
FROM cuadres_dia c
LEFT JOIN turnos t ON t.fecha = c.fecha
GROUP BY c.fecha, c.total
HAVING c.total <> COALESCE(SUM(t.total), 0);
```

Si V1 y V2 no devuelven filas, las redundancias controladas de D6 están consistentes.

---

## 11. Guion sugerido de exposición

Tiempos orientativos para unos 10 minutos. Completar el reparto según los integrantes.

| # | Tema | Sección | Tiempo | Quién |
|---|---|---|---|---|
| 1 | Qué datos maneja el problema | 1 | 1 min | ⚠ completar |
| 2 | La hoja única y sus anomalías | 3 | 1 min | ⚠ completar |
| 3 | 1FN y 2FN | 4 y 5 | 1,5 min | ⚠ completar |
| 4 | 3FN: las cadenas de dependencia | 6 | 2 min | ⚠ completar |
| 5 | Modelo final y verificación | 7 | 1,5 min | ⚠ completar |
| 6 | MER | 9 | 1 min | ⚠ completar |
| 7 | Decisiones que se apartan de la teoría (D2, D4, D6, D9) | 8 | 2 min | ⚠ completar |
| 8 | Consultas de reporte | 10 | 1 min | ⚠ completar |

**Consejos para el tribunal:**

- Empiecen por el problema (las anomalías) y no por las definiciones. Se entiende mejor por qué se normaliza.
- Muestren las cadenas de la sección 6 con el diagrama. Es lo más convincente.
- Reconozcan con naturalidad la 2FN trivial y las redundancias controladas. Decirlo antes de que lo pregunten da seguridad.
- Las decisiones D2, D4, D6 y D9 son las que más preguntas generan. Ensáyenlas.

---

## 12. Preguntas probables y cómo responder

| Pregunta | Respuesta breve |
|---|---|
| ¿En qué forma normal está el modelo? | En 3FN. `cuentas` y `abonos` además cumplen BCNF, porque tienen dos claves candidatas y cada atributo depende de ambas por completo. |
| ¿Por qué `abonos` no tiene clave foránea hacia `vehiculos`? | Porque se puede abonar una chapa antes de que entre al registro global. La unicidad `(chapa, mes, anio)` y los `CHECK` mantienen la integridad que sí es posible. |
| ¿Por qué guardan `importe` si se puede calcular? | Porque el enunciado lo pide y porque la caja no debe cambiar si cambian las reglas. Se verifica con las consultas V1 y V2. |
| ¿`tarifa_aplicada` no depende de `tarifas`? | No: `tarifas` solo guarda el precio vigente. El precio cobrado es un hecho del servicio y no se puede reconstruir desde otra tabla. |
| ¿Las columnas `tarifa_auto` y `tarifa_moto` no violan 1FN? | Cada columna depende solo de `id`. Es una decisión práctica para un conjunto cerrado de dos categorías. Con más categorías pasarían a filas. |
| ¿Dónde está el parqueador del servicio? | En el turno. Quien registra la salida cobra, y el servicio queda ligado a ese turno. |
| ¿Cómo evitan dos vehículos con la misma chapa dentro? | Con un índice único parcial sobre `servicios(chapa)` donde `hora_salida IS NULL`. |
| ¿Cómo evitan pasar la capacidad si dos parqueadores registran a la vez? | La entrada se hace en una transacción que bloquea la fila de `capacidad` con `FOR UPDATE`, cuenta los servicios activos y solo entonces inserta. |
| ¿Cómo saben que un vehículo está dentro? | No hay campo para eso: `hora_salida IS NULL`. Así no puede haber contradicción entre dos datos. |
| ¿Por qué el triciclo no tiene tarifa propia? | El enunciado dice que ocupa espacio de auto, y se le cobra como auto. Esa regla vive en el DAO. |
| ¿Qué es `cuadres_dia`? | El registro del cierre de caja del día que hace el administrador: congela el total de los turnos de esa fecha. ⚠ Confirmar el comportamiento ante un cuadre repetido. |
| ¿Cómo guardan las contraseñas? | Solo el resumen (`password_hash`), nunca el texto. ⚠ Indicar el algoritmo usado. |
| ¿Por qué `id bigint` y no la chapa o el número de servicio? | Porque servicios, turnos, cuentas y abonos no tienen un identificador natural estable. `vehiculos` sí lo tiene (la chapa) y `cuadres_dia` también (la fecha). |

---

## 13. Lista de verificación antes de exponer

- [ ] ⚠ Confirmar el comportamiento de un cuadre repetido y si el cuadre congela los turnos de la fecha (D10).
- [ ] ⚠ Dejar escrita la interpretación de la tarifa nocturna y si el profesor la validó (D5).
- [ ] ⚠ Indicar el algoritmo de resumen de contraseñas (D12).
- [ ] ⚠ Comprobar que los literales de `tipo` y `rol` en las consultas coinciden con los `CHECK` del script.
- [ ] Ejecutar V1 y V2 sobre datos de prueba y comprobar que no devuelven filas.
- [ ] Comprobar que el MER entregado coincide con el modelo físico de Enterprise Architect (sin relación entre `cuentas` y `cuadres_dia`, y con `abonos` sin clave foránea).
- [ ] Repartir las secciones del guion entre los integrantes y ensayar con cronómetro.
