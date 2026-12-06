# Casos de prueba del CU-6 «Registrar Salida»

Estructura vacía y un solo elemento · Parqueo del Hospital · Ingeniería del Software II · 3 de diciembre de 2026

## 1. Descripción general

Este documento diseña los casos de prueba funcionales del CU-6 «Registrar Salida» siguiendo la Conferencia 10 (caso de prueba, procedimiento de prueba, caja negra y caja blanca) y la Conferencia 11 (secciones, escenarios, matriz con valores V / I / NA, descripción de variables y registro de defectos). Todo el contenido se dedujo del código del proyecto Parqueo\_Hospital: `ServicioParqueo.registrarSalida`, `ServicioDAO.registrarSalida`, `ControladorPresentes`, `ControladorDialogoSalida`, `ListaEnlazadaVehiculos`, `Validadores` y `CalculadoraParqueo`.

La estructura bajo prueba es la lista enlazada de vehículos presentes (`ListaEnlazadaVehiculos`), que se encuentra en uno de dos estados. Cada estado es una sección de pruebas:

```
 ┌────────────────┐   registrar entrada   ┌───────────────────────────┐
 │     VACÍA      │ ────────────────────▶ │       UN ELEMENTO         │
 │  cabeza → ∅    │                       │ cabeza → [P123456] → ∅    │
 │  tamanio = 0   │ ◀──────────────────── │      tamanio = 1          │
 └────────────────┘    SALIDA EXITOSA     └───────────────────────────┘
  ↺ EC-A1 … EC-A4                          ↺ EC-B5 … EC-B9
    salida fallida: nada cambia              falla o cancela: nada cambia
```

La flecha inferior es el escenario EC-B1, que lleva la lista de un elemento a vacía. EC-B11 encadena los dos estados: una segunda salida del mismo vehículo cae en la sección A.

**Alcance.** Se prueban solo los estados «vacía» y «un elemento». No se incluyen listas de dos o más elementos, el tramo nocturno ni el cambio de mes (los cubre `CalculadoraParqueoTest`). Las pruebas de `ListaEnlazadaVehiculos` son de caja blanca; el resto son de caja negra sobre la interfaz o sobre `ServicioParqueo`.

**Leyenda de la matriz.** V = válido, I = inválido, NA = no aplica (convención de la Conferencia 11).

## 2. Descripción del CU-6 (reconstruida del código)

| Sección | Descripción |
| --- | --- |
| Nombre | Registrar Salida |
| Actor que inicia | Parqueador con turno abierto. El administrador no abre turno, así que solo consulta |
| Propósito | Registrar la salida de un vehículo presente, cobrar la estancia y entregar el recibo |
| Resumen | El parqueador elige la chapa de un vehículo presente; el sistema calcula el cobro, cierra el servicio, retira el vehículo de la lista de presentes y genera el recibo |
| Precondiciones | Parqueador autenticado y con turno abierto |
| Poscondiciones | El servicio queda cerrado con hora de salida, tarifa aplicada, importe y turno de cobro; el vehículo ya no está en la lista de presentes; el importe suma al turno de quien cobra; se escribe el recibo `reportes/servicios/[id].txt` |

**Curso normal de los eventos**

| Nº | Acción del actor | Respuesta del sistema |
| --- | --- | --- |
| 1 | El Parqueador pulsa «Registrar Salida» en la pantalla de vehículos presentes | Verifica que haya vehículos presentes y abre el formulario con la lista de chapas presentes |
| 2 | Selecciona la chapa del vehículo que sale y pulsa «Aceptar» | Pide confirmación: «¿Registrar la salida del vehículo \[chapa\]?» |
| 3 | Confirma con «Registrar salida» | Verifica el turno, normaliza y valida la chapa y busca el servicio activo en la lista |
| 4 | — | Calcula el cobro: horas diurnas × tarifa del vehículo + horas nocturnas × tarifa nocturna; los meses con abono no se cobran |
| 5 | — | Cierra el servicio, retira el vehículo de la lista y escribe el recibo |
| 6 | — | Muestra el resumen (servicio, tiempo en el parqueo, horas cobradas, tarifa, importe), cierra el formulario y refresca la pantalla |

