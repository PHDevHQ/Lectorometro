<div align="center">

<img src="docs/assets/logo.svg" alt="Logo de Lectorómetro" width="96" height="96">

# Lectorómetro

**Evaluación local de fluidez lectora para Android, diseñada para docentes.**

Lectorómetro permite preparar materiales de lectura, cronometrar evaluaciones, revisar sugerencias de reconocimiento de voz y dar seguimiento longitudinal al progreso de cada estudiante. Funciona completamente sin cuentas, publicidad ni telemetría, e incluye un modo manual que no requiere micrófono ni conexión a internet.

<p>
  <a href="https://phdevhq.github.io/Lectorometro/"><strong>🌐 Sitio oficial</strong></a>
   · 
  <a href="https://github.com/PHDevHQ/Lectorometro/releases/latest"><strong>📥 Descargar APK v1.0.0</strong></a>
   · 
  <a href="https://github.com/PHDevHQ/Lectorometro/issues"><strong>🐛 Reportar un problema</strong></a>
</p>

<p>
  <a href="https://www.android.com/"><img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat&logo=android&logoColor=white"></a>
  <a href="https://kotlinlang.org/"><img alt="Kotlin 2.1.21" src="https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=flat&logo=kotlin&logoColor=white"></a>
  <a href="LICENSE"><img alt="Licencia MIT" src="https://img.shields.io/badge/Licencia-MIT-F7DF1E?style=flat"></a>
  <a href="https://github.com/PHDevHQ/Lectorometro/actions/workflows/build-apk.yml"><img alt="Estado de compilación" src="https://github.com/PHDevHQ/Lectorometro/actions/workflows/build-apk.yml/badge.svg"></a>
  <a href="https://github.com/PHDevHQ/Lectorometro/releases"><img alt="Release v1.0.0" src="https://img.shields.io/badge/Release-v1.0.0-135F53?style=flat"></a>
</p>

<br>

<img src="docs/assets/app-preview.svg" alt="Vista previa de Lectorómetro" width="760">

</div>

> [!TIP]
> Explora la presentación visual, el flujo de trabajo y los detalles de privacidad en el **[sitio oficial de Lectorómetro](https://phdevhq.github.io/Lectorometro/)**.

> [!IMPORTANT]
> El reconocimiento de voz genera **sugerencias preliminares**, no una calificación definitiva. El docente conserva el control total y debe revisar y confirmar cada marca antes de guardar la evaluación.

---

## 📑 Tabla de contenidos

- [Características principales](#-características-principales)
- [Requisitos del sistema](#-requisitos-del-sistema)
- [Descarga e instalación](#-descarga-e-instalación)
- [Flujo de trabajo](#-flujo-de-trabajo)
- [Importación de estudiantes](#-importación-de-estudiantes)
- [Metodología y cálculo de métricas](#-metodología-y-cálculo-de-métricas)
- [Privacidad y tratamiento de datos](#-privacidad-y-tratamiento-de-datos)
- [Arquitectura y stack tecnológico](#-arquitectura-y-stack-tecnológico)
- [Compilación y pruebas locales](#-compilación-y-pruebas-locales)
- [Estado de validación y límites](#-estado-de-validación-y-límites)
- [Documentación técnica](#-documentación-técnica)
- [Contribución y licencia](#-contribución-y-licencia)

---

## ✨ Características principales

| Módulo | Capacidades |
|---|---|
| **Gestión de estudiantes** | Registro manual e importación masiva desde `CSV`, `XLSX` o `XLS`, con actualización inteligente por clave permanente sin perder evaluaciones previas. |
| **Biblioteca PDF y OCR** | Visor integrado, extracción de texto incrustado, reconocimiento óptico de caracteres (OCR) local para documentos escaneados y recorte de fragmentos de hasta 500 palabras. |
| **Evaluación cronometrada** | Temporizador configurable de 1 segundo a 60 minutos con tres modalidades: captura manual, reconocimiento de voz local (si el dispositivo lo soporta) y servicio de voz de Android bajo autorización explícita. |
| **Revisión docente** | Auditoría palabra por palabra para confirmar o ajustar aciertos, omisiones, sustituciones, palabras adicionales y observaciones pedagógicas. |
| **Métricas y evolución** | Cálculo automático de **PPM**, **WCPM** y **precisión**, acompañado de historial individual y seguimiento cronológico del progreso. |
| **Agenda y planificación** | Programación de evaluaciones individuales o grupales con recurrencia semanal, quincenal, mensual o personalizada. |
| **Reportes y exportación** | Generación de informes en **PDF** y **Excel** para listados de estudiantes, resultados detallados, evolución académica y evaluaciones pendientes. |
| **Respaldo portátil** | Exportación e importación de copias lógicas versionadas que empaquetan expedientes, agenda, evaluaciones, fragmentos y documentos PDF. |

---

## 📱 Requisitos del sistema

| Especificación | Detalle |
|---|---|
| **Sistema operativo mínimo** | Android 8.0 Oreo (API 26) |
| **SDK objetivo** | Android 16 (API 36) |
| **Micrófono** | Opcional (el modo manual opera completamente sin él) |
| **Cuenta de usuario** | No requerida |
| **Conexión a internet** | No requerida por la aplicación *(un proveedor externo de voz del sistema puede requerirla)* |
| **Idioma** | Español |

---

## 🚀 Descarga e instalación

La versión estable más reciente es **Lectorómetro v1.0.0**.

<p align="center">
  <a href="https://github.com/PHDevHQ/Lectorometro/releases/latest">
    <img alt="Descargar APK v1.0.0" src="https://img.shields.io/badge/Descargar-Lectorometro--v1.0.0.apk-135F53?style=for-the-badge&logo=android&logoColor=white">
  </a>
</p>

1. Accede a la sección de **[Releases oficiales](https://github.com/PHDevHQ/Lectorometro/releases)**.
2. En la versión **v1.0.0**, despliega la sección **Assets**.
3. Descarga el archivo `Lectorometro-v1.0.0.apk`.
4. Ábrelo en tu dispositivo Android y autoriza la instalación desde orígenes desconocidos si el sistema lo solicita.

### Verificación de integridad (SHA-256)

Antes de instalar, verifica que la suma criptográfica del APK coincida exactamente con la firma de publicación:

```text
bbca0ae41cc86fa99ffa8feea212c3024c5805ffd9a49521f0b06bfc49e08939
