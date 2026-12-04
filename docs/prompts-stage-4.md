# AI Prompt Log - Stage 4: REST API Performance

> **Proyecto:** Project Library (`stage-4`)
> **Propósito:** Registro cronológico y literal (*verbatim*) de todos los prompts utilizados durante el Stage 4, junto con el ID exacto del modelo y los archivos modificados (según Sección 7 y Apéndice A de `refactor.stage-4.pdf`).

| Number | Model | Exact prompt text | Changed files |
|--------|-------|-------------------|---------------|
| 1 | `gemini-4-neon` | @`C:/Users/Gabriel Briones/Desktop/Universidad 4Anio/Segundo Semestre/arquitectura de sistema/refactor.stage-4.pdf`<br>Contexto: Taller stage 4 de library, el cual se le añadio anteriormente sqrs, ahora avanzamos al siguiente, y hay que refactorizarlo.<br>Rol: Ingeniero de software senior<br>Instruccion: realiza un plan para llevar a cabo la refactorización requerida y que vayamos paso por paso, ademas de realizar una revisión por si acaso en cada paso, y consultas entre medio, quiero tratar de hacerlo yo,p ero que me des los pasos para realizarlos y yo poder rexperimentar. | `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 2 | `gemini-4-neon` | Pasemos al paso 2 | `src/main/java/cl/ucn/disc/arqsist/library/bench/BenchmarkSeed.java`, `build.gradle`, `src/main/java/cl/ucn/disc/arqsist/library/App.java`, `.gitignore`, `docs/bench/book-ids.csv`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 3 | `gemini-4-neon` | agrega ab y jmeter, estos son los url C:\Users\Gabriel Briones\Desktop\Universidad 4Anio\Segundo Semestre\arquitectura de sistema\Taller\apache-jmeter-5.6.3<br>C:\Users\Gabriel Briones\Desktop\Universidad 4Anio\Segundo Semestre\arquitectura de sistema\Taller\httpd-2.4.71-261112-Win64-VS18 | `build.gradle`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 4 | `gemini-4-neon` | no funciono | `docs/prompts-stage-4.md` |
| 5 | `gemini-4-neon` | Al hacer el primero me sale esto<br>The input line is too long.<br>The syntax of the command is incorrect. | `docs/prompts-stage-4.md` |
| 6 | `gemini-4-neon` | revisalo y pasemos al paso 3 | `build.gradle`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 7 | `gemini-4-neon` | Revisemos los resultados y pasemos al paso 4 | `docs/bench/library.jmx`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 8 | `gemini-4-neon` | Listo | `.gitignore`, `docs/agent-rules.md`, `docs/prompts-stage-4.md`, `docs/bench/baseline/` (24 archivos `.jtl`/`.txt` y 12 carpetas `report-*`) |
| 9 | `gemini-4-neon` | dame las partes del codigo | `docs/prompts-stage-4.md` |
| 10 | `gemini-4-neon` | pasemos al paso 6 | `src/main/java/cl/ucn/disc/arqsist/library/dao/Interface/BookDao.java`, `src/main/java/cl/ucn/disc/arqsist/library/dao/OrmliteBookDao.java`, `src/main/java/cl/ucn/disc/arqsist/library/service/Page.java`, `src/main/java/cl/ucn/disc/arqsist/library/service/BookService.java`, `src/main/java/cl/ucn/disc/arqsist/library/controller/BookController.java`, `src/main/resources/public/app.js`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 11 | `gemini-4-neon` | puedes pasarme el codigo, agregalo com oregla desde ahora porfavor | `docs/prompts-stage-4.md` |
| 12 | `gemini-4-neon` | El test paso en verde, podemos pasar al paso 7 | `src/test/java/cl/ucn/disc/arqsist/library/BookPaginationTest.java`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 13 | `gemini-4-neon` | Termino la revisión puedes revisarlo y pasar al siguiente paso | `docs/agent-rules.md`, `docs/prompts-stage-4.md`, `docs/bench/after/` (24 archivos `.jtl`/`.txt` y 12 carpetas `report-*`) |
| 14 | `gemini-4-neon` | Puedes crear los archivos necesarios de este paso | `.gitignore`, `README.md`, `docs/benchmark-stage-4.md`, `docs/agent-rules.md`, `docs/prompts-stage-4.md` |
| 15 | `gemini-4-neon` | el benchmark puede ser en español | `docs/benchmark-stage-4.md`, `docs/prompts-stage-4.md` |