**Cursos alternos**

| Línea | Condición | Resultado |
| --- | --- | --- |
| 1a | No hay vehículos presentes | Aviso «No hay vehículos en el parqueo.»; el formulario no se abre |
| 1b | Turno cerrado o administrador | El botón «Registrar Salida» está deshabilitado |
| 2a | «Aceptar» sin seleccionar chapa | Aviso «Seleccione la chapa del vehículo que sale.»; vuelve a la línea 2 |
| 2b | Pulsa «Cancelar» | Se cierra el formulario sin cambios |
| 3a | Cancela en la confirmación | Vuelve al formulario sin cambios |
| 3b | Turno cerrado o nulo (capa de servicio) | «Su turno está cerrado: no puede registrar entradas ni salidas.» |
| 3c | Chapa con formato inválido (capa de servicio) | «La chapa debe comenzar con P, B, F o W y continuar con seis números.» |
| 3d | La chapa no está en la lista | «No se encontró un vehículo presente con esa chapa.» |
| 4a | Abono vigente cubre toda la estancia | Importe $0.00; «Sin cobro: el vehículo tiene el abono vigente.» |
| 5a | No se puede escribir el recibo | La salida queda registrada; el resumen añade «No se pudo guardar el archivo del recibo.» |

Orden de las validaciones en `registrarSalida`: primero el turno (3b), después el formato de la chapa (3c) y por último la existencia en la lista (3d). Los escenarios EC-A4 y EC-B7 comprueban esta precedencia.

## 3. Condiciones de ejecución

- Base de datos PostgreSQL creada con `crear_base_datos.sql`, con las tarifas por defecto: auto $100, moto $50, nocturna $20 por hora.
- Cuenta de parqueador «Parqueador A» con turno abierto. Para EC-B4 se necesita además «Parqueador B» con su propio turno abierto.
- **Estado V0 (lista vacía):** ningún servicio con `hora_salida IS NULL`. No cargar `datos_prueba.sql`, porque deja cuatro vehículos presentes.
- **Estado V1 (un elemento):** un único servicio activo. La salida usa la hora actual del sistema, así que la entrada se ajusta con un UPDATE (técnica de `ServicioParqueoIntegracionTest`): `UPDATE servicios SET hora_entrada = LOCALTIMESTAMP - interval '3 hours 20 minutes' WHERE chapa=? AND hora_salida IS NULL`, y se reinicia la aplicación para que la lista se reconstruya.
- Para que los importes sean reproducibles, toda la estancia debe caer en horario diurno (07:00 a 20:00) y dentro del mismo mes: ejecutar entre las 12:00 y las 19:59.
- Para EC-B3 debe existir el abono del mes actual de B000002 (como en `datos_prueba.sql`).

## 4. Secciones y escenarios

| Sección | Escenario | Descripción de la funcionalidad |
| --- | --- | --- |
| A. Estructura vacía | EC-A1: Pantalla sin vehículos presentes | El botón avisa y no abre el formulario |
|  | EC-A2: Chapa válida inexistente | Se rechaza porque no hay nada que sacar |
|  | EC-A3: Chapa con formato inválido | Se rechaza por formato antes de buscar |
|  | EC-A4: Turno cerrado o nulo | Se rechaza por turno; tiene prioridad sobre los demás errores |
|  | EC-A5: Lista enlazada vacía (caja blanca) | buscar, quitar, contar y filtrar son seguros |
| B. Un solo elemento | EC-B1: Salida exitosa del único vehículo | Se cobra, se cierra el servicio y la lista queda vacía |
|  | EC-B2: Salida con chapa en minúsculas y espacios | La chapa se normaliza y la salida es exitosa |
|  | EC-B3: Salida con abono vigente | Sin cobro, la lista queda vacía |
|  | EC-B4: Cobra otro parqueador | El importe va al turno de quien cobra |
|  | EC-B5: Chapa válida distinta de la presente | Se rechaza y el vehículo permanece |
|  | EC-B6: Chapa con formato inválido | Se rechaza y el vehículo permanece |
|  | EC-B7: Turno cerrado o nulo | Se rechaza y el vehículo permanece |
|  | EC-B8: Aceptar sin seleccionar chapa | Aviso y sin cambios |
|  | EC-B9: Cancelar el formulario o la confirmación | Sin cambios |
|  | EC-B10: Falla al guardar el recibo | La salida queda registrada con aviso |
|  | EC-B11: Segunda salida consecutiva | La primera libera el servicio; la segunda cae en lista vacía |
|  | EC-B12: Un elemento en la lista (caja blanca) | agregar, buscar, contar, filtrar y quitar |

