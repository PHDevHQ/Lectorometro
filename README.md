# 📖 Lectorómetro

**Evaluación inteligente de fluidez lectora**

Lectorómetro es una aplicación Android gratuita y de código abierto, diseñada para docentes que desean evaluar la velocidad, precisión y progreso lector de sus estudiantes.

Permite importar listados de estudiantes desde Excel y CSV, utilizar documentos PDF como material de lectura, realizar evaluaciones cronometradas con reconocimiento de voz y mantener un historial individual de resultados.

Su objetivo es proporcionar a los docentes una herramienta práctica, accesible y gratuita para facilitar la evaluación de la lectura en el ámbito educativo.

**Repositorio:** [github.com/pablogherreram/Lectorometro](https://github.com/pablogherreram/Lectorometro)

**Información técnica:**
- Plataforma: Android.
- Lenguaje: Kotlin.
- Interfaz: Jetpack Compose + Material 3.
- Application ID: `gt.lectorometro.app`.
- Android mínimo: 8.0 (API 26).
- Idioma: español.
- Licencia: MIT.

---

# ✨ Características principales

### 👨‍🎓 Administración de estudiantes
- Importación de estudiantes desde CSV, XLSX y XLS.
- Registro manual de estudiantes.
- Identificación mediante una clave única.
- Edición y actualización de expedientes.
- Detección de claves duplicadas.
- Historial individual de evaluaciones.

### 📚 Biblioteca de lecturas
- Importación de documentos PDF.
- Visualización de documentos.
- Extracción de texto por páginas.
- OCR local para documentos escaneados.
- Edición del texto extraído.
- Creación de fragmentos de lectura.

### 🎙️ Evaluación lectora
- Cronómetro completamente configurable.
- Reconocimiento de voz en español.
- Seguimiento y alineación de palabras.
- Resaltado del avance de lectura.
- Identificación de posibles errores.
- Revisión y corrección manual por el docente.

### 📊 Estadísticas y seguimiento
- Cálculo de palabras por minuto (PPM).
- Cálculo de palabras correctas por minuto (WCPM).
- Historial individual.
- Gráficas de progreso.
- Planificación semanal, quincenal, mensual o personalizada.
- Control de evaluaciones pendientes y realizadas.

### 📄 Informes y respaldos
- Generación de informes PDF.
- Exportación de resultados a Excel.
- Informes individuales y grupales.
- Copias de seguridad.
- Restauración de expedientes y documentos.

---

# 🚀 Primeros pasos

## 1. Preparar el listado de estudiantes

Antes de utilizar la aplicación, puedes preparar un archivo con los estudiantes de tu grupo.

Lectorómetro permite importar tres formatos:

| Formato | Extensión | Compatibilidad |
|---|---|---|
| CSV | `.csv` | Sí |
| Excel moderno | `.xlsx` | Sí |
| Excel antiguo | `.xls` | Sí |

**Estructura requerida**

El listado debe contener tres columnas fundamentales:

| Columna | Descripción | Obligatorio |
|---|---|---|
| Clave | Identificador único del estudiante | Sí |
| Nombres | Nombres del estudiante | Sí |
| Apellidos | Apellidos del estudiante | Sí |

Se recomienda utilizar estos encabezados exactamente para facilitar la identificación automática y el mapeo de columnas.

### Ejemplo de archivo CSV

Prepara un archivo llamado `Estudiantes.csv` con el siguiente contenido:

```csv
clave,nombres,apellidos
001,Juan,Pérez López
002,María,García Hernández
003,Carlos,Hernández Ruiz
004,Ana,López Morales
005,Pedro,Ramírez Castillo
```

Guarda el archivo preferiblemente con codificación UTF-8 y utilizando comas como separadores.

### Ejemplo de archivo Excel (.xlsx / .xls)

Puedes crear el mismo listado directamente en Microsoft Excel o LibreOffice Calc.

La primera hoja del documento debe contener la tabla:

| Clave | Nombres | Apellidos |
|---|---|---|
| 001 | Juan | Pérez López |
| 002 | María | García Hernández |
| 003 | Carlos | Hernández Ruiz |
| 004 | Ana | López Morales |
| 005 | Pedro | Ramírez Castillo |

**Reglas importantes para preparar el Excel:**

1. La primera fila debe contener los encabezados.
2. Cada fila posterior debe representar a un estudiante.
3. La clave debe ser única para cada estudiante.
4. No combines celdas.
5. No coloques títulos institucionales ni filas decorativas antes de los encabezados.
6. Evita filas vacías entre estudiantes.
7. Mantén la columna Clave con formato de texto para conservar identificadores como `001`, `002` y `003`.
8. Coloca el listado en la primera hoja del libro, ya que esa es la hoja utilizada por el importador.

No es necesario utilizar una plantilla especial de Excel. Basta con respetar esta estructura.

### Importación dentro de Lectorómetro

1. Abre la sección **Estudiantes**.
2. Selecciona la opción de importar.
3. Elige tu archivo CSV, XLSX o XLS.
4. Revisa la asignación de columnas.
5. Comprueba la vista previa.
6. Verifica las claves duplicadas o los registros incompletos.
7. Confirma la importación.

El sistema permite revisar el mapeo antes de incorporar los estudiantes.

**Importante:** si vuelves a importar un estudiante utilizando la misma clave, la actualización no debe eliminar su historial de evaluaciones.

---

## 2. Preparar los documentos PDF de lectura

Lectorómetro permite utilizar documentos PDF como material para evaluar la lectura de los estudiantes.

No necesitas utilizar una plantilla PDF especial. Puedes importar documentos de lectura, textos escolares, cuentos, fragmentos literarios y otros materiales educativos.

### ¿Qué características debe tener el PDF?

Se recomienda lo siguiente:

| Característica | Recomendación |
|---|---|
| Formato | PDF (`.pdf`) |
| Texto | Preferiblemente seleccionable |
| Idioma | Español |
| Orientación | Páginas correctamente orientadas |
| Calidad | Texto legible y bien definido |
| Protección | Preferiblemente sin contraseña |
| Contenido | Texto continuo y en orden de lectura |

### PDF con texto seleccionable

**Es la opción recomendada.**

Son documentos PDF en los que puedes seleccionar palabras con el cursor, como los documentos exportados desde Word, LibreOffice o herramientas similares.

Ventajas:
- Extracción de texto directa.
- Conservación de palabras y puntuación.
- Menor dependencia del reconocimiento óptico de caracteres.
- Preparación más sencilla de los fragmentos de lectura.

### PDF escaneados o imágenes

También puedes utilizar documentos que contengan fotografías o imágenes de páginas impresas.

En este caso, Lectorómetro puede utilizar OCR local para intentar reconocer el texto.

Para obtener mejores resultados:

- Utiliza fotografías nítidas.
- Evita páginas inclinadas.
- Procura que el texto tenga buen contraste.
- Evita imágenes borrosas o con iluminación irregular.
- Comprueba que las páginas estén en el orden correcto.

**Nota:** el OCR puede cometer errores al interpretar letras, palabras, acentos y signos de puntuación. Por eso es recomendable revisar el texto extraído antes de realizar una evaluación.

### Ejemplo del flujo de importación

1. Entra en **Biblioteca**.
2. Selecciona importar documento PDF.
3. Escoge el archivo.
4. Abre el visor.
5. Selecciona el rango de páginas que deseas utilizar.
6. Extrae el texto.
7. Revisa el contenido y corrige posibles errores.
8. Guarda el fragmento de lectura.

No es necesario utilizar todo el documento. Puedes seleccionar únicamente el fragmento que utilizará el estudiante.

**Recomendación:** utiliza textos apropiados para el grado escolar y procura mantener el mismo texto cuando necesites comparar resultados bajo condiciones similares.

---

# ⏱️ 3. Realizar una evaluación lectora

Una vez registrados los estudiantes y preparados los documentos, puedes comenzar las evaluaciones.

### Procedimiento

1. Entra en **Evaluación**.
2. Selecciona al estudiante.
3. Selecciona el documento PDF o fragmento de lectura.
4. Configura la duración mediante minutos y segundos.
5. Selecciona el método de evaluación.
6. Inicia el cronómetro.
7. El estudiante comienza a leer.
8. Al finalizar el tiempo, la aplicación detiene la evaluación.
9. Revisa las palabras reconocidas y las posibles discrepancias.
10. Corrige los errores necesarios y confirma el resultado.

El cronómetro utiliza el tiempo real transcurrido para realizar los cálculos.

### Indicadores de lectura

Lectorómetro contempla dos indicadores principales:

**PPM — Palabras por minuto**

Mide la velocidad lectora.

```text
PPM = (Palabras intentadas / Segundos) × 60
```

**WCPM — Words Correct Per Minute**

Mide las palabras correctas por minuto.

```text
WCPM = (Palabras correctas / Segundos) × 60
```

Ejemplo:

| Indicador | Resultado |
|---|---:|
| Duración | 60 segundos |
| Palabras intentadas | 105 |
| Palabras correctas | 100 |
| Errores | 5 |
| PPM | 105 |
| WCPM | 100 |

Los resultados obtenidos mediante reconocimiento de voz deben revisarse antes de confirmarlos, ya que los motores de reconocimiento pueden interpretar incorrectamente algunas palabras.

---

# 📈 4. Seguimiento del progreso académico

Cada estudiante dispone de un expediente individual donde se conservan sus evaluaciones.

Puedes consultar:

- Fecha de evaluación.
- Texto utilizado.
- Tiempo de lectura.
- Palabras intentadas.
- Palabras correctas.
- Errores.
- PPM.
- WCPM.
- Evolución histórica.

### Planificación

El docente puede establecer la frecuencia con la que desea evaluar a sus estudiantes:

- Semanalmente.
- Cada dos semanas.
- Mensualmente.
- Mediante intervalos personalizados.

La aplicación permite gestionar las evaluaciones de todo un grupo o de estudiantes individuales.

Las evaluaciones pendientes, atrasadas y realizadas se administran separadamente.

---

# 📑 5. Informes y exportación de resultados

Lectorómetro permite generar informes para consultar y conservar los resultados obtenidos.

### Informes PDF

Orientados a consulta, impresión y distribución.

Pueden incluir:
- Información del estudiante.
- Resultados de las evaluaciones.
- Fechas.
- Evolución lectora.
- Estadísticas del período.

### Archivos Excel

Orientados al análisis y administración de los resultados.

Permiten conservar y trabajar con los datos exportados desde la aplicación.

Los archivos generados se guardan mediante el selector de documentos de Android.

---

# 🔐 6. Privacidad y almacenamiento

Lectorómetro está diseñado para funcionar con almacenamiento local.

- No requiere cuentas de usuario.
- No incorpora publicidad.
- No mantiene un servidor externo de expedientes.
- No incorpora telemetría añadida.
- No guarda grabaciones de voz.
- Los documentos se almacenan en el espacio privado de la aplicación.
- Permite realizar copias de seguridad y restaurar información.

### Reconocimiento de voz

El reconocimiento local utiliza la API disponible en el dispositivo Android cuando está habilitada.

El servicio de reconocimiento general puede procesar audio fuera del dispositivo. Solo se utiliza con consentimiento explícito del evaluador.

El modo de revisión manual no necesita acceder al micrófono.

**Importante:** los informes y archivos exportados no están cifrados automáticamente. Se recomienda utilizar destinos seguros para almacenar los expedientes, especialmente cuando contienen información de menores.

El docente o la institución es responsable de obtener las autorizaciones necesarias para el tratamiento de datos de los estudiantes.

---

# 🛠️ 7. Información técnica

El proyecto utiliza una arquitectura modular basada en Kotlin.

| Directorio | Descripción |
|---|---|
| `app/` | Aplicación Android, Jetpack Compose y componentes de interfaz |
| `core/` | Lógica central, validaciones, cronómetro, alineación e importación |
| `app/schemas/` | Esquemas y migraciones de Room |
| `gradle/` | Gradle Wrapper y configuración de dependencias |
| `docs/` | Documentación técnica y procedimientos |
| `.github/workflows/` | Automatización de compilación |

### Tecnologías principales

- Kotlin.
- Jetpack Compose.
- Material 3.
- Room / SQLite.
- WorkManager.
- Android PDF Renderer.
- PDFBox-Android.
- ML Kit OCR.
- Apache POI.
- GitHub Actions.
- Gradle.

---

# ☁️ 8. Compilar la aplicación mediante GitHub Actions

Una de las características del proyecto es que no necesitas instalar Android Studio, Java ni Android SDK para generar el APK mediante el flujo automatizado.

El repositorio incluye:

`.github/workflows/build-apk.yml`

### Generar una compilación

1. Abre el repositorio en GitHub.
2. Entra en la pestaña **Actions**.
3. Selecciona **Build Android APK**.
4. Pulsa **Run workflow**.
5. Espera a que termine la compilación.
6. Abre la ejecución correspondiente.
7. Descarga el artefacto `Lectorometro-debug-apk`.

El resultado contiene:

`app-debug.apk`

### Compilaciones Release

El workflow también contempla generar un APK Release firmado.

Para ello es necesario configurar los secretos de firma en GitHub Actions.

Consulta [COMPILACION.md](COMPILACION.md) para obtener las instrucciones.

---

# 📚 9. Documentación adicional

- [SUBIR_A_GITHUB.md](SUBIR_A_GITHUB.md) — Subir el proyecto y descargar el APK.
- [COMPILACION.md](COMPILACION.md) — Compilación, automatización y firma.
- [ARQUITECTURA.md](ARQUITECTURA.md) — Arquitectura y fórmulas.
- [PRUEBAS.md](PRUEBAS.md) — Pruebas y verificaciones.
- [LIMITACIONES.md](LIMITACIONES.md) — Limitaciones conocidas y validaciones pendientes.

---

# ❤️ 10. Código abierto

Lectorómetro es un proyecto independiente, gratuito y de código abierto.

Su propósito es proporcionar herramientas tecnológicas accesibles a docentes y comunidades educativas, facilitando la evaluación y el seguimiento de la fluidez lectora.

Puedes consultar, utilizar, estudiar, modificar y distribuir el código de acuerdo con los términos de la licencia MIT.

**Repositorio oficial:**

https://github.com/pablogherreram/Lectorometro

**Licencia:** MIT.

---

*Lectorómetro — Herramientas gratuitas para medir, comprender y mejorar la fluidez lectora.*
