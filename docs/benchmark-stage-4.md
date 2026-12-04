# REST API Performance Report

## 1. Objective and hypothesis

El objetivo del Stage 4 es establecer una línea base (*baseline*) de rendimiento reproducible para la API REST de **Project Library** en el puerto `7070` (**cerrando el Error #19**) e implementar **exactamente una** técnica de optimización que mejore la métrica primaria de `GET /books` en al menos un 20% bajo concurrencia 50.

Tras capturar la línea base sobre el código de Stage 3 con el dataset sintético de 17,000 registros, `GET /books` presentó una latencia mediana `p95` de **`4,202.40 ms`** a concurrencia 50, transfiriendo **`83,057 bytes`** por respuesta. Al inspeccionar el tamaño de respuesta del *baseline* se confirmó que Javalin `7.2.3` ya aplica compresión `gzip` por defecto sobre respuestas grandes (~1 MB de JSON plano comprimido a ~83 KB), por lo que **el Error #21 no existe** en esta versión y la técnica 3.3 queda descartada. Adicionalmente, en el ciclo secuencial de cuatro peticiones de JMeter, `GET /loans/overdue` consumió una media de `9,438.53 ms` por iteración debido a la carga de claves foráneas en ORMLite, acotando el ritmo global del hilo y limitando la ganancia porcentual de RPS alcanzable únicamente con caché en memoria (Sección 3.4). En consecuencia, se seleccionó **Paginación (Sección 3.2, cerrando el Error #20)**. **Hipótesis:** acotar `GET /books` a `page=1&size=20` por defecto mediante `LIMIT`/`OFFSET` en SQLite eliminará la lectura completa de la tabla y la serialización JSON de 10,000 filas, reduciendo la latencia `p95` en concurrencia 50 muy por encima del piso exigido del 20% y disminuyendo los bytes transferidos en ~99%.

## 2. Environment

Tanto el generador de carga (`JMeter` / `ab`) como el servidor Javalin se ejecutaron en la **misma máquina** sobre la interfaz *loopback* (`localhost:7070`), compitiendo por núcleos de CPU; por ello, el análisis compara mejoras relativas bajo condiciones idénticas. No se agregó ninguna dependencia de ejecución en `build.gradle`, dado que la paginación se implementó directamente con `QueryBuilder` de ORMLite (`limit`/`offset`/`countOf`) y un `record` estándar de Java.

| Item | Value |
| :--- | :--- |
| OS | Microsoft Windows 11 Pro (`10.0.26300`, amd64) |
| CPU | Intel Core i5-14400F (10 núcleos físicos / 16 hilos lógicos) |
| RAM | 15.8 GB totales |
| Java | OpenJDK 21.0.2 (64-Bit Server VM) |
| Gradle | 9.7.1 (Wrapper; daemon detenido con `./gradlew --stop` antes de medir) |
| JVM flags | `-Xms512m -Xmx512m` (verificado en caliente con `jps -lv`) |
| Javalin | 7.2.3 (Jetty 12; `gzip` activo por defecto sobre respuestas > 1,500 bytes) |
| JMeter | Apache JMeter 5.6.3 (modo CLI sin interfaz gráfica `-n`) |
| ab | ApacheBench 2.3 (incluido en Apache HTTP Server 2.4.71 Win64 VS18, con `-k` keep-alive) |
| Dataset | 10,000 books, 1,000 members, 5,000 loans (1,000 overdue), 1,000 reservations |
| Port | 7070 |

## 3. Dataset

La clase `BenchmarkSeed` (tarea `./gradlew seedBench`) genera `database-bench.db` envolviendo las 17,000 inserciones en una única transacción de SQLite (~1 segundo de ejecución) y escribe `docs/bench/book-ids.csv` (1 cabecera + 10,000 IDs) para que cada hilo de JMeter consulte distintos libros en `GET /books/{id}`. Se reutilizó exactamente el **mismo archivo `database-bench.db`** entre las sesiones *Baseline* y *After* sin volver a poblarlo, manteniendo idéntico el conteo de filas y fechas. La base de datos de demostración (`database.db`) permaneció intacta gracias al selector por variable de entorno `DB_URL`.

## 4. Method

Tanto para el **Baseline** (código de Stage 3) como para el **After** (código con Paginación), cada nivel de concurrencia (`1`, `10`, `50` y `100`) siguió estrictamente el protocolo de medición:
1. Detener cualquier instancia previa del servidor y apagar el daemon de Gradle (`./gradlew --stop`).
2. Iniciar un proceso JVM fresco desde la distribución empaquetada (`build\install\library\bin\library.bat`) apuntando a `jdbc:sqlite:database-bench.db` con heap fijo `-Xms512m -Xmx512m`.
3. Ejecutar y descartar un calentamiento (*warm-up*) con `ab` (`-n 500 -c 10 -k`) y uno con `JMeter` (`15s`) para absorber la compilación JIT y el arranque en frío de caché de sistema operativo.
4. Sobre ese mismo proceso servidor, ejecutar **tres** corridas medidas de 60 segundos con JMeter CLI (`ramp=0`, bucle infinito, cabecera `Accept-Encoding: gzip`) y **tres** corridas de 2,000 peticiones con `ab -k`, corriendo una sola herramienta a la vez.
5. Detener el servidor antes de pasar al siguiente nivel de concurrencia.
6. Extraer las métricas exclusivamente desde la fila **`GET /books`** del dashboard de JMeter (nunca de la fila `Total`) y reportar la **mediana** junto con el rango `[mín – máx]`.

## 5. Baseline results

### JMeter Baseline — `GET /books` (Mediana `[mín – máx]` de 3 corridas)

| Concurrency | RPS (Mediana `[mín – máx]`) | Mean (ms) | p50 (ms) | p95 (ms, Mediana `[mín – máx]`) | p99 (ms) | Bytes | Error rate |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **1** | **8.61** `[4.36 – 10.01]` | 27.97 | 25.00 | **59.00** `[31.00 – 74.90]` | 76.68 | 83,057 | 0.00% |
| **10** | **3.56** `[3.50 – 3.66]` | 481.42 | 447.00 | **730.20** `[593.60 – 911.50]` | 1,101.38 | 83,057 | 0.00% |
| **50** | **4.11** `[3.49 – 4.14]` | 2,788.89 | 2,761.00 | **4,202.40** `[3,620.95 – 4,816.00]` | 4,819.04 | 83,057 | 0.00% |
| **100** | **3.53** `[3.47 – 3.93]` | 4,421.40 | 4,620.00 | **7,960.80** `[7,478.50 – 8,238.35]` | 9,909.32 | 83,057 | 16.33%* |

*\*En `c = 100` con `ramp = 0`, los 100 hilos abren conexiones TCP simultáneamente en el milisegundo 0, saturando momentáneamente la cola `accept` de Windows/Jetty (`HttpHostConnectException: Connection refused` solo en la ráfaga inicial; `0.00%` de errores durante el resto de los 60s).*

**Verificación mediante la Ley de Little (`ab` monorruta `GET /books` en `c = 50`):** throughput mediano `26.94 RPS` × latencia media `1.856 s` = **`50.00` peticiones concurrentes**, coincidiendo exactamente con `c = 50`. *(En JMeter cada hilo ejecuta 4 endpoints secuenciales sin think time: en `c = 50` corrida 2, la suma `Σ(RPS_i × mean_i)` de las cuatro rutas da `4.11×3.073 + 4.40×0.0016 + 4.38×0.210 + 3.99×9.439 ≈ 51.2 ≈ 50` hilos).*

## 6. Technique and configuration

**Técnica seleccionada:** **3.2 Paginación** sobre `GET /books` (cierra el **Error #20: Unbounded result set**).
- **Contrato y configuración:** `GET /books?page=1&size=20` por defecto (`page >= 1`, `1 <= size <= 100`; entradas fuera de rango o no numéricas lanzan `IllegalArgumentException` / `NumberFormatException`, mapeadas a `HTTP 400`).
- **Capas intervenidas:** interfaz `BookDao` y clase `OrmliteBookDao` (`listPage(offset, limit)` ordenado por `id ASC` + `count()`), record `Page<T>` (`items`, `page`, `size`, `total`), `BookService.listPage(page, size)` (validación + cálculo de offset en 64 bits `(long) (page - 1) * size`), `BookController` (helper `intParam`) y `app.js` (`GET /books?page=1&size=100` + `stat-books` enlazado a `page.total`).
- **Estado del catálogo de errores arquitectónicos (Stage 4):**
  - **Error #19 (`No performance baseline`):** **CERRADO** (Cambios Guiados 1–5).
  - **Error #20 (`Unbounded result set`):** **CERRADO** (Sección 3.2 + `BookPaginationTest`).
  - **Error #21 (`No response compression`):** **ABIERTO / No aplicable en Javalin 7.2.3** (el servidor base ya comprime respuestas superiores al umbral `minSizeForCompression` de 1,500 bytes).
  - **Error #22 (`No read cache`):** **ABIERTO** (pendiente para una etapa futura, según exige la Sección 6.1).

## 7. After results

### JMeter After — `GET /books` (Mediana `[mín – máx]` de 3 corridas)

| Concurrency | RPS (Mediana `[mín – máx]`) | Mean (ms) | p50 (ms) | p95 (ms, Mediana `[mín – máx]`) | p99 (ms) | Bytes | Error rate |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **1** | **14.88** `[14.87 – 14.99]` | 0.63 | 1.00 | **1.00** `[1.00 – 1.00]` | 2.00 | 463 | 0.00% |
| **10** | **5.34** `[5.27 – 5.35]` | 3.19 | 2.00 | **5.20** `[5.00 – 6.05]` | 27.00 | 463 | 0.00% |
| **50** | **5.27** `[5.15 – 5.28]` | 20.77 | 13.50 | **61.00** `[41.00 – 67.00]` | 67.00 | 463 | 0.00% |
| **100** | **5.15** `[5.12 – 5.28]` | 43.96 | 29.00 | **105.60** `[93.00 – 118.00]` | 108.00 | 463 | 15.24%* |

*Nota: Con 463 bytes (JSON de 20 libros + cabeceras HTTP), la respuesta queda bajo el umbral de 1,500 bytes de Javalin, ahorrando sobrecarga de CPU en compresión `gzip` y reduciendo aun así los bytes en red en un 99.44%.*

## 8. Comparison

### Tabla Comparativa Oficial — JMeter `GET /books` (Medianas)

| Concurrency | Baseline RPS | After RPS | Baseline p95 (ms) | After p95 (ms) | Baseline bytes | After bytes |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **1** | 8.61 | 14.88 | 59.00 | 1.00 | 83,057 | 463 |
| **10** | 3.56 | 5.34 | 730.20 | 5.20 | 83,057 | 463 |
| **50** | 4.11 | 5.27 | 4,202.40 | 61.00 | 83,057 | 463 |
| **100** | 3.53 | 5.15 | 7,960.80 | 105.60 | 83,057 | 463 |

### Evaluación de la Métrica Primaria en Concurrencia 50
- **Métrica primaria (latencia `p95` de `GET /books` en `c = 50`):** Disminuyó de **`4,202.40 ms`** a **`61.00 ms`**, logrando una reducción absoluta de **`4,141.40 ms`** (**`-98.55%`**), superando ampliamente tanto el piso exigido del 20% como la dispersión (*spread*) de las tres corridas del *baseline* (`4,816.00 - 3,620.95 = 1,195.05 ms`) y del *after* (`67.00 - 41.00 = 26.00 ms`).
- **Métrica secundaria (Bytes de respuesta):** Cayó de **`83,057 bytes`** a **`463 bytes`** (**`-99.44%`**; en cuerpo puro de `ab`: de `82,888` a `330 bytes`, **`-99.60%`**).
- **Throughput (`RPS` en `c = 50`):** Aumentó **`+28.22%`** en el plan multi-endpoint de JMeter (`4.11` → `5.27 RPS`, acotado por los ~9.4s de `GET /loans/overdue` en el mismo bucle) y **`+17,832%`** al medir la ruta aislada con `ab` (`26.94` → `4,830.93 RPS`, reduciendo el `p95` de `ab` de `2,395 ms` a `21 ms`).

### Gráfico 1: Throughput vs. Concurrencia (`GET /books` Mediana RPS — JMeter)

```mermaid
xychart-beta
    title "GET /books Throughput vs Concurrencia (JMeter Mediana RPS)"
    x-axis "Concurrencia (hilos)" ["1", "10", "50", "100"]
    y-axis "Throughput (req/s)" 0 --> 16
    bar [8.61, 3.56, 4.11, 3.53]
    bar [14.88, 5.34, 5.27, 5.15]
```
*(Primera barra de cada par: Baseline | Segunda barra de cada par: After Paginación)*

### Gráfico 2: Latencia p95 vs. Concurrencia (`GET /books` Mediana ms — JMeter)

```mermaid
xychart-beta
    title "GET /books Latencia p95 vs Concurrencia (JMeter Mediana ms)"
    x-axis "Concurrencia (hilos)" ["1", "10", "50", "100"]
    y-axis "Latencia p95 (ms)" 0 --> 8500
    bar [59.00, 730.20, 4202.40, 7960.80]
    bar [1.00, 5.20, 61.00, 105.60]
```
*(Primera barra de cada par: Baseline | Segunda barra de cada par: After Paginación)*

## 9. Threats to validity

1. **Competencia por CPU y memoria en una sola máquina:** Tanto JMeter/`ab` como el servidor Javalin compartieron el mismo procesador de 10 núcleos y el enlace *loopback*. Se mitigó cerrando aplicaciones secundarias, deteniendo el daemon de Gradle, ejecutando `jmeter -n` sin GUI y evaluando variaciones relativas.
2. **Caché de archivos del sistema operativo sobre SQLite:** El archivo `database-bench.db` cabe íntegramente en la caché de RAM de Windows, por lo que tras el *warm-up* el costo de disco físico es casi nulo; en discos de red el costo de I/O sería mayor.
3. **Ráfaga inicial de conexiones TCP con `ramp = 0` en `c = 100`:** Iniciar 100 hilos en `t = 0` provoca `Connection refused` en ~11–20% de la primera ráfaga de `GET /books` tanto en *baseline* como en *after*, mientras que `c = 1, 10, 50` mantuvieron estrictamente `0.00%` de error en todas las corridas.
4. **Acoplamiento secuencial del bucle en JMeter:** Como cada hilo recorre las cuatro rutas en serie, `GET /loans/overdue` domina el tiempo de ciclo desde `c = 10` y limita el RPS global reportado por JMeter; la escalera complementaria con `ab` aísla `GET /books` confirmando su capacidad real (`4,830.93 RPS` a `c = 50`).

## 10. Conclusion

La incorporación de paginación SQL (`LIMIT`/`OFFSET` + `COUNT(*)`) en `GET /books` cerró exitosamente el **Error #20** sobre la base de medición reproducible (**Error #19**). En el nivel evaluado de 50 usuarios concurrentes, la latencia `p95` de `GET /books` se redujo en un **98.55%** (`4,202.40 ms` → `61.00 ms`) y el tamaño de respuesta cayó un **99.44%** (`83,057` → `463 bytes`), manteniendo en verde toda la suite previa de pruebas, `BookPaginationTest` y la interfaz web.

## Appendix: raw evidence

- **Plan JMeter y CSV de IDs:** `docs/bench/library.jmx`, `docs/bench/book-ids.csv`.
- **Evidencia cruda Baseline (`c = 1, 10, 50, 100`, 3 corridas por nivel):**
  - Registros JTL: `docs/bench/baseline/results-c{1,10,50,100}-run{1..3}.jtl`
  - Dashboards HTML: `docs/bench/baseline/report-c{1,10,50,100}-run{1..3}/index.html`
  - Salidas de Apache Bench (`-k` activo): `docs/bench/baseline/ab-books-c{1,10,50,100}-run{1..3}.txt`
- **Evidencia cruda After (`c = 1, 10, 50, 100`, 3 corridas por nivel):**
  - Registros JTL: `docs/bench/after/results-c{1,10,50,100}-run{1..3}.jtl`
  - Dashboards HTML: `docs/bench/after/report-c{1,10,50,100}-run{1..3}/index.html`
  - Salidas de Apache Bench (`-k` activo): `docs/bench/after/ab-books-c{1,10,50,100}-run{1..3}.txt`

### Resumen Complementario de Medianas en Apache Bench (`ab -k`, `GET /books`)

| Concurrency | Baseline RPS | After RPS | Baseline p95 (ms) | After p95 (ms) | Baseline body (bytes) | After body (bytes) |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **1** | 26.07 | 2,820.89 | 48 | 1 | 82,888 | 330 |
| **10** | 23.43 | 5,540.23 | 591 | 4 | 82,888 | 330 |
| **50** | 26.94 | 4,830.93 | 2,395 | 21 | 82,888 | 330 |
| **100** | 19.04 | 5,115.08 | 7,167 | 45 | 82,888 | 330 |