## 5. Descripción de las variables

| Nº | Nombre del campo | Clasificación | Valor nulo | Descripción |
| --- | --- | --- | --- | --- |
| 1 | Chapa | Lista desplegable (ComboBox) en la interfaz; texto en `registrarSalida(String, Turno)` | No | Chapa de un vehículo presente. Formato `^[PBFW][0-9]{6}$`; se recorta y se pasa a mayúsculas |
| 2 | Turno | Dato de sesión (`Sesion.turno()`) | No | Turno abierto del parqueador. Se considera cerrado si es `null` o si `hora_fin` no es nula |
| 3 | Confirmación | Botones «Registrar salida» / «Cancelar» | No | Confirma o cancela la operación |
| 4 | Estado de la lista | Estado del sistema | NA | V0 (tamanio 0) o V1 (tamanio 1) |
| 5 | Tipo de vehículo | Estado del sistema | NA | AUTO, MOTO o TRICICLO; el triciclo ocupa espacio de auto y paga tarifa de auto |
| 6 | Estancia | Estado del sistema | NA | Tiempo entre la entrada y ahora; se cobra por horas completas redondeadas hacia arriba |
| 7 | Abono | Estado del sistema | NA | Abono del mes de la estancia para esa chapa (sí o no) |

## 6. Matriz de casos de prueba, sección A: estructura vacía

Estado inicial común: V0, Parqueador A con turno abierto, tamanio = 0 y cabeza = null.

| ID | Escenario | Chapa | Turno | Respuesta esperada del sistema | Resultado obtenido |
| --- | --- | --- | --- | --- | --- |
| EC-A1 | Pantalla sin vehículos | NA | V (abierto) | Aviso «No hay vehículos en el parqueo.». El formulario no se abre; no hay cambios | Pendiente |
| EC-A2 | Chapa válida inexistente | P123456 (V) | V | `ExcepcionParqueo` «No se encontró un vehículo presente con esa chapa.». tamanio sigue en 0; no se crea recibo; el total del turno no cambia | Pendiente |
|  |  | p123456 (V, minúsculas) | V | Igual que la fila anterior (la chapa se normaliza antes de buscar) | Pendiente |
| EC-A3 | Formato inválido | «» (vacía) o null (I) | V | `IllegalArgumentException` «La chapa debe comenzar con P, B, F o W y continuar con seis números.». Sin cambios | Pendiente |
|  |  | P12345 (I, 5 dígitos) | V | Ídem | Pendiente |
|  |  | P1234567 (I, 7 dígitos) | V | Ídem | Pendiente |
|  |  | A123456 (I, letra no permitida) | V | Ídem | Pendiente |
| EC-A4 | Turno cerrado | P123456 (V) | I (cerrado) | `ExcepcionParqueo` «Su turno está cerrado: no puede registrar entradas ni salidas.» | Pendiente |
|  | Turno nulo (administrador) | P123456 (V) | I (null) | Ídem | Pendiente |
|  | Precedencia del turno | A123456 (I) | I (cerrado) | Se informa el turno cerrado y no el formato | Pendiente |
| EC-A5 | Lista vacía, caja blanca | P123456 | NA | `buscar` → null; `quitar` → null; `tamanio()` = 0; `cabeza()` = null; `contar(AUTO)` = 0; `masDe24Horas(ahora).tamanio()` = 0 | Pendiente |

## 7. Matriz de casos de prueba, sección B: un solo elemento

