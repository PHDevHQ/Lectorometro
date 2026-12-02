# 📖 Lectorómetro

**Evaluación local de fluidez lectora para Android, pensada para docentes.**

Lectorómetro permite preparar materiales de lectura, cronometrar evaluaciones, revisar el reconocimiento de voz y conservar el progreso de cada estudiante. Funciona sin cuentas, publicidad ni telemetría añadida, y ofrece un modo completamente manual que no necesita micrófono.

<p align="center">
  <a href="https://pablogherreram.github.io/Lectorometro/"><strong>🌐 Visitar el sitio oficial</strong></a>
  ·
  <a href="https://github.com/pablogherreram/Lectorometro/releases"><strong>📥 Descargar la aplicación</strong></a>
  ·
  <a href="https://github.com/pablogherreram/Lectorometro/issues"><strong>🐛 Reportar un problema</strong></a>
</p>

<p align="center">
  <a href="https://www.android.com/"><img alt="Android 8.0 o posterior" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white"></a>
  <a href="https://kotlinlang.org/"><img alt="Kotlin 2.1.21" src="https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?logo=kotlin&logoColor=white"></a>
  <a href="LICENSE"><img alt="Licencia MIT" src="https://img.shields.io/badge/License-MIT-yellow.svg"></a>
  <a href="https://github.com/pablogherreram/Lectorometro/actions/workflows/build-apk.yml"><img alt="Estado de compilación del APK" src="https://github.com/pablogherreram/Lectorometro/actions/workflows/build-apk.yml/badge.svg"></a>
  <a href="https://github.com/pablogherreram/Lectorometro/releases"><img alt="Release v1.0.0" src="https://img.shields.io/badge/Release-v1.0.0-135F53"></a>
</p>

