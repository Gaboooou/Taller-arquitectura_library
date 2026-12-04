# Reglas del Agente y Contexto del Refactor (`agent-rules.md`)

> **Propósito:** Este archivo almacena las reglas operativas obligatorias para el asistente (Antigravity) y el plan maestro completo de refactorización del proyecto **Project Library** (`refactor.pdf`) para mantener el contexto entre sesiones y pasos.

---

## 1. Reglas Operativas del Agente

### Regla 1: Lectura Obligatoria de Contexto
- Antes de responder o avanzar en cualquier paso del proyecto, el agente **debe leer y respetar** este archivo (`docs/agent-rules.md`).
- Cualquier nueva regla indicada por el usuario en el chat debe integrarse y persistirse en esta sección.

### Regla 2: Registro Continuo y Literal de Prompts (`docs/prompts-stage-4.md`)
- En cada interacción del **Stage 4**, el agente debe registrar el prompt utilizado por el usuario dentro de `docs/prompts-stage-4.md` en orden cronológico (los prompts de etapas previas permanecen cerrados en `docs/prompts-stage-1.md`, `docs/prompts-stage-2.md` y `docs/prompts-stage-3.md`).
- Por cada entrada se debe incluir obligatoriamente (según Sección 7 y Apéndice A de `refactor.stage-4.pdf`):
  1. **Número** correlativo de la interacción.
  2. **ID exacto del modelo** utilizado (`gemini-4-neon`).
  3. **Texto exacto del prompt copiado literalmente (*verbatim*)**, sin resumir ni alterar.
  4. **Lista exacta de archivos creados o modificados** en ese paso (el log debe coincidir exactamente con el código entregado; de lo contrario se pierden los 5 puntos).

### Regla 3: Metodología de Avance Pedagógico (Modo Arquitecto e Ingeniero Senior)
Cada vez que el usuario solicite avanzar a un paso del plan, el agente debe estructurar su respuesta con:
1. **Plan de Avance del Paso**: Objetivo arquitectónico, errores del documento que corrige (`Error #19`–`#22`), archivos involucrados, adaptaciones necesarias al código actual del repositorio y dependencias.
2. **Guía "Hazlo tú mismo" con Código Explícito**:
   - **Regla explícita del usuario:** En **todos los pasos** (guiados, ejercicios, tests y documentación), entregar siempre **los bloques de código y contenido completos y explícitos** listos para implementar, acompañados de la explicación del **por qué** arquitectónico y las adaptaciones al repositorio, para que el estudiante los aplique y solicite revisión.
3. **Estrategia de Verificación, Consultas y Revisión de Errores**:
   - Comandos exactos de verificación (`./gradlew build`, `./gradlew test`, `./gradlew seedBench`, `./gradlew installDist`, `./gradlew --stop`, `jps -lv`, `ab`, `jmeter -n`) usando JDK 21+.
   - Checklist del criterio *"Done when"* de la rúbrica (Sección 7) y la *Definition of Done* (Sección 4.3).
   - Realizar consultas intermedias de diseño/decisión con el estudiante y auditar cada paso antes de pasar al siguiente.

### Regla 4: Restricciones Técnicas y Contexto del Repositorio (Stages 3 y 4)
- **Entorno Java y Rutas:** El proyecto requiere **Java 21+** (JDK disponible en `C:\Users\Gabriel Briones\.jdks\openjdk-21.0.2`), Gradle wrapper `9.7.1`, y ruta ASCII.
- **Versiones fijadas (NO alterar):** Javalin `7.2.3`, SQLite JDBC `3.53.4.0`, artefactos `io.grpc:*` en `1.85.1`, `protoc:3.25.9`, plugin protobuf `0.10.1`. En Stage 4 **no se agregan dependencias de runtime**, salvo opcionalmente `Caffeine 3.2.x` con una oración de justificación en el reporte si se elige caché.
- **Arquitectura DAO local del repositorio:** Este repositorio utiliza interfaces en `cl.ucn.disc.arqsist.library.dao.Interface.*` (`BookDao`, `MemberDao`, `LoanDao`, `ReservationDao`, `CrudDao`) e implementaciones ORMLite en `cl.ucn.disc.arqsist.library.dao.Ormlite*Dao`. `BenchmarkSeed`, los cambios de paginación/caché y los tests nuevos deben respetar esta separación interfaz/implementación.
- **Reglas estrictas de medición en Stage 4:**
  - Nunca medir sobre `./gradlew run`; usar siempre `./gradlew installDist`, detener el daemon con `./gradlew --stop` y levantar `build/install/library/bin/library.bat` con `$env:DB_URL = 'jdbc:sqlite:database-bench.db'` y heap fijo `-Xms512m -Xmx512m`.
  - Proceso de servidor fresco por cada nivel de concurrencia (`1, 10, 50, 100`), 1 warm-up de `ab` + 1 warm-up de `jmeter` descartados, seguidos de 3 corridas medidas de `jmeter` y 3 de `ab` con 0% de error.
  - Leer siempre la fila `GET /books` del dashboard JMeter (nunca la fila `Total`).
  - Implementar **exactamente una** técnica de la Sección 3 tras capturar el baseline; mejorar al menos **20%** en la métrica primaria a `c = 50` y superar el *spread* (`max - min`).