Estado inicial común: V1, Parqueador A con turno abierto, tamanio = 1 y cabeza → \[servicio\] → null. Importes con tarifas 100 / 50 / 20.

| ID | Escenario | Chapa | Turno | Datos de partida | Respuesta esperada del sistema | Resultado obtenido |
| --- | --- | --- | --- | --- | --- | --- |
| EC-B1 | Salida exitosa, auto | P123456 (V) | V | AUTO, entrada hace 3 h 20 min, sin abono | Resumen: «Tiempo en el parqueo: 3 h 20 min», «Horas cobradas: 4 diurnas y 0 nocturnas», «Tarifa por hora: $100.00», «Importe: $400.00». Después: tamanio = 0, cabeza = null; el servicio tiene hora de salida y turno de cobro; total del turno +400; recibo con «Importe: $400.00» | Pendiente |
|  | Salida exitosa, moto | B000007 (V) | V | MOTO, entrada hace 2 h 10 min, sin abono | 3 h × $50.00 = $150.00. Mismas poscondiciones | Pendiente |
|  | Salida exitosa, triciclo | F000003 (V) | V | TRICICLO, entrada hace 1 h 30 min, sin abono | 2 h × $100.00 = $200.00 (paga tarifa de auto). Mismas poscondiciones | Pendiente |
| EC-B2 | Chapa en minúsculas y espacios | "  p123456  " (V) | V | AUTO, entrada hace 3 h 20 min | Igual que EC-B1 auto; el recibo muestra «Chapa: P123456» | Pendiente |
| EC-B3 | Abono vigente | B000002 (V) | V | MOTO, entrada hace 5 h, abono del mes actual | «Horas cobradas» no aparece; muestra «Sin cobro: el vehículo tiene el abono vigente.», tarifa $50.00, importe $0.00. tamanio = 0; total del turno sin cambio | Pendiente |
| EC-B4 | Cobra otro parqueador | P123456 (V) | V (turno de B) | Entró con el turno de A; sale con el turno de B | Importe $400.00 suma al total de B; el de A no cambia; el servicio muestra a B como parqueador | Pendiente |
| EC-B5 | Chapa distinta de la presente | P654321 (V, no presente) | V | Presente: P123456 | `ExcepcionParqueo` «No se encontró un vehículo presente con esa chapa.». tamanio = 1; cabeza sigue en P123456 sin hora de salida; sin recibo | Pendiente |
| EC-B6 | Formato inválido | A123456 (I) | V | Presente: P123456 | `IllegalArgumentException` por formato. El vehículo permanece (tamanio = 1) | Pendiente |
|  |  | «» (I) | V | Ídem | Ídem | Pendiente |
| EC-B7 | Turno cerrado | P123456 (V) | I (cerrado) | Presente: P123456 | `ExcepcionParqueo` «Su turno está cerrado…». El vehículo permanece; en pantalla, «Registrar Salida» aparece deshabilitado | Pendiente |
|  | Turno nulo | P123456 (V) | I (null) | Ídem | Ídem | Pendiente |
| EC-B8 | Aceptar sin seleccionar | NA (sin selección) | V | El ComboBox ofrece solo P123456 | Aviso «Seleccione la chapa del vehículo que sale.». El formulario sigue abierto; sin cambios | Pendiente |
| EC-B9 | Cancelar el formulario | NA | V | Formulario abierto | El formulario se cierra; tamanio = 1; sin cobro | Pendiente |
|  | Cancelar la confirmación | P123456 (V) | V | Selecciona P123456, pulsa «Aceptar» y luego «Cancelar» | Vuelve al formulario; tamanio = 1; el servicio sigue sin hora de salida | Pendiente |
| EC-B10 | Falla el recibo | P123456 (V) | V | AUTO, entrada hace 3 h 20 min. Existe un archivo llamado `reportes` en la carpeta de trabajo, de modo que no se puede crear `reportes/servicios` | La salida se registra (tamanio = 0, importe $400.00). El resumen termina con «No se pudo guardar el archivo del recibo.» | Pendiente |
| EC-B11 | Segunda salida consecutiva | P123456 (V) | V | Se ejecuta EC-B1 y se repite la salida de la misma chapa | UI: aviso «No hay vehículos en el parqueo.». Servicio: `ExcepcionParqueo` «No se encontró un vehículo presente con esa chapa.». El total del turno no vuelve a sumar | Pendiente |
| EC-B12 | Un elemento, caja blanca | P123456 (AUTO, hace 25 h) | NA | `agregarPrimero` sobre lista vacía | `tamanio()` = 1; `cabeza().siguiente()` = null; `buscar("p123456")` devuelve el registro; `contar(AUTO)` = 1 y `contar(MOTO)` = 0; `masDe24Horas(ahora).tamanio()` = 1; agregar la misma chapa lanza `IllegalArgumentException`; `quitar("P123456")` devuelve el registro y deja tamanio = 0 y cabeza = null; un segundo `quitar` devuelve null | Pendiente |

