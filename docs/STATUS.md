# SealDepas — Estado del proyecto

> **Cómo usar este archivo:** al terminar cada sesión de trabajo, actualiza "Última actualización",
> marca lo terminado, mueve lo siguiente a "Próximos pasos" y anota cualquier decisión nueva en la bitácora.
> El plan completo está en [`PLAN.md`](PLAN.md). Este archivo dice **dónde estamos**.

**Última actualización:** 18/12/2026
**Fase actual:** Fase 1, MVP local (en progreso)
**Siguiente fase:** Fase 2, Backend + nube

---

## Resumen rápido

| Área | Estado |
|---|---|
| Plan y arquitectura | ✅ Definidos (`docs/PLAN.md`) |
| Lectura de medidores con Gemini | ✅ Validada en AI Studio: 4/4 correctas |
| Proyecto Android | ✅ Creado (`com.kev.sealdepas`, en `android-app/`) |
| Estructura monorepo | ✅ `android-app/` + `backend/` (vacío hasta la Fase 2) + `.gitignore` global |
| Repositorio Git / GitHub | ✅ `git init` + primer commit + remoto `MeloGon/SealDepas` |
| App (Fase 1) | ✅ MVP local completo y probado en celular (23 tests en verde; falta solo APK release firmado) |
| Backend (Fase 2) | ⬜ No iniciado |
| Cuentas: AI Studio | ✅ Usada (API key: pendiente de confirmar si ya se creó) |
| Cuentas: GitHub | ✅ Creada (`MeloGon/SealDepas`) |
| Cuentas: Neon / Render | ⬜ Pendiente (Fase 2) |

---

## Datos técnicos del proyecto Android (tal como se creó)

| Dato | Valor |
|---|---|
| Ubicación | `~/Documents/projects/luz-depas/android-app/` (abrir esta carpeta en Android Studio) |
| Módulo | `:app` |
| `namespace` / `applicationId` | `com.kev.sealdepas` |
| `rootProject.name` | `SealDepas` |
| `app_name` (strings.xml) | `SealDepas` |
| minSdk / targetSdk / compileSdk | 26 / 37 / 37.2 |
| AGP / Kotlin / Gradle | 9.5.3 / 2.5.0 / 9.6.0 |
| Java target | 11 |
| Archivos de código | `MainActivity.kt`, `ui/theme/*` (plantilla) |

---

## Fase 0: Preparación

- [x] Plan del proyecto (`docs/PLAN.md`)
- [x] Validar la lectura de medidores LCD con Gemini (ver PLAN §9.2)
- [x] Crear el proyecto Android (Empty Activity, Compose)
- [x] Correr la app en el celular (confirmar)
- [x] `git init` + primer commit + repo **privado** en GitHub
- [x] Separar en monorepo: `android-app/` y `backend/`
- [x] `.gitignore` global con secretos, `.DS_Store` y fotos de prueba
- [x] Reabrir el proyecto en Android Studio desde `android-app/` y hacer Gradle Sync
- [x] Decidir el nombre visible: cambiar `app_name` a `SealDepas` (y `rootProject.name` si quieres)
- [x] Actualizar las librerías de la plantilla a sus últimas versiones estables (`core-ktx`, `lifecycle`, `activity-compose`, `compose-bom`, `kotlin`)
- [ ] Crear la API key de Gemini y guardarla en el gestor de contraseñas
- [ ] Kotlin Koans (básico)
- [ ] Android Basics with Compose (unidades 1–3)

## Fase 1: MVP local

- [x] `domain/BillingCalculator.kt` + tests unitarios (PLAN §6)
- [x] Room: entidades `Apartment`, `BillingPeriod`, `MeterReading` (PLAN §7) + DAOs + repositorios + Hilt DI
- [x] Navegación tipada (`Navigation Compose` + `@Serializable`) + tema Material 3 propio
- [x] Pantalla Departamentos (nombre, número de medidor, lectura inicial, orden, activo/inactivo, animaciones y tests del ViewModel)
- [x] Pantalla Nuevo periodo + Historial (`ui/periods/`): crear/editar/borrar borradores, mes/año único, fecha de recibo y tests del ViewModel
- [x] Pantalla Lecturas (integrada en `ui/perioddetail/`: lectura anterior automática, progreso animado y consumo en vivo)
- [x] Pantalla Resumen + alertas + compartir por WhatsApp + copiar texto + cerrar periodo (`ui/perioddetail/` + tests del ViewModel)
- [x] Pantalla Historial (integrada en la pestaña Periodos)
- [ ] APK de release firmado (¡guardar el keystore!)
- [ ] Usarla con el recibo real del mes

