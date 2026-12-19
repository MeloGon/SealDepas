# Contexto del proyecto para Gemini

## Qué es

**SealDepas**: app Android personal para calcular cuánto paga de luz cada departamento de una casa.
Se toma foto al medidor LCD de cada depa (Gemini lee el número), se lee el recibo en PDF (PDFBox),
y la app reparte el total del recibo de forma proporcional a los kWh. Lo que sobra lo paga la casa de adelante.

- **Plan completo (fuente de verdad):** `docs/PLAN.md`
- **Estado actual y próximos pasos:** `docs/STATUS.md`. **Léelo al iniciar cada sesión.**

## Sobre el desarrollador

- 6 años de experiencia en **Flutter/Dart**. Está **aprendiendo Kotlin, Compose y backend**.
- No conoce JS/TS ni HTML/CSS.
- Al explicar código nuevo, da la **equivalencia en Flutter** cuando ayude (ver PLAN §16).
- Explica el porqué de las decisiones; no solo entregues código.
- Responde en **español**.

## Stack

- **App:** Kotlin, Jetpack Compose (Material 3), ViewModel + StateFlow, Navigation Compose, Room, kotlinx.serialization, CameraX (Fase 4).
- **Backend (Fase 2, carpeta `backend/`, proyecto Gradle independiente):** Kotlin + Ktor, Exposed, Flyway, HikariCP, PostgreSQL en Neon, Apache PDFBox, Gemini REST API. Desplegado en Render con Docker.
- **Estructura (monorepo):**
  - `android-app/`: proyecto Android (módulo `:app`, paquete `com.kev.sealdepas`, minSdk 26). Los comandos Gradle de la app se corren **dentro de `android-app/`** (`./gradlew test`, `./gradlew assembleDebug`).
  - `backend/`: proyecto Ktor independiente (Fase 2), con su propio Gradle.
  - `docs/`: `PLAN.md` y `STATUS.md`.
  - No mezclar los dos proyectos Gradle ni incluir `backend/` en el `settings.gradle.kts` de Android.

## Reglas del proyecto (obligatorias)

1. **Dinero y lecturas: siempre `BigDecimal`** en Kotlin y `NUMERIC` en SQL. Nunca `Double` ni `Float`.
   - Pagos redondeados a 2 decimales con `RoundingMode.HALF_UP`.
   - Pago de la casa de adelante = total − suma de los pagos de los depas (absorbe los céntimos).
2. **La lógica de cálculo vive en `domain/`**, en Kotlin puro (sin Android), y **siempre con tests unitarios**.
3. **Nunca** poner API keys, connection strings ni tokens en el código ni en Git. Usar variables de entorno o `local.properties`. La API key de Gemini **solo vive en el backend**, nunca en la app.
4. Los endpoints `/extraer/*` **solo proponen valores**; el usuario siempre confirma antes de guardar.
5. Las fotos y los PDFs **no se guardan**; solo los números.
6. Usar `libs.versions.toml` para todas las dependencias, con versiones estables.
7. Arquitectura en la app: **MVVM + UDF (`StateFlow`)** con **Hilt** (DI) y capas `ui/` (pantallas + ViewModels), `domain/` (modelos + cálculo + interfaces de repositorio), `data/` (Room, red, implementaciones de repositorios) y `di/` (módulos Hilt).
8. Antes de cambios grandes, proponer el plan y esperar el visto bueno.
9. **Idioma y comentarios de aprendizaje:**
   - **Código en inglés:** nombres de archivos, clases, enums, variables, funciones, tablas y columnas SQL.
   - **Textos de UI para el usuario final en español** (alertas visibles, etiquetas, resumen de WhatsApp).
   - **Comentarios educativos en español** en cada archivo de código explicando para qué sirve ese archivo, cómo encaja en la arquitectura y su equivalencia en Flutter cuando ayude; además, comentarios concisos en los métodos/funciones con lógica de negocio o patrones clave de Kotlin/Android/Compose (sin comentar lo obvio).
   - **Commits en español**, agrupados por funcionalidad.

## Reglas de negocio clave (resumen de PLAN §6)

- `consumo = lectura_actual − lectura_anterior` (o la lectura inicial del depa si no hay periodo anterior).
- `pago_depa = total_recibo × consumo / kwh_recibo`.
- Alertas: lectura menor que la anterior; suma de consumos mayor que los kWh del recibo; serie leída distinta de la del depa; confianza de Gemini media o baja; consumo mayor al doble del promedio.

## Al terminar cada sesión

Actualiza `docs/STATUS.md`: fecha, casillas marcadas, próximos pasos y decisiones nuevas en la bitácora.