## 8. Fichas de caso de prueba (formato Conferencia 10)

**Caso de uso:** Registrar Salida

**Caso de prueba:** Registrar la salida con la lista de vehículos presentes vacía (EC-A1 y EC-A2)

- **Entrada:** el Parqueador A tiene su turno abierto y quiere registrar la salida de un vehículo, pero no hay vehículos en el parqueo (ningún servicio activo). Por la interfaz pulsa «Registrar Salida»; por la capa de servicio se invoca `registrarSalida("P123456", turnoA)`.
- **Resultado:** la interfaz muestra «No hay vehículos en el parqueo.» y no abre el formulario. En la capa de servicio se lanza `ExcepcionParqueo` con «No se encontró un vehículo presente con esa chapa.». La lista sigue vacía, no se escribe ningún recibo y el total del turno no cambia.
- **Condiciones:** no se ejecutan otras salidas ni entradas durante la prueba.

**Caso de uso:** Registrar Salida

**Caso de prueba:** Registrar la salida del único vehículo presente (EC-B1)

- **Entrada:** el Parqueador A tiene su turno abierto. En el parqueo solo está el auto P123456, que entró hace 3 h 20 min y no tiene abono. El Parqueador selecciona P123456 y confirma la salida.
- **Resultado:** se informa «Importe: $400.00» (4 horas diurnas a $100.00). El servicio queda cerrado y asignado al turno de A, que suma $400.00. La lista de presentes queda vacía (tamanio = 0 y cabeza = null) y se escribe `reportes/servicios/[id].txt`.
- **Condiciones:** salida entre las 12:00 y las 19:59 para que toda la estancia sea diurna; tarifas 100 / 50 / 20.

## 9. Procedimientos de prueba (Conferencia 10)

Los valores entre corchetes cambian según la fila de la matriz.

**Procedimiento EC-A1: lista vacía desde la pantalla**

| Nº | Acción del actor | Respuesta del sistema |
| --- | --- | --- |
| 1 | El Parqueador \[A\] inicia sesión | Abre el turno y muestra la pantalla de vehículos presentes sin filas |
| 2 | Pulsa «Registrar Salida» | Verifica que `tamanio()` es 0 y muestra «No hay vehículos en el parqueo.» |
| 3 | Acepta el aviso | Cierra el aviso; no se abrió formulario y no hubo cambios |

Curso alterno, línea 1: si el turno está cerrado, el botón está deshabilitado y no se puede ejecutar la línea 2 (EC-A4 y EC-B7 en la interfaz).

**Procedimiento EC-B1: salida del único vehículo**