> [!TIP]
> Para conocer Lectorómetro de forma visual, sus funciones, privacidad y flujo de trabajo, visita el **[sitio oficial del proyecto](https://pablogherreram.github.io/Lectorometro/)**.

> [!IMPORTANT]
> El reconocimiento de voz produce sugerencias, no una calificación definitiva. El docente debe revisar y confirmar cada resultado antes de guardarlo.

## ✨ Funciones principales

- **Estudiantes:** registro manual e importación desde CSV, XLSX o XLS, con actualización por clave sin perder el historial.
- **Biblioteca PDF:** visor, extracción de texto, OCR local para páginas escaneadas y creación de fragmentos de hasta 500 palabras.
- **Evaluación:** cronómetro de 1 segundo a 60 minutos, modo manual, voz local cuando el dispositivo la soporta y servicio general de Android con autorización explícita.
- **Revisión docente:** corrección palabra por palabra, omisiones, sustituciones, palabras adicionales y observaciones.
- **Resultados:** PPM, WCPM, precisión, historial individual y evolución cronológica.
- **Planificación:** evaluaciones individuales o por grupo, con frecuencias semanales, quincenales, mensuales o personalizadas.
- **Informes:** exportación a PDF y Excel para estudiantes, resultados, evolución y pendientes.
- **Respaldo:** copia lógica versionada que incluye expedientes, agenda, evaluaciones, fragmentos y documentos PDF.

## 📱 Requisitos

| Requisito | Valor |
|---|---|
| Android mínimo | Android 8.0, API 26 |
| Android objetivo | API 36 |
| Micrófono | Opcional; el modo manual funciona sin él |
| Cuenta | No requerida |
| Internet | No requerido por la app; un proveedor de voz externo puede necesitarlo |
| Idioma de la interfaz | Español |

## 🚀 Descargar la aplicación

La versión estable más reciente es **Lectorómetro v1.0.0**.

<p align="center">
  <a href="https://github.com/pablogherreram/Lectorometro/releases">
    <img alt="Descargar APK v1.0.0" src="https://img.shields.io/badge/Descargar-APK%20v1.0.0-135F53?logo=android&logoColor=white">
  </a>
</p>

1. Abre las **[Releases oficiales](https://github.com/pablogherreram/Lectorometro/releases)**.
2. En la versión más reciente, despliega **Assets** si fuera necesario.
3. Descarga `Lectorometro-v1.0.0.apk`.
4. Instala el APK en un dispositivo con Android 8.0 o posterior.

**SHA-256 de la versión 1.0.0:**

```text
bbca0ae41cc86fa99ffa8feea212c3024c5805ffd9a49521f0b06bfc49e08939
```

Puedes comprobarlo antes de instalar:

**Windows PowerShell**

```powershell
Get-FileHash .\Lectorometro-v1.0.0.apk -Algorithm SHA256
```

**Linux**

```bash
sha256sum Lectorometro-v1.0.0.apk
```

**macOS**

```bash
shasum -a 256 Lectorometro-v1.0.0.apk
```

> [!IMPORTANT]
> Descarga el APK únicamente desde las Releases oficiales de este repositorio. Android puede solicitar autorización para instalar aplicaciones desde el navegador o gestor de archivos utilizado.

### Compilaciones de desarrollo

El workflow **Build Android APK** también genera un APK Debug para pruebas:

1. Abre la pestaña **Actions**.
2. Selecciona **Build Android APK**.
3. Abre una ejecución completada.
4. Descarga el artefacto **Lectorometro-debug-apk**.

El flujo se ejecuta en cada `push` a `main` o `master`, en cada `pull_request` y manualmente mediante `workflow_dispatch`. Consulta [COMPILACION.md](COMPILACION.md) para ver las pruebas, la firma y los artefactos generados.

## 🧭 Uso básico

1. **Registra o importa estudiantes.** Usa una clave permanente por estudiante.
2. **Importa un PDF.** Extrae texto incrustado o activa OCR para páginas escaneadas.
3. **Crea un fragmento.** Revisa el texto y limita la lectura a un máximo de 500 palabras.
4. **Inicia la evaluación.** Elige estudiante, fragmento, duración y modo de captura.
5. **Revisa el resultado.** Corrige las marcas sugeridas antes de guardar.
6. **Consulta o exporta.** Revisa el expediente, la evolución y los informes.

## 👨‍🎓 Importar estudiantes

La primera hoja del archivo debe contener, como mínimo, estas columnas:

| Clave | Nombres | Apellidos |
|---|---|---|
| 001 | Ana | López García |
| 002 | Carlos | Pérez Ruiz |

También se admiten `Grado`, `Sección`, `Grupo` y `Observaciones`. Mantén **Clave** como texto en Excel para conservar ceros iniciales.

Ejemplo CSV UTF-8:

```csv
Clave,Nombres,Apellidos,Grado,Sección,Grupo,Observaciones
001,Ana,López García,3,A,Grupo A,
002,Carlos,Pérez Ruiz,3,A,Grupo A,
```

El importador acepta coma, punto y coma o tabulador, muestra una vista previa, permite mapear columnas y detecta claves duplicadas. Reimportar una clave existente puede actualizar su ficha sin borrar evaluaciones anteriores.

## 📊 Cómo se calculan los resultados

- **Intentadas** = correctas + omisiones marcadas + sustituciones + palabras adicionales confirmadas.
- **Errores** = intentadas − correctas.
- **PPM** = intentadas × 60 000 / milisegundos efectivos.
- **WCPM** = correctas × 60 000 / milisegundos efectivos.
- **Precisión** = correctas × 100 / intentadas.

Los valores se redondean a dos decimales con `HALF_UP`. Un sufijo del fragmento que el estudiante no alcanzó a leer queda **sin evaluar**, no se cuenta automáticamente como omisión.

## 🔐 Privacidad y tratamiento de datos

- Los expedientes y documentos se almacenan localmente en el espacio privado de la aplicación.
- No se requieren cuentas y no hay publicidad ni telemetría añadida.
- No se guardan ni reproducen grabaciones de voz.
- El modo manual y el OCR son locales.
- El servicio general de reconocimiento de Android puede enviar audio al proveedor seleccionado por el dispositivo; la app solicita autorización antes de usarlo.
- Los respaldos y archivos exportados **no están cifrados automáticamente**.

Si se usan datos reales de estudiantes, especialmente de menores de edad, la institución o el docente debe aplicar sus normas de autorización, acceso, conservación y eliminación. Guarda exportaciones y respaldos únicamente en ubicaciones seguras.

## 🏗️ Arquitectura

El proyecto se divide en dos módulos principales:

```text
Lectorometro/
├── app/      # Android, Compose, Room, PDF, OCR, voz, informes y agenda
├── core/     # Métricas, alineación, cronómetro e importación/exportación tabular
├── docs/     # Sitio de GitHub Pages y documentación complementaria
└── .github/  # Workflow de compilación y validación
```

Tecnologías principales:

- Kotlin y Jetpack Compose con Material 3.
- Room / SQLite y WorkManager.
- Android `PdfRenderer` y PDFBox-Android.
- ML Kit Text Recognition.
- Apache POI para XLS y un lector/escritor XLSX acotado.
- JUnit, AndroidX Test y Compose UI Test.
- Gradle Wrapper y GitHub Actions.

La descripción detallada de capas, persistencia, agenda y evaluación está en [ARQUITECTURA.md](ARQUITECTURA.md).

## 🛠️ Compilar localmente

Necesitas JDK 17 y Android SDK 36.

**Linux o macOS**

```bash
./gradlew --no-daemon :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

**Windows**

```bat
gradlew.bat --no-daemon :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

El APK se genera en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Para pruebas instrumentadas necesitas un emulador o dispositivo conectado:

```bash
./gradlew :app:assembleDebugAndroidTest :app:connectedDebugAndroidTest
```

## ✅ Estado de validación

La versión publicada **v1.0.0** incluye:

- 13 pruebas JVM de `core` sin fallos.
- 3 pruebas JVM de `app` sin fallos.
- Lint Debug sin errores.
- APK Debug compilado y verificado.
- APK Release firmado publicado como `Lectorometro-v1.0.0.apk`.
- APK de instrumentación compilado.
- Pruebas instrumentadas incluidas para migración Room, integridad referencial, respaldo, PDF y navegación básica.

Las pruebas instrumentadas aún deben ejecutarse en hardware o emulador. También quedan pendientes validaciones reales de voz en español, OCR con escaneos variados, XLS binario en diferentes versiones de Android, Doze, poco espacio de almacenamiento, TalkBack, fuentes ampliadas y rotación. Consulta [PRUEBAS.md](PRUEBAS.md) y [LIMITACIONES.md](LIMITACIONES.md).

## ⚠️ Límites relevantes

- PDF: hasta 32 MiB y 1 500 páginas; no admite archivos cifrados.
- Extracción: de 1 a 12 páginas por operación.
- Fragmento: hasta 500 palabras.
- Evaluación: entre 1 segundo y 60 minutos.
- Listados: hasta 10 000 filas y 100 columnas.
- CSV/XLS: hasta 24 MiB; XLSX: hasta 64 MiB descomprimidos.
- Restauración: hasta 512 MiB de datos lógicos.
- Los recordatorios de WorkManager son aproximados y pueden retrasarse por Doze o restricciones del fabricante.
- `SpeechRecognizer` no está diseñado para captura continua; pueden existir pausas entre segmentos.

## 📚 Documentación

- [🌐 Sitio oficial](https://pablogherreram.github.io/Lectorometro/): presentación visual y descarga de Lectorómetro.
- [COMPILACION.md](COMPILACION.md): herramientas, GitHub Actions y firma Release.
- [ARQUITECTURA.md](ARQUITECTURA.md): capas, métricas, agenda y respaldos.
- [PRUEBAS.md](PRUEBAS.md): resultados comprobados y cobertura.
- [LIMITACIONES.md](LIMITACIONES.md): restricciones y validaciones pendientes.
- [docs/FORMATO_DE_DATOS.md](docs/FORMATO_DE_DATOS.md): importación, exportación y respaldos.
- [SUBIR_A_GITHUB.md](SUBIR_A_GITHUB.md): carga inicial y descarga del APK.

## 🤝 Contribuir

Los reportes de errores y mejoras son bienvenidos. Al [abrir un issue](https://github.com/pablogherreram/Lectorometro/issues), incluye:

- versión de Android y modelo del dispositivo;
- pasos para reproducir el problema;
- resultado esperado y resultado observado;
- modo de evaluación utilizado;
- registros relevantes, sin nombres de estudiantes ni otros datos personales.

No adjuntes respaldos, expedientes reales, grabaciones, claves de firma ni credenciales.

## 📄 Licencia

Distribuido bajo la licencia [MIT](LICENSE). Copyright © 2026 PHDev.

---

<p align="center">
  <strong>Lectorómetro · Cada lectura cuenta.</strong><br>
  <a href="https://pablogherreram.github.io/Lectorometro/">Sitio oficial</a> ·
  <a href="https://github.com/pablogherreram/Lectorometro/releases">Descargar</a> ·
  <a href="https://github.com/pablogherreram/Lectorometro">Código fuente</a>
</p>
