# SealDepas — Documento de planificación

> App personal para registrar las lecturas de los medidores de luz de cada departamento,
> leer el recibo y calcular cuánto paga cada depa. Lo que sobra lo paga la casa de adelante.

- **Autor:** Kev
- **Inicio:** diciembre 2026
- **Presupuesto:** S/ 0 (solo planes gratuitos)
- **Objetivo secundario:** aprender Kotlin (Android + backend) viniendo de Flutter

---

## Índice

1. [Resumen y decisiones](#1-resumen-y-decisiones)
2. [Requisitos en la Mac](#2-requisitos-en-la-mac)
3. [Cuentas a crear](#3-cuentas-a-crear)
4. [Estructura del repositorio](#4-estructura-del-repositorio)
5. [Creación del proyecto paso a paso](#5-creación-del-proyecto-paso-a-paso)
6. [Reglas de negocio (el cálculo)](#6-reglas-de-negocio-el-cálculo)
7. [Modelo de datos](#7-modelo-de-datos)
8. [API del backend](#8-api-del-backend)
9. [Extracción de datos: PDF y fotos](#9-extracción-de-datos-pdf-y-fotos)
10. [Secretos y seguridad](#10-secretos-y-seguridad)
11. [Fases del proyecto](#11-fases-del-proyecto)
12. [Pruebas](#12-pruebas)
13. [Despliegue](#13-despliegue)
14. [Continuidad (si alguien más tiene que usarla)](#14-continuidad)
15. [Riesgos y cómo mitigarlos](#15-riesgos-y-cómo-mitigarlos)
16. [Glosario y equivalencias Flutter → Kotlin](#16-glosario-y-equivalencias-flutter--kotlin)
17. [Recursos para aprender](#17-recursos-para-aprender)

---

## 1. Resumen y decisiones

### Qué hace la app (flujo mensual)

1. Crear el periodo del mes.
2. Cargar el **recibo en PDF**: el backend extrae el total a pagar, los kWh, la fecha de lectura, etc. Tú confirmas.
3. Tomar la **foto del medidor LCD de cada depa**: Gemini lee el número y tú lo confirmas o corriges.
4. Ver el resumen: consumo, % y monto por depa, más el resto para la casa de adelante.
5. Compartir el resumen por **WhatsApp**.
6. Cerrar el periodo, que queda en el historial (solo números; las fotos no se guardan).

### Stack elegido

| Pieza | Tecnología | Por qué |
|---|---|---|
| App Android | **Kotlin + Jetpack Compose** | UI declarativa como Flutter; Kotlin se parece a Dart |
| Cámara | **CameraX** | Librería oficial de Android |
| BD local / caché | **Room** | Equivalente a Drift/sqflite |
| Backend (API) | **Kotlin + Ktor** | Mismo lenguaje que la app; liviano |
| Acceso a BD en backend | **Exposed** (ORM de JetBrains) + **Flyway** (migraciones) | Estándar en Kotlin |
| Base de datos | **PostgreSQL en Neon** (plan Free) | Se duerme sola y despierta al consultarla; no se pausa por semanas como Supabase |
| Lectura de PDF | **Apache PDFBox** | Gratis, exacto, sin IA |
| Lectura de fotos | **Gemini Flash** (Google AI Studio, plan gratuito) | Lee bien pantallas LCD |
| Hosting backend | **Render** (plan Free, con Docker) | Gratis; tarda ~1 min en despertar, lo cual no importa con uso mensual |
| Código | **Git + GitHub** (repositorio privado) | Historial y respaldo |

### Decisiones de negocio cerradas

- Reparto **proporcional a los kWh del recibo**. El resto lo paga la casa de adelante.
- **Sin redondeo** a soles: se trabaja al céntimo. El céntimo sobrante va a la casa de adelante.
- Primer mes: **lectura inicial manual** de cada medidor.
- Solo hay medidores de los depas. El general (de la casa de adelante) no se fotografía.
- Teléfono principal **Android**. iPhone es opcional, más adelante.

---

## 2. Requisitos en la Mac

| Herramienta | Para qué | Cómo |
|---|---|---|
| **Android Studio** (última estable) | App Android | android.com/studio. Ya trae su propio JDK |
| **IntelliJ IDEA Community** | Backend Ktor (Android Studio también sirve, pero IDEA es más cómodo para backend) | jetbrains.com/idea (Community es gratis) |
| **JDK 21** (Temurin) | Compilar/correr el backend fuera del IDE | `brew install --cask temurin@21` |
| **Git** | Control de versiones | Ya lo tienes, o `brew install git` |
| **Docker Desktop** *(opcional)* | Probar el contenedor del backend localmente | docker.com. Render compila el Dockerfile por ti, así que no es obligatorio |
| **Postgres client** *(opcional)* | Ver la BD desde la terminal | `brew install libpq` → `psql`. O usa el SQL Editor web de Neon |

> Ya tienes `.android`, `.gradle` y `.gemini` en tu home, así que parte de esto ya está instalado.

---

## 3. Cuentas a crear

Todas gratuitas. Créalas con **un correo que un familiar o el encargado pueda recuperar** (ver §14).

| Servicio | Qué obtener | Dónde se usa |
|---|---|---|
| **GitHub** | Repo privado `luz-depas` | Código, y Render despliega desde aquí |
| **Google AI Studio** (aistudio.google.com) | **API key de Gemini** | Variable `GEMINI_API_KEY` del backend |
| **Neon** (neon.com) | Proyecto `luz-depas`, base `luz`, **connection string** | Variable `DATABASE_URL` del backend |
| **Render** (render.com) | Web Service conectado al repo de GitHub | Hosting del backend |

### Pasos en Neon

1. Crear proyecto → nombre `luz-depas` → región: la más cercana disponible a Perú (p. ej. São Paulo si aparece; si no, US East).
2. Postgres: la versión por defecto.
3. Copiar la **connection string** (`postgresql://usuario:clave@host/luz?sslmode=require`).
4. Guardarla en tu gestor de contraseñas, **nunca** en el repo.

### Pasos en Google AI Studio

1. Entrar con tu cuenta Google → **Get API key** → crear key en un proyecto nuevo.
2. En la sección de límites, revisar qué **modelo Flash** está disponible en el plan gratuito y anotar su nombre exacto (irá en la variable `GEMINI_MODEL`).
3. Recordatorio: en el plan gratuito Google puede usar lo que envías para mejorar sus productos. Solo enviaremos **fotos de medidores** (sin datos personales). El recibo se lee con PDFBox, sin IA.

---

## 4. Estructura del repositorio

Un solo repositorio (monorepo) con **dos proyectos Gradle independientes**: la app en `android-app/` y el backend en `backend/`. Cada uno se abre por separado (Android Studio abre `android-app/`; IntelliJ abre `backend/`). La app se llama **SealDepas** y su paquete es `com.kev.sealdepas`.

```
luz-depas/                      ← raíz del repo (Git)
├── GEMINI.md                   ← contexto para Gemini CLI
├── README.md
├── .gitignore                  ← global: secretos, .DS_Store, fotos de prueba
├── docs/
│   ├── PLAN.md                 ← este documento
│   ├── STATUS.md               ← estado actual del proyecto
│   └── fotos-prueba/           ← 5–10 fotos de medidores para pruebas (fuera de Git)
├── android-app/                ← proyecto Android (ABRIR ESTA CARPETA en Android Studio)
│   ├── .gitignore
│   ├── settings.gradle.kts     ← módulo :app
│   ├── build.gradle.kts
│   ├── gradle/libs.versions.toml
│   └── app/
│       └── src/main/java/com/kev/sealdepas/
│           ├── data/           ← Room, cliente HTTP, repositorios
│           ├── domain/         ← modelos y CÁLCULO (Kotlin puro, testeable)
│           └── ui/             ← pantallas Compose + ViewModels
└── backend/                    ← (Fase 2) proyecto Ktor (ABRIR ESTA CARPETA en IntelliJ)
    ├── src/main/kotlin/com/kev/sealdepas/
    │   ├── Application.kt
    │   ├── routes/             ← endpoints
    │   ├── db/                 ← tablas Exposed
    │   ├── services/           ← PdfService, GeminiService, CalculoService
    │   └── auth/
    ├── src/main/resources/db/migration/   ← scripts Flyway (V1__inicial.sql, ...)
    ├── Dockerfile
    └── build.gradle.kts
```

**Regla clave:** la lógica de cálculo vive en código Kotlin puro (`domain/`), sin Android ni Ktor, para poder testearla y compartirla.

---

## 5. Creación del proyecto paso a paso

### 5.1 Repositorio

```bash
cd ~/Documents/projects/luz-depas
git init
# crear .gitignore (ver abajo) y README
git add . && git commit -m "Inicio: plan del proyecto"
# En GitHub: crear repo PRIVADO "luz-depas" (sin README) y luego:
git remote add origin git@github.com:<tu-usuario>/luz-depas.git
git branch -M main
git push -u origin main
```

`.gitignore` mínimo en la raíz:

```gitignore
# Kotlin / Gradle
.gradle/
build/
*.iml
.idea/
.kotlin/
local.properties
# Secretos
.env
*.env
secrets.properties
# Mac
.DS_Store
# Fotos de prueba (opcional)
docs/fotos-prueba/
```

### 5.2 App Android

1. Android Studio → **New Project** → **Empty Activity** (la plantilla de Compose).
2. Configuración:
   - Name: `SealDepas`
   - Package name: `com.kev.sealdepas`
   - Save location: `~/Documents/projects/luz-depas/android-app` ✅ *creado el 14/12/2026 (se creó en la raíz y luego se movió a `android-app/`)*
   - Minimum SDK: **API 26** (Android 8.0)
   - Build configuration language: **Kotlin DSL (build.gradle.kts)**
3. Correr en tu celular con depuración USB → ver el "Hello Android".
4. Añadir dependencias (en `libs.versions.toml`, usando las últimas versiones estables):
   - Navigation Compose
   - Lifecycle ViewModel Compose
   - Room (+ KSP)
   - kotlinx.serialization
   - Retrofit **o** Ktor Client (para Fase 2)
   - CameraX (para Fase 4)
   - Hilt **o** Koin (inyección de dependencias; Koin es más simple para empezar)

### 5.3 Backend Ktor

1. Ir a **start.ktor.io** (o en IntelliJ: New Project → Ktor).
2. Configuración:
   - Project: `backend`, package `com.kev.sealdepas`
   - Build system: **Gradle Kotlin**
   - Engine: **Netty**
   - Configuración: **YAML** o HOCON
3. Plugins a marcar:
   - Routing
   - Content Negotiation + **kotlinx.serialization**
   - **Authentication** (Bearer)
   - Status Pages (manejo de errores)
   - Call Logging
   - (Para la BD se añaden a mano: Exposed, PostgreSQL driver, HikariCP, Flyway)
4. Descomprimir en `~/Documents/projects/luz-depas/backend`.
5. Correr `./gradlew run` → abrir `http://localhost:8080` → ver "Hello World!".
6. Añadir endpoint `GET /health` que responda `{"ok": true}`.

---

## 6. Reglas de negocio (el cálculo)

### Definiciones

- `lectura_anterior(depa)` = lectura del último periodo cerrado o, si no hay, `lectura_inicial`.
- `consumo(depa)` = `lectura_actual − lectura_anterior`, en kWh.
- `porcentaje(depa)` = `consumo(depa) / kwh_recibo`.
- `pago(depa)` = `total_recibo × consumo(depa) / kwh_recibo`, redondeado **a céntimos** (HALF_UP).
- `pago_casa_adelante` = `total_recibo − Σ pago(depas)` (exacto, absorbe los céntimos).
- `consumo_casa_adelante` = `kwh_recibo − Σ consumo(depas)` (informativo).

### Ejemplo

Recibo: 350 kWh, S/ 280.00 → S/ 0.80 por kWh.

| | Consumo | % | Paga |
|---|---|---|---|
| Depa 1 | 120 | 34.29 % | 96.00 |
| Depa 2 | 95 | 27.14 % | 76.00 |
| Depa 3 | 80 | 22.86 % | 64.00 |
| Casa de adelante | 55 | 15.71 % | **44.00** |

### Validaciones y alertas

| Caso | Acción |
|---|---|
| `lectura_actual < lectura_anterior` | **Error**: probable cambio de medidor o error de lectura. Ofrecer "registrar nueva lectura inicial". |
| `Σ consumo(depas) > kwh_recibo` | **Advertencia**: revisar lecturas o fechas (la casa de adelante quedaría en negativo). |
| Fecha de tu lectura a más de ~3 días de `fecha_lectura_recibo` | **Aviso**: el reparto pierde precisión. |
| Consumo de un depa > 2× su promedio de los últimos 3 meses | **Aviso**: posible error de lectura de Gemini. |
| `kwh_recibo = 0` | Error, no se puede calcular. |
| Número de serie leído ≠ `numero_medidor` del depa | **Advertencia**: ¿foto del medidor equivocado? Si es un medidor nuevo, ofrecer "registrar cambio de medidor" (nueva serie + nueva lectura inicial). |
| Confianza de Gemini `media` o `baja` | Número resaltado; exige confirmación explícita mirando la foto. |

### Dinero: siempre `BigDecimal`

```kotlin
// domain/Calculo.kt — Kotlin puro, sin Android ni Ktor
import java.math.BigDecimal
import java.math.RoundingMode

data class LecturaDepa(val depaId: Int, val nombre: String, val anterior: BigDecimal, val actual: BigDecimal)

data class ResultadoDepa(val depaId: Int, val nombre: String, val consumo: BigDecimal,
                         val porcentaje: BigDecimal, val pago: BigDecimal)

data class Resultado(val depas: List<ResultadoDepa>, val consumoCasa: BigDecimal,
                     val pagoCasa: BigDecimal, val alertas: List<String>)

fun calcular(kwhRecibo: BigDecimal, totalRecibo: BigDecimal, lecturas: List<LecturaDepa>): Resultado {
    require(kwhRecibo > BigDecimal.ZERO) { "kWh del recibo debe ser mayor a 0" }
    val alertas = mutableListOf<String>()

    val depas = lecturas.map { l ->
        val consumo = l.actual - l.anterior
        if (consumo < BigDecimal.ZERO) alertas += "${l.nombre}: lectura menor a la anterior"
        val pct = consumo.divide(kwhRecibo, 6, RoundingMode.HALF_UP)
        val pago = (totalRecibo * consumo).divide(kwhRecibo, 2, RoundingMode.HALF_UP)
        ResultadoDepa(l.depaId, l.nombre, consumo, pct, pago)
    }

    val sumaConsumo = depas.sumOf { it.consumo }
    if (sumaConsumo > kwhRecibo) alertas += "La suma de consumos supera los kWh del recibo"

    return Resultado(
        depas = depas,
        consumoCasa = kwhRecibo - sumaConsumo,
        pagoCasa = totalRecibo - depas.sumOf { it.pago },
        alertas = alertas,
    )
}
```

### Texto para WhatsApp (ejemplo)

```
⚡ Luz — Noviembre 2026
Recibo: 350 kWh · S/ 280.00

Depa 1: 120 kWh → S/ 96.00
Depa 2: 95 kWh → S/ 76.00
Depa 3: 80 kWh → S/ 64.00
Casa adelante: 55 kWh → S/ 44.00
```

---

## 7. Modelo de datos

Migración Flyway `backend/src/main/resources/db/migration/V1__inicial.sql`:

```sql
CREATE TABLE departamentos (
  id               SERIAL PRIMARY KEY,
  nombre           TEXT NOT NULL,
  orden            INT  NOT NULL,
  numero_medidor   TEXT,                   -- número de serie (Gemini lo lee de la foto)
  lectura_inicial  NUMERIC(12,3) NOT NULL, -- 3 decimales: hay medidores con 1 y con 2
  fecha_inicial    DATE NOT NULL,
  activo           BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE periodos (
  id                    SERIAL PRIMARY KEY,
  anio                  INT NOT NULL,
  mes                   INT NOT NULL CHECK (mes BETWEEN 1 AND 12),
  fecha_lectura_recibo  DATE,
  kwh_recibo            NUMERIC(10,2) NOT NULL CHECK (kwh_recibo > 0),
  total_recibo          NUMERIC(10,2) NOT NULL CHECK (total_recibo >= 0),
  datos_extra           JSONB,
  estado                TEXT NOT NULL DEFAULT 'borrador'
                        CHECK (estado IN ('borrador','cerrado')),
  creado_en             TIMESTAMPTZ NOT NULL DEFAULT now(),
  cerrado_en            TIMESTAMPTZ,
  UNIQUE (anio, mes)
);

CREATE TABLE lecturas (
  id               SERIAL PRIMARY KEY,
  periodo_id       INT NOT NULL REFERENCES periodos(id) ON DELETE CASCADE,
  departamento_id  INT NOT NULL REFERENCES departamentos(id),
  valor            NUMERIC(12,3) NOT NULL CHECK (valor >= 0),
  fecha            DATE NOT NULL,
  origen           TEXT NOT NULL CHECK (origen IN ('foto','manual')),
  serie_leida      TEXT,                 -- número de serie que leyó Gemini en esa foto
  confianza        TEXT CHECK (confianza IN ('alta','media','baja')),
  UNIQUE (periodo_id, departamento_id)
);

CREATE TABLE campos_recibo (
  id           SERIAL PRIMARY KEY,
  clave        TEXT UNIQUE NOT NULL,   -- 'total', 'kwh', 'fecha_lectura', 'igv', ...
  etiqueta     TEXT NOT NULL,          -- texto/regex a buscar en el PDF
  tipo         TEXT NOT NULL CHECK (tipo IN ('dinero','kwh','fecha','texto')),
  obligatorio  BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE usuarios (
  id          SERIAL PRIMARY KEY,
  nombre      TEXT NOT NULL,
  token_hash  TEXT NOT NULL,
  rol         TEXT NOT NULL CHECK (rol IN ('admin','encargado')),
  activo      BOOLEAN NOT NULL DEFAULT TRUE
);

-- Campos obligatorios por defecto (ajustar etiquetas al formato real del recibo)
INSERT INTO campos_recibo (clave, etiqueta, tipo, obligatorio) VALUES
  ('total',         'Total a pagar',     'dinero', TRUE),
  ('kwh',           'Consumo',           'kwh',    TRUE),
  ('fecha_lectura', 'Fecha de lectura',  'fecha',  FALSE);
```

Notas:
- El consumo y el monto **no se guardan**: se calculan al vuelo (§6). Si corriges una lectura, todo se recalcula.
- Un periodo `cerrado` ya no acepta cambios (lo valida el backend).
- Cambio de medidor: se actualiza `lectura_inicial`/`fecha_inicial` del depa y el cálculo usa esa lectura como anterior a partir de esa fecha. Si pasa seguido, se puede crear una tabla `cambios_medidor`.

---

## 8. API del backend

Todas las rutas (salvo `/health`) requieren `Authorization: Bearer <token>`.

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/health` | Despierta el servicio / chequeo |
| GET | `/departamentos` | Lista los depas |
| POST | `/departamentos` | Crea un depa (nombre, orden, lectura inicial) |
| PUT | `/departamentos/{id}` | Edita (incluye nueva lectura inicial por cambio de medidor) |
| GET | `/periodos` | Historial (paginado) |
| POST | `/periodos` | Crea el periodo del mes (borrador) |
| GET | `/periodos/{id}` | Detalle + **resultado del cálculo** + alertas |
| PUT | `/periodos/{id}` | Edita los datos del recibo confirmados |
| POST | `/periodos/{id}/cerrar` | Cierra el periodo |
| PUT | `/periodos/{id}/lecturas/{depaId}` | Guarda/corrige la lectura confirmada |
| POST | `/extraer/recibo` | Recibe el PDF (multipart) → devuelve los campos detectados (no guarda nada) |
| POST | `/extraer/medidor` | Recibe la foto (multipart, JPEG comprimido) → devuelve `{lectura, confianza}` (no guarda nada) |
| GET | `/campos-recibo` / PUT `/campos-recibo/{id}` | Configurar qué valores sacar del recibo |
| GET | `/exportar.csv` | Historial completo en CSV |

Principio: **"extraer" nunca guarda**. Solo propone valores; tú confirmas y recién ahí se llama al endpoint que guarda.

---

## 9. Extracción de datos: PDF y fotos

### 9.1 Recibo en PDF (sin IA)

1. La app elige el PDF con el selector de archivos de Android y lo sube a `/extraer/recibo`.
2. El backend usa **PDFBox** (`PDFTextStripper`) para obtener el texto.
3. Para cada fila de `campos_recibo`, busca la etiqueta y el número que la sigue (regex). Ejemplo para dinero: `Total a pagar\D*([\d.,]+)`.
4. Normaliza el número (`1,234.50` o `1.234,50` → `1234.50`) y lo devuelve como texto para no perder precisión.
5. Si un campo obligatorio no aparece, se devuelve `null` y la app lo pide a mano.

**Primera tarea de la Fase 3:** abrir 2 o 3 recibos PDF reales, extraer su texto con un script de prueba y ajustar las etiquetas y regex al formato real de tu distribuidora.

**Plan B:** si cambian el formato, envía el PDF a Gemini con el mismo prompt del recibo físico (abajo). **Plan C:** escribir los valores a mano.

### 9.2 Medidor LCD (Gemini)

- La app toma la foto con CameraX, la **reduce a ~1280 px y la comprime en JPEG (~80 %)** y la sube a `/extraer/medidor`.
- El backend llama a la API REST de Gemini (`generateContent`) con la imagen en base64 y pide **respuesta JSON** (`responseMimeType: application/json`).
- Modelo: el de la variable `GEMINI_MODEL` (el Flash disponible en el plan gratuito).

Prompt sugerido:

```
Eres un lector de medidores eléctricos. La imagen muestra la pantalla LCD de un
medidor de energía. Lee el número de ENERGÍA ACUMULADA en kWh que se muestra.
- Si el medidor muestra otra cosa (fecha, hora, código de prueba, todo en 8), devuelve lectura null.
- No inventes dígitos. Si un dígito no es legible, devuelve lectura null.
- Respeta el punto decimal si existe.
- Lee también el número de serie del medidor si es visible en la carcasa o placa.
Responde SOLO con JSON:
{"lectura": number|null, "unidad": "kWh", "numero_serie": string|null,
 "modelo": string|null, "confianza": "alta"|"media"|"baja", "nota": string}
```

**Prueba de validación (14/12/2026, AI Studio, modelo Flash): 4 de 4 lecturas correctas.**

| Medidor | Pantalla | Lectura | Confianza |
|---|---|---|---|
| New Light SGM71L | 14530.0 | 14530.0 | alta |
| KBA-109R (1707162103) | 006924.8 | 6924.8 | alta |
| TKL DDS5558 | 002554.04 | 2554.04 | alta |
| KBA-109R (1707161762) | 011190.8 | 11190.8 | media (reflejo) |

Conclusiones: lee bien los ceros a la izquierda y los decimales (los medidores usan 1 o 2 decimales, por eso `NUMERIC(12,3)`); además lee modelo y número de serie, y baja la confianza cuando hay reflejo.

Consejos de foto:
- Muchos medidores LCD **rotan pantallas** (kWh, fecha, hora, código). Espera a que salga el total en kWh (a veces con código `1.8.0` o `15.8.0`) antes de disparar.
- Evita el reflejo del flash sobre el vidrio; mejor luz lateral o linterna inclinada.
- La app muestra la foto **al lado** del número leído para que compares antes de confirmar.

### 9.3 Cuidar la cuota gratuita durante el desarrollo

- Los límites del plan gratuito son **por minuto y por día**, y el contador diario se reinicia a diario. No es una bolsa mensual que se acaba.
- Guarda 5–10 fotos de prueba en `docs/fotos-prueba/`.
- Variable `GEMINI_MOCK=true` en local: el `GeminiService` devuelve una respuesta fija sin llamar a Google. Así desarrollas la UI sin gastar llamadas.
- Activa la llamada real solo para probar la precisión con las fotos de prueba.

---

## 10. Secretos y seguridad

| Secreto | Dónde vive | Nunca en |
|---|---|---|
| `DATABASE_URL` (Neon) | Variables de entorno de Render / `.env` local | Git, la app Android |
| `GEMINI_API_KEY` | Variables de entorno de Render / `.env` local | Git, **la app Android** |
| `GEMINI_MODEL` | Variable de entorno | — |
| Token de cada usuario | El usuario lo pega en la app la primera vez; se guarda en **DataStore** (cifrado con Keystore si quieres ir más allá) | Git |
| Hash del token | Tabla `usuarios` | — |

- Tokens: genera uno largo y aleatorio (p. ej. `openssl rand -hex 32`) y guarda en la BD solo su **hash SHA-256**.
- HTTPS: Render lo da automáticamente.
- Límite de tamaño en `/extraer/*` (p. ej. 5 MB) para evitar abusos.
- Las fotos y PDFs se procesan **en memoria** y no se guardan.

---

## 11. Fases del proyecto

Cada fase termina en algo usable. Las semanas son estimadas para ritmo de proyecto personal.

### Fase 0 — Preparación y aprendizaje (1–2 semanas)

- [ ] Instalar herramientas (§2) y crear cuentas (§3)
- [ ] Crear repo, `.gitignore` y README (§5.1)
- [ ] Kotlin Koans: lo básico de Kotlin (null safety, data classes, colecciones, lambdas)
- [ ] Curso "Android Basics with Compose": unidades 1–3 como mínimo
- [ ] Crear proyecto Android vacío y correrlo en tu celular (§5.2)

**Terminado cuando:** el "Hello Android" corre en tu celular y está en GitHub.

### Fase 1 — MVP local, sin backend (2–3 semanas)

- [ ] `domain/Calculo.kt` + **tests unitarios** (ejemplo de §6, casos de alerta)
- [ ] Room: tablas locales equivalentes a §7 (departamentos, periodos, lecturas)
- [ ] Pantalla **Departamentos**: crear/editar, número de medidor, lectura inicial, orden
- [ ] Pantalla **Nuevo periodo**: ingresar total, kWh y fecha de lectura **a mano**
- [ ] Pantalla **Lecturas**: una por depa, en orden, ingreso **a mano**
- [ ] Pantalla **Resumen**: tabla + alertas + botón **Compartir por WhatsApp** (Intent `ACTION_SEND`)
- [ ] Pantalla **Historial**: lista de periodos cerrados
- [ ] Generar APK de release e instalarlo

**Terminado cuando:** usas la app de verdad en el próximo recibo.

### Fase 2 — Backend + nube (2–3 semanas)

- [ ] Proyecto Ktor (§5.3) con `/health`
- [ ] Conexión a Neon (HikariCP + Exposed) y migración Flyway `V1__inicial.sql`
- [ ] Endpoints CRUD de §8 (sin extracción todavía)
- [ ] Autenticación Bearer con tabla `usuarios`
- [ ] Mover `Calculo.kt` al backend: el backend devuelve el resultado en `GET /periodos/{id}`
- [ ] `Dockerfile` + despliegue en Render (§13)
- [ ] App: cliente HTTP, pantalla para pegar el token, Room pasa a ser **caché** (offline-first)
- [ ] Script para migrar los datos de la Fase 1 al backend (o reingresarlos a mano si son pocos)

**Terminado cuando:** desinstalas la app, la reinstalas, pegas el token y ves todo tu historial.

### Fase 3 — Recibo PDF automático (1–2 semanas)

- [ ] Analizar el texto de 2 o 3 PDFs reales y ajustar las etiquetas (§9.1)
- [ ] `PdfService` + `/extraer/recibo` + tests con PDFs de ejemplo
- [ ] Pantalla de **configuración de campos** del recibo
- [ ] Flujo: elegir PDF → revisar los campos detectados → confirmar

**Terminado cuando:** cargas el PDF del mes y solo confirmas.

### Fase 4 — Fotos de medidores con Gemini (2 semanas)

- [ ] `GeminiService` con modo mock (§9.3)
- [ ] `/extraer/medidor`
- [ ] CameraX en la app: vista previa, captura, compresión
- [ ] Pantalla de confirmación: foto + número + "Corregir"
- [ ] Probar la precisión con las fotos de prueba y ajustar el prompt
- [ ] Alerta de consumo anómalo (§6)
- [ ] Validar el número de serie leído contra el del depa + flujo de "cambio de medidor"

**Terminado cuando:** el mes completo se registra sin escribir ningún número (salvo correcciones).

### Fase 5 — Continuidad y pulido (1 semana)

- [ ] Rol **encargado** y creación de su token
- [ ] `GET /exportar.csv` + botón "Exportar historial"
- [ ] README con: cómo instalar el APK, dónde están las cuentas, cómo crear un token
- [ ] Gráfico simple de consumo por depa en el historial (opcional)
- [ ] Recordatorio mensual (notificación local) en la fecha aproximada del recibo (opcional)

### Fase 6 — iPhone (opcional, futuro)

- [ ] Evaluar migrar la UI a **Compose Multiplatform** (compartir pantallas con iOS)
- [ ] Ojo: instalar la app en iPhone de forma estable suele requerir la cuenta de desarrollador de Apple (de pago)

---

## 12. Pruebas

| Qué | Cómo |
|---|---|
| Cálculo | Tests unitarios JUnit en `domain/` y en el backend: ejemplo de §6, consumo negativo, suma > recibo, céntimos que sobran |
| PDF | Tests con 2–3 PDFs reales (fuera del repo si tienen datos personales; usa versiones anonimizadas) |
| Gemini | Script que recorre `docs/fotos-prueba/` y compara con el valor real esperado (por ejemplo en el nombre del archivo `depa1_012345.6.jpg`) |
| API | Tests con `testApplication` de Ktor; o manualmente con Postman (ya lo tienes instalado) |
| App | Previews de Compose + prueba manual en el celular |

---

## 13. Despliegue

### Dockerfile del backend (multi-stage)

```dockerfile
# Etapa 1: compilar
FROM gradle:8-jdk21 AS build
WORKDIR /app
COPY . .
RUN gradle installDist --no-daemon

# Etapa 2: imagen liviana para correr
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/install/backend/ ./
ENV PORT=8080
EXPOSE 8080
CMD ["./bin/backend"]
```

> En Ktor, lee el puerto desde la variable `PORT` (Render la define).

### Render

1. New → **Web Service** → conectar el repo de GitHub.
2. Root directory: `backend`. Runtime: **Docker**. Plan: **Free**.
3. Variables de entorno: `DATABASE_URL`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `GEMINI_MOCK=false`.
4. Cada `git push` a `main` vuelve a desplegar.
5. El servicio gratuito **se duerme a los 15 min sin tráfico** y tarda ~1 min en despertar. La app debe:
   - Llamar a `/health` al abrirse (para ir despertándolo).
   - Mostrar "Despertando el servidor…" y usar un timeout largo (≈90 s) en la primera llamada.

### APK Android

- Build → Generate Signed App Bundle/APK → **APK** → crear tu keystore.
- **Guarda el keystore y su clave** en tu gestor de contraseñas: sin ellos no puedes actualizar la app instalada.

---

## 14. Continuidad

Para que un familiar o encargado pueda seguir usando la app:

1. **Cuentas** (GitHub, Neon, Render, Google AI Studio) creadas con un correo recuperable, con las claves en un gestor de contraseñas compartido o en un sobre/nota segura.
2. **APK** guardado en Google Drive junto con un README de 1 página: "instala esto, abre la app, pega este token".
3. **Token de encargado** ya creado (rol `encargado`).
4. **Exportación CSV** mensual a Drive, como respaldo fuera de Neon (puede ser manual).
5. Si un servicio gratuito cambia sus condiciones, los datos siguen exportables (CSV + `pg_dump`).

---

## 15. Riesgos y cómo mitigarlos

| Riesgo | Mitigación |
|---|---|
| Gemini lee mal un dígito | Siempre confirmación manual con la foto al lado; alerta de consumo anómalo |
| Cambia el formato del PDF | Etiquetas configurables; plan B con Gemini; plan C manual |
| Cambian las condiciones del plan gratuito (Neon, Render, Gemini) | Datos exportables; el backend en Docker se puede mover a otro proveedor; Gemini es reemplazable (solo afecta a `GeminiService`) |
| Servidor dormido | `/health` al abrir + timeout largo + caché local con Room |
| Pierdes el keystore del APK | Guardarlo desde el día 1 en el gestor de contraseñas |
| Errores de decimales con dinero | `BigDecimal` / `NUMERIC` siempre; tests |
| Lecturas en fechas lejanas a la del recibo | Aviso en la app (§6) |

---

## 16. Glosario y equivalencias Flutter → Kotlin

### Equivalencias

| Flutter | Android / Kotlin |
|---|---|
| Widget | Composable (`@Composable fun`) |
| `StatelessWidget` / `StatefulWidget` | Composable + `remember { mutableStateOf() }` |
| `setState` / Riverpod / Bloc | `ViewModel` + `StateFlow` (`collectAsStateWithLifecycle()`) |
| `Future` / `async-await` | `suspend fun` + coroutines |
| `Stream` | `Flow` |
| `go_router` | Navigation Compose |
| `get_it` / `injectable` | Koin / Hilt |
| Drift / sqflite | Room |
| `dio` / `http` | Retrofit / Ktor Client |
| `json_serializable` / `freezed` | `@Serializable` (kotlinx.serialization) + `data class` |
| `shared_preferences` | DataStore |
| `camera` | CameraX |
| `pubspec.yaml` | `build.gradle.kts` + `libs.versions.toml` |
| `flutter run` | Run ▶ en Android Studio / `./gradlew installDebug` |
| `ThemeData` | `MaterialTheme` (Material 3) |

### Términos

- **Backend / API:** programa en un servidor que recibe pedidos de la app y responde en JSON.
- **Endpoint:** cada URL de la API (`POST /periodos`).
- **Ktor:** framework de JetBrains para hacer APIs en Kotlin. Su alternativa empresarial es **Spring Boot**.
- **JVM:** la máquina virtual de Java; Kotlin del backend corre ahí.
- **Gradle:** sistema de compilación y dependencias (como `pub` + scripts).
- **PostgreSQL:** base de datos SQL estándar. **Neon:** servicio que la hospeda gratis y la duerme cuando no se usa.
- **ORM (Exposed):** consultar la BD con código Kotlin en vez de SQL a mano (como Drift).
- **Migración (Flyway):** scripts SQL versionados (`V1__`, `V2__`) que se aplican en orden para crear y modificar tablas.
- **HikariCP:** pool de conexiones a la BD (reutiliza conexiones).
- **Docker / Dockerfile:** receta para empaquetar el backend y que corra igual en cualquier servidor.
- **Render:** plataforma que construye tu Dockerfile y te da una URL pública con HTTPS.
- **Variable de entorno:** valor de configuración (como una clave) que se pasa al programa sin escribirlo en el código.
- **Bearer token:** contraseña larga que la app envía en cada petición para identificarse.
- **Hash:** huella irreversible de un texto; guardamos el hash del token, no el token.
- **Offline-first:** la app lee de su BD local y sincroniza con el servidor cuando puede.
- **PDFBox:** librería Java para leer el texto de PDFs.
- **Gemini / AI Studio:** modelo de IA de Google que entiende imágenes / consola donde obtienes la API key.
- **Mock:** respuesta falsa y fija para probar sin llamar al servicio real.
- **Keystore:** archivo con la firma de tu APK; sin él no puedes publicar actualizaciones.

---

## 17. Recursos para aprender

- **Kotlin:** kotlinlang.org → Docs → "Kotlin Koans" y "Kotlin for Dart/Flutter developers" (si está disponible; si no, la guía básica)
- **Compose:** developer.android.com → "Android Basics with Compose" (curso gratis) y "Jetpack Compose Pathway"
- **Room, CameraX, ViewModel:** developer.android.com → Guías de cada librería y los codelabs
- **Ktor:** ktor.io → Docs → "Creating a new Ktor project" y la guía de Exposed
- **Exposed:** jetbrains.com/exposed (documentación oficial)
- **Neon:** neon.com/docs → "Connect from Java/Kotlin"
- **Gemini API:** ai.google.dev → "Image understanding" y "Structured output (JSON)"
- **Render:** render.com/docs → "Deploy a Docker app" y "Free instances"

---

*Documento vivo: marca los checkboxes a medida que avances y actualiza las decisiones si cambian.*
