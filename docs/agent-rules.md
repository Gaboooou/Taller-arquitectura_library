# Reglas del Agente y Contexto del Refactor (`agent-rules.md`)

> **Propósito:** Este archivo almacena las reglas operativas obligatorias para el asistente (Antigravity) y el plan maestro completo de refactorización del proyecto **Project Library** (`refactor.pdf`) para mantener el contexto entre sesiones y pasos.

---

## 1. Reglas Operativas del Agente

### Regla 1: Lectura Obligatoria de Contexto
- Antes de responder o avanzar en cualquier paso del proyecto, el agente **debe leer y respetar** este archivo (`docs/agent-rules.md`).
- Cualquier nueva regla indicada por el usuario en el chat debe integrarse y persistirse en esta sección.

### Regla 2: Registro Continuo y Literal de Prompts (`docs/prompts-stage-5.md`)
- En cada interacción del **Stage 5**, el agente debe registrar el prompt utilizado por el usuario dentro de `docs/prompts-stage-5.md` en orden cronológico (los prompts de etapas previas permanecen cerrados en `docs/prompts-stage-1.md`, `docs/prompts-stage-2.md`, `docs/prompts-stage-3.md` y `docs/prompts-stage-4.md`).
- Por cada entrada se debe incluir obligatoriamente (según Sección 6 y Apéndice A de `refactor.stage-5.pdf`):
  1. **Número** correlativo de la interacción.
  2. **ID exacto del modelo** utilizado (`gemini-4-neon`).
  3. **Texto exacto del prompt copiado literalmente (*verbatim*)**, sin resumir ni alterar.
  4. **Lista exacta de archivos creados o modificados** en ese paso (el log debe coincidir exactamente con el código entregado; de lo contrario se pierden los 5 puntos).

### Regla 3: Metodología de Avance Pedagógico (Modo Arquitecto e Ingeniero Senior)
Cada vez que el usuario solicite avanzar a un paso del plan, el agente debe estructurar su respuesta con:
1. **Plan de Avance del Paso**: Objetivo arquitectónico, errores del documento que corrige (`Error #23`–`#25`), archivos involucrados, adaptaciones necesarias al código actual del repositorio y dependencias.
2. **Guía "Hazlo tú mismo" con Código Explícito**:
   - **Regla explícita del usuario:** En **todos los pasos**, entregar siempre **los comandos exactos y los bloques de código/contenido completos y explícitos** para que el estudiante los implemente por su cuenta y solicite revisión. El agente **no crea ni modifica archivos de entrega del proyecto** salvo `docs/agent-rules.md` y `docs/prompts-stage-5.md`, **a menos que el usuario pida explícitamente crear o editar un archivo**.
   - **Idioma acordado para `docs/c4-stage-5.md`:** Inglés (alineado con el glosario C4 del PDF y `README.md`).
3. **Estrategia de Verificación, Consultas y Revisión de Errores**:
   - Comandos exactos de verificación (`./gradlew build`, `docker build`, `docker compose config`, `docker compose up -d --build`, `docker compose ps`, `docker compose run --rm member-client`, `docker compose down`, `git status`) usando JDK 21+ y Docker Compose v2.
   - Checklist del criterio *"Done when"* de la rúbrica (Sección 6) y la *Definition of Done* (Sección 4.3).
   - Realizar consultas intermedias de diseño/decisión con el estudiante y auditar cada paso antes de pasar al siguiente.

### Regla 4: Restricciones Técnicas y Contexto del Repositorio (Stages 3, 4 y 5)
- **Entorno Java y Rutas:** El proyecto requiere **Java 21+** (JDK disponible en `C:\Users\Gabriel Briones\.jdks\openjdk-21.0.2`), Gradle wrapper `9.7.1`, y Docker Desktop con WSL 2 y Compose v2 (`v2.40.3-desktop.1`).
- **Versiones fijadas (NO alterar ni agregar librerías en Stage 5):** Javalin `7.2.3`, SQLite JDBC `3.53.4.0`, artefactos `io.grpc:*` en `1.85.1`, `protoc:3.25.9`, plugin protobuf `0.10.1`.
- **Arquitectura DAO local del repositorio:** Interfaces en `cl.ucn.disc.arqsist.library.dao.Interface.*` (`BookDao`, `MemberDao`, `LoanDao`, `ReservationDao`, `CrudDao`) e implementaciones ORMLite en `cl.ucn.disc.arqsist.library.dao.Ormlite*Dao` + `BaseDao`. Los diagramas C4 Nivel 3 deben reflejar fielmente los paquetes y llamadas reales de `src/main/java` (penalización de `-1 pto` por caja o flecha sin respaldo en código).
- **Reglas estrictas de Stage 5 (`refactor.stage-5.pdf` v1.1):**
  - **Archivos permitidos (`Target`):** `Dockerfile`, `docker-compose.yaml`, `.dockerignore`, `App.java`, `MemberClientApp.java`, `README.md`, `docs/`.
  - **Parte A (`docs/c4-stage-5.md`):** Tres diagramas C4-PlantUML (`C4_Context`, `C4_Container`, `C4_Component`) sin `skin rose`, con título, leyenda (`SHOW_LEGEND()`), protocolos obligatorios en Nivel 2 y Nivel 3, entre 8 y 15 componentes en Nivel 3, y texto explicativo de **máximo 100 palabras** por diagrama respondiendo las preguntas obligatorias.
  - **Parte B1 (`App.java`, `MemberClientApp.java`):** Leer `DB_PATH` (default `database.db`, formando `"jdbc:sqlite:" + dbPath`), `GRPC_BIND_HOST` (default `127.0.0.1`) y `GRPC_TARGET_HOST` (default `127.0.0.1`) vía `System.getenv`, registrando únicamente estos valores en el log al iniciar y manteniendo intacto `./gradlew run`.
  - **Parte B2 (`Dockerfile`, `.dockerignore`):** Multi-stage (`build` con Eclipse Temurin JDK 21 Debian/Ubuntu + `runtime` con Eclipse Temurin JRE 21 Debian/Ubuntu, prohibido Alpine y `latest`), caché de dependencias antes de `COPY src`, usuario no-`root` dueño de `/data`, `ENV DB_PATH=/data/database.db`, `ENV GRPC_BIND_HOST=0.0.0.0`, `EXPOSE 7070 50051`, forma *exec* `["..."]` para recibir señales de parada, tamaño `< 400 MB`, y prohibido incluir `database.db`, `build/` o secretos.
  - **Parte B3 (`docker-compose.yaml`):** Sin `version:`, servicios `library` (`7070:7070`, `127.0.0.1:50051:50051`, volumen `library-data:/data`, `restart: unless-stopped`, healthcheck sin `curl`, `JAVA_OPTS` con límite de heap) y `member-client` (misma imagen `library:stage5`, `GRPC_TARGET_HOST=library`, `depends_on` con `service_healthy`, perfil `tools`, `restart: "no"`).
  - **Parte B4 (`README.md`):** Sección `## Docker` después de `## gRPC API` con los 7 puntos requeridos en estilo **ASD-STE100** (máximo **25 palabras por oración**).