- **Fuera de alcance en Stage 4:** Rendimiento gRPC, nuevas features de navegador (salvo ajuste de paginación en `app.js`), TLS/auth, HTTP/2 o HTTP/3, CQRS, cachés externos, connection pooling, async logging, async calls, pruebas de carga distribuidas.

### Plan Paso a Paso de Stage 4: REST API Performance (Completado — 40 puntos)

> **Rama de trabajo:** `stage-4` | **Documento fuente:** `refactor.stage-4.pdf` (v1.0)

- **Paso 0: Preparación, Gobernanza y Chequeo de Entorno [COMPLETADO]**
  - Inicialización de `docs/prompts-stage-4.md`, actualización de `docs/agent-rules.md`, creación de rama `stage-4` y verificación con JDK 21.
- **Paso 1: Cambios Guiados 1 y 5 — Dataset de Benchmark, Switch `DB_URL` y Heap Fijo (3 pts) [COMPLETADO]**
  - `BenchmarkSeed.java`, `build.gradle` (con `runClient` + `seedBench` + `-Xms512m -Xmx512m`), `App.java`, `.gitignore`, `database-bench.db` y `docs/bench/book-ids.csv` (`10,001` líneas) verificados al 100%.
- **Paso 2: Cambios Guiados 2 y 3 — Plan JMeter (`docs/bench/library.jmx`) y Escalera `ab` [COMPLETADO]**
  - `docs/bench/library.jmx`, `build.gradle` (`startScripts`) y `jps -lv` (`-Xms512m -Xmx512m`) verificados. Confirmado que Javalin `7.2.3` ya comprime respuestas grandes con `gzip` por defecto (`82,888` / `83,057` bytes en baseline), descartando Error #21.
- **Paso 3: Cambio Guiado 4 (Parte A) — Protocolo de Medición Baseline (12 pts) [COMPLETADO]**
  - Cierra **Error #19**. Capturadas las 12 corridas de JMeter (`.jtl` + dashboards HTML) y 12 corridas de `ab` en `docs/bench/baseline/` con `0.00%` de error en `c = 1, 10, 50` (en `c = 50` para `GET /books`: mediana `RPS = 4.11`, `p95 = 4,202.40 ms`, `bytes = 83,057`).
- **Paso 4: Selección Justificada de Técnica (Sección 3.1) [COMPLETADO]**
  - Seleccionada **3.2 Paginación** (cierra **Error #20**). Justificación empírica: en `c = 50`, `GET /books` presenta `p95 = 4,202.40 ms` y `83,057` bytes ya comprimidos con `gzip` (descartando 3.3), mientras `GET /loans/overdue` consume `mean = 9,438.53 ms` en el ciclo secuencial de JMeter acotando la ganancia porcentual de RPS de una caché en memoria (3.4).
- **Paso 5: Implementación de la Técnica Elegida — 3.2 Paginación (12 pts) [COMPLETADO]**
  - Cierra **Error #20**. Auditados y compilados sin errores: `dao/Interface/BookDao.java`, `dao/OrmliteBookDao.java`, `service/Page.java`, `service/BookService.java`, `controller/BookController.java` y `resources/public/app.js`.
- **Paso 6: Test Automatizado Enfocado — `BookPaginationTest` (2 pts) [COMPLETADO]**
  - `BookPaginationTest.java` creado y verificado en verde junto a toda la suite previa.
- **Paso 7: Protocolo de Medición After [COMPLETADO]**
  - 12 corridas JMeter + 12 corridas `ab` en `docs/bench/after/`. En `c = 50` (`GET /books`), `p95` bajó de `4,202.40 ms` a `61.00 ms` (**`-98.55%`**, superando por amplio margen el piso de `20%` y el *spread*), `bytes` bajó de `83,057` a `463` (**`-99.44%`**), y en `ab` monorruta el RPS subió de `26.94` a `4,830.93` (`+17,832%`).
- **Paso 8: Reporte Final (`docs/benchmark-stage-4.md`), `README.md` y Auditoría Final (11 pts) [COMPLETADO]**
  - Creado `docs/benchmark-stage-4.md` (10 secciones + Apéndice, tabla de entorno, tabla comparativa, 2 gráficos `xychart-beta` y estado de Errores `#19`–`#22`), actualizado `README.md` y cerrado `docs/prompts-stage-4.md`.