| Nº | Acción del actor | Respuesta del sistema |
| --- | --- | --- |
| 1 | El Parqueador \[A\] pulsa «Registrar Salida» | Verifica que hay vehículos y abre el formulario; el ComboBox contiene solo \[P123456\] |
| 2 | Selecciona \[P123456\] y pulsa «Aceptar» | Pide confirmación: «¿Registrar la salida del vehículo \[P123456\]?» |
| 3 | Pulsa «Registrar salida» | Valida el turno y la chapa, encuentra el servicio en la cabeza de la lista y calcula \[4\] horas diurnas × \[$100.00\] |
| 4 | — | Cierra el servicio, quita el nodo (la cabeza pasa a ser null) y escribe el recibo |
| 5 | Lee el resumen y lo acepta | Muestra «Servicio \[id\] registrado», «Tiempo en el parqueo: \[3 h 20 min\]», «Horas cobradas: \[4\] diurnas y \[0\] nocturnas», «Tarifa por hora: \[$100.00\]» e «Importe: \[$400.00\]»; refresca la tabla, que queda vacía |

Verificación posterior: en la base de datos, `servicios.hora_salida` no es nula, `importe` = \[400.00\] y `turno_id` es el del turno de \[A\]; `turnos.total` aumentó en \[400.00\]; existe el archivo del recibo.

## 10. Trazabilidad con JUnit

| Escenarios | Prueba JUnit existente | Estado |
| --- | --- | --- |
| EC-A5, EC-B12 | `ListaEnlazadaVehiculosTest.lasOperacionesEnListaVaciaSonSeguras` y `unElementoSePuedeBuscarContarQuitarYFiltrar` | Cubiertos. Faltan el duplicado con un elemento, `contar(MOTO)` = 0 y un segundo `quitar` que devuelva null |
| EC-A4, EC-B7 | `ServicioParqueoIntegracionTest.unTurnoCerradoNoPermiteRegistrarEntradasNiSalidas` | Cubierto con turno cerrado (necesita `PARKING_DB_URL`). Falta turno nulo y la precedencia |
| EC-B1, EC-B4 | `ServicioParqueoIntegracionTest.elImporteVaAlTurnoDeQuienCobraYNoDeQuienRecibioElVehiculo` | Parcial: comprueba importe mayor que 0 y turno, no el valor exacto ni que la lista quede vacía |
| EC-B1, EC-B3 (cálculo) | `CalculadoraParqueoTest` (moto, triciclo, abono y horas completas) | Cubre el cálculo con tarifas 10 / 5 / 3, no el CU completo |
| EC-A2, EC-A3, EC-B2, EC-B5, EC-B6, EC-B11 | Ninguna | Sin cubrir |
| EC-A1, EC-B8, EC-B9, EC-B10 | Ninguna | Manuales: dependen de la interfaz JavaFX y del sistema de archivos |

**Pruebas JUnit sugeridas** (nombres en el estilo del proyecto):

| Clase | Método | Escenario |
| --- | --- | --- |
| `ValidadoresTest` (sin BD) | `rechazaChapasInvalidasEnLaSalida` y `normalizaChapaConEspaciosYMinusculas` | EC-A3, EC-B2, EC-B6 |
| `ServicioParqueoIntegracionTest` | `registrarSalidaConListaVaciaLanzaExcepcionParqueo` | EC-A2 |
| `ServicioParqueoIntegracionTest` | `turnoNuloSeTrataComoTurnoCerradoYTienePrioridadSobreLaChapa` | EC-A4, EC-B7 |
| `ServicioParqueoIntegracionTest` | `salidaDelUnicoVehiculoDejaLaListaVaciaYCobraElImporteExacto` | EC-B1 |
| `ServicioParqueoIntegracionTest` | `salidaDeChapaDistintaDejaElVehiculoPresente` | EC-B5 |
| `ServicioParqueoIntegracionTest` | `unaSegundaSalidaLanzaExcepcionYNoDuplicaElImporte` | EC-B11 |

## 11. Registro de defectos

| ID | Descripción | Escenario | Clasificación | Estado |
| --- | --- | --- | --- | --- |
| O-1 | `ControladorDialogoSalida.describir` muestra «Sin cobro: el vehículo tiene el abono vigente.» siempre que `totalHoras()` es 0. Como `CalculadoraParqueo` trunca a segundos enteros, una estancia menor de 1 segundo sin abono también da 0 horas, $0.00 y ese mensaje. Detectado por lectura del código, aún no reproducido | EC-B1 con entrada y salida casi simultáneas | Baja | Por confirmar |
|  |  |  |  |  |