- **Fuera de alcance en Stage 5:** C4 Nivel 4 (código) y vistas dinámicas/despliegue/landscape, división en microservicios, Kubernetes/cloud/CI-CD, registros de imágenes/firma, TLS/auth, o nuevo comportamiento REST/gRPC.

---

## 2. Historial y Plan de Etapas

### Plan Paso a Paso de Stage 4: REST API Performance (Completado — 40 puntos)

> **Rama de trabajo:** `stage-4` | **Documento fuente:** `refactor.stage-4.pdf` (v1.0) | **Estado:** Completado (`0d19140`)

- **Pasos 0 al 8 [COMPLETADOS]:** Benchmark fixture (`10,000` libros), plan JMeter y escalera `ab`, medición Baseline (cierra **Error #19**), paginación en `GET /books` + `BookPaginationTest` (cierra **Error #20**), medición After (`p95` de `4,202.40 ms` a `61.00 ms`, `-98.55%`) y reporte `docs/benchmark-stage-4.md`.

### Plan Paso a Paso de Stage 5: C4 Diagrams and Docker Deployment (En curso — 40 puntos)

> **Rama de trabajo:** `stage-5` | **Documento fuente:** `refactor.stage-5.pdf` (v1.1)

- **Paso 0: Preparación, Gobernanza, Rama `stage-5` y Chequeo de Prerrequisitos (AI Log — 5 pts) [COMPLETADO]**
  - Inicialización de `docs/prompts-stage-5.md`, actualización de `docs/agent-rules.md` y creación de rama `stage-5` verificada.
- **Paso 1: Parte A (Requests A1 y A2) — Diagramas C4 Nivel 1 (Contexto, 4 pts) y Nivel 2 (Contenedores, 4 pts) [COMPLETADO]**
  - Cierra parcialmente **Error #23**. Auditado `docs/c4-stage-5.md` con secciones A1 (`86` palabras) y A2 (`78` palabras + tabla C4 -> Compose).
- **Paso 2: Parte A (Request A3) — Diagrama C4 Nivel 3 (Componentes, 7 pts) y Auditoría C4 [COMPLETADO CON OBSERVACIÓN MENOR]**
  - Cierra completamente **Error #23**. Sección A3 (`65` palabras, 15 componentes, 26 flechas) verificada en `docs/c4-stage-5.md`; pendiente eliminar duplicación accidental de A1/A2 en líneas 78–153.
- **Paso 3: Parte B (Request B1) — Configuración desde Variables de Entorno (4 pts) [EN CURSO]**
  - Cierra **Error #25**. Refactorización de `App.java` (`DB_PATH`, `GRPC_BIND_HOST`) y `MemberClientApp.java` (`GRPC_TARGET_HOST`) con logging seguro al inicio y compatibilidad total con `./gradlew build` y `./gradlew run`.
- **Paso 4: Parte B (Request B2) — Imagen Multi-Stage (`Dockerfile`) y `.dockerignore` (7 pts)**
  - Cierra parcialmente **Error #24**. Construcción con Eclipse Temurin 21 (JDK -> JRE Debian/Ubuntu), caché de capa Gradle, usuario no-`root`, `/data`, forma *exec* y verificación de tamaño (`< 400 MB`), `id != 0` y `CACHED`.
- **Paso 5: Parte B (Request B3) — Orquestación con `docker-compose.yaml` (7 pts)**
  - Cierra **Error #24**. Configuración de servicios `library` y `member-client` (perfil `tools`), healthcheck TCP nativo en `/dev/tcp`, volumen `library-data` y loopback `127.0.0.1:50051:50051`.
- **Paso 6: Parte B (Request B4) y Verificación Final — Sección `## Docker` en `README.md` (2 pts) y 12 Casos de Aceptación**
  - Documentación ASD-STE100 (`<= 25` palabras/oración), ejecución limpia de los 12 casos de aceptación (Sección 3.6) y comandos de revisión (Sección 4.1), y cierre de `docs/prompts-stage-5.md`.
