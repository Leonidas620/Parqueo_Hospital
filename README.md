# Parqueo Hospital Provincial

Aplicación de escritorio para administrar entradas y salidas, vehículos presentes, turnos, servicios, abonos, tarifas, capacidad y cuentas. Está desarrollada en Java 17+, JavaFX (vistas FXML) y PostgreSQL/JDBC. La lista enlazada de vehículos presentes está implementada con nodos propios.

## Preparación

1. Instale Java 17 o posterior y PostgreSQL.
2. Cree una base de datos llamada `parqueo_hospital` (por ejemplo, con `createdb parqueo_hospital`).
3. Base de datos **nueva**: ejecute `database/crear_base_datos.sql`. Crea el esquema, las tarifas y la capacidad iniciales y la cuenta de administrador.
4. Configure las variables `PARKING_DB_URL`, `PARKING_DB_USER` y `PARKING_DB_PASSWORD`. Si no se establecen, la aplicación usa `jdbc:postgresql://localhost:5432/parqueo_hospital`, usuario `postgres` y contraseña `postgres`.
5. Inicie la aplicación desde la raíz del proyecto con `mvnw.cmd javafx:run` en Windows o `./mvnw javafx:run` en Linux/macOS.

La cuenta inicial es **admin / 1234**; cambie la contraseña después de iniciar sesión. Las cuentas nuevas tienen la contraseña inicial `1234`. Las contraseñas nuevas se guardan usando PBKDF2-HMAC-SHA256.

Para cargar el caso de prueba de la orden, ejecute `database/datos_prueba.sql` después de crear el esquema: deja cuatro vehículos presentes con P123456 en la tercera posición de la lista, un servicio cerrado de 09:40 a 12:05 (3 horas cobradas) y un abono. Las consultas de reportes están en `database/consultas_reportes.sql`.

Las tarifas se guardan en la base de datos y se exportan a `tarifas/tarifas.txt`; las salidas y los cuadres diarios se generan en `reportes/servicios/` y `reportes/cuadres_dias/`.

## Reglas principales

- **Cobro:** `horas completas diurnas × tarifa del vehículo + horas completas nocturnas × tarifa nocturna` (la nocturna es por hora, de 8:00 p.m. a 7:00 a.m.). Los triciclos pagan como autos.
- **Turnos:** el importe de un servicio se suma al turno de **quien registra la salida** (quien cobra). Al cuadrar, el total del turno es la suma de los servicios cobrados en él.
- **Sesión:** el parqueador solo puede cerrar sesión cuadrando su turno; después puede quedarse en modo consulta (solo vehículos con más de 24 h). El administrador recibe una advertencia si cierra sesión sin cuadrar el día.
- **Cuadre del día:** suma los totales de los turnos **cerrados** de hoy; los turnos que sigan abiertos se listan como "En curso" y no se incluyen.
- **Capacidad:** configurable por el administrador (autos y triciclos comparten espacios). No puede bajarse por debajo de los vehículos que ya están dentro.
- **Vehículos:** si un vehículo vuelve con datos nuevos, el registro global se actualiza. Cualquier chapa válida puede abonarse sin haber entrado antes.
- **Cuentas:** el administrador puede eliminar cuentas de administradores y de parqueadores, salvo la suya (no aparece en la tabla). Una cuenta con turnos registrados no puede eliminarse.

## Estructura del código

```
com.example.parqueo_hospital
├── model        entidades y reglas de cobro
├── structures   lista enlazada y cola ordenada propias (ListaEnlazadaVehiculos, ColaParqueadores)
├── dao          acceso a datos con JDBC
├── service      ServicioParqueo (reglas de negocio)
├── util         validaciones, hash de contraseñas, archivos de reportes
└── ui           interfaz JavaFX
    ├── controller   un controlador por vista FXML
    └── component    DiagramaParqueo (dibuja la lista enlazada nodo a nodo)
src/main/resources/com/example/parqueo_hospital/ui
├── view/*.fxml  vistas (editables con Scene Builder)
└── css/app.css  estilos
```

## Pantalla «Vehículos presentes»

El botón segmentado **Ver como: Lista enlazada | Tabla** cambia la vista del área central. Las dos leen la misma lista enlazada y se refrescan juntas tras cada entrada o salida; el buscador por chapa y el botón «+24h» actúan sobre ambas.

- **Lista enlazada:** cada nodo muestra chapa, posición (`#1` = cabeza), tipo, marca, hora de entrada y tiempo estacionado; el compartimento derecho es el puntero (círculo = apunta al siguiente, barra = `null`). La búsqueda resalta en azul los nodos que coinciden y atenúa el resto.
- **Tabla:** todos los datos del vehículo, con la columna «N.º» que conserva la posición en la lista. Se ordena por cualquier columna (fecha, hora y tiempo se ordenan por su valor real) y la búsqueda filtra las filas.
- **Botón «Mostrar Vehículos +24h»:** al pulsarlo, los vehículos con 24 h o más se resaltan en naranja (nodo o fila) con la marca «+24 h», y el resumen indica cuántos son; no oculta ningún vehículo. Al pulsarlo de nuevo («Quitar Resaltado +24h») todo vuelve al aspecto normal. Si el turno ya está cuadrado, la pantalla queda en modo consulta y muestra solo los de más de 24 h, resaltados.

## Pantalla «Turnos»: mejores parqueadores del mes

El botón **Mejores Parqueadores del Mes** abre un formulario para elegir el mes y el año. Al pulsar **Aceptar** se abre una ventana con los parqueadores que cobraron servicios en ese período, ordenados de mayor a menor cantidad. El ranking se arma con `ColaParqueadores`: cada parqueador se inserta en su posición dentro de una cola enlazada propia, de modo que la cabeza siempre es quien más servicios brindó.

## Pruebas

Ejecute `mvnw.cmd test` en Windows o `./mvnw test` en Linux/macOS. Las pruebas unitarias no necesitan base de datos. Las de `ServicioParqueoIntegracionTest` solo se ejecutan si existe la variable `PARKING_DB_URL`; apúntela a una base de datos de pruebas, no a la de uso real.