## Fases 2–6

Ver checklists en `PLAN.md` §11. Se copian aquí cuando empiece cada fase.

---

## Próximos pasos (en orden)

1. Decidir si generar primero el **APK de release firmado** de Fase 1 (guardar el keystore en el gestor de contraseñas) o arrancar directo con la **Fase 2: Backend Ktor** (`backend/`).
2. **Fase 2 — Backend Ktor:** crear proyecto Gradle independiente en `backend/` con `/health` y tests locales (`testApplication`), conectar PostgreSQL en Neon (HikariCP + Flyway + Exposed), desplegar en Render (Docker) y conectar la app Android.
3. Con el backend arriba, elegir si implementar primero **Cámara + Gemini Flash** (`/extraer/medidor`) o **PDF de SEAL** (`/extraer/recibo`).

---

## Bitácora de decisiones

| Fecha | Decisión | Motivo |
|---|---|---|
| 13/12/2026 | Stack Kotlin: Compose + Ktor + Neon + Render | Más cercano a Flutter; un solo lenguaje; S/ 0 |
| 14/12/2026 | Reparto proporcional a los kWh del recibo; el resto va a la casa de adelante | Así se hace hoy; simple y justo |
| 14/12/2026 | Sin redondeo a soles: céntimos con `BigDecimal` / `NUMERIC` | Precisión; el céntimo sobrante va a la casa de adelante |
| 14/12/2026 | Recibo desde el PDF digital con PDFBox (sin IA) | Exacto y privado |
| 14/12/2026 | Medidores con Gemini Flash; validado 4/4 | Lee LCD, decimales, ceros a la izquierda y número de serie |
| 14/12/2026 | Guardar `numero_medidor` por depa y validar la serie leída | Evita fotos cruzadas y detecta cambios de medidor |
| 14/12/2026 | Lecturas en `NUMERIC(12,3)` | Los medidores usan 1 o 2 decimales |
| 14/12/2026 | App llamada **SealDepas**, paquete `com.kev.sealdepas` | Así se creó el proyecto |
| 14/12/2026 | Monorepo con `android-app/` y `backend/` como proyectos Gradle independientes | Separar app y backend; cada uno se abre en su IDE |
| 14/12/2026 | El desarrollo se hará con Gemini CLI como asistente | Preferencia del autor; contexto en `GEMINI.md` |
| 14/12/2026 | Subir `compileSdk` a `37.2` (`minorApiLevel = 2`) | Requerido por Compose 1.13.1 (`composeBom 2026.12.00`), que exige API ≥ 37.1 |
| 14/12/2026 | Arquitectura MVVM + UDF (`StateFlow`) + **Hilt** (`2.61`) + **Room** (`2.8.5`) con KSP (`2.3.15`) | Estándar actual del mercado Android nativo; `kotlin-metadata-jvm` alineado a `2.5.0` para Hilt |
| 15/12/2026 | Código en inglés + comentarios educativos en español en cada archivo + commits en español | Estándar profesional del mercado para código y apoyo de aprendizaje en español |
| 18/12/2026 | Cobro mensual siempre a fin de mes; omitir fecha del recibo en formulario manual y no alertar por ±3 días | El usuario toma lecturas y cobra a fin de mes independientemente del día de corte de SEAL; se confirma reparto proporcional del total (con IGV y cargos) |

---

## Problemas abiertos / notas

- Al moverse el proyecto, `.idea/` y `.gradle/` se movieron con él. Si Android Studio estaba abierto, puede volver a crear un `.idea/` en la raíz: se puede borrar sin problema.
