# SealDepas

App personal para leer los medidores de luz de cada departamento (foto → Gemini), leer el recibo (PDF) y calcular cuánto paga cada depa. El resto lo paga la casa de adelante.

- **App:** Kotlin + Jetpack Compose (`android-app/`, paquete `com.kev.sealdepas`)
- **Backend:** Kotlin + Ktor (`backend/`, Fase 2), desplegado en Render
- **Base de datos:** PostgreSQL en Neon
- **IA:** Gemini (solo para las fotos de los medidores)

## Documentación

- [`docs/PLAN.md`](docs/PLAN.md): plan completo, arquitectura y fases
- [`docs/STATUS.md`](docs/STATUS.md): estado actual y próximos pasos
- [`GEMINI.md`](GEMINI.md): contexto y reglas para el asistente Gemini CLI
