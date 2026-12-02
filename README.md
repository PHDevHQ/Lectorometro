# Lectorómetro

Aplicación Android de uso docente para registrar fluidez lectora en español. Funciona con expedientes locales y permite compilar el APK en GitHub sin que el docente instale Android Studio ni el SDK en su computadora.

**Paquete:** `gt.lectorometro.app` · **Android mínimo:** 8.0 (API 26) · **Idioma:** español

## Recorrido

1. En **Estudiantes**, registre una ficha o importe la primera hoja de un CSV, XLSX o XLS. Revise el mapeo, las claves repetidas y la vista previa. Las actualizaciones no eliminan evaluaciones.
2. En **Biblioteca**, importe un PDF, utilice el visor o extraiga texto por rango de páginas. Si una página no tiene texto, puede habilitar OCR local. Ajuste el texto editable y guárdelo como fragmento.
3. En **Evaluación**, seleccione estudiante, PDF, fragmento, minutos y segundos. Puede usar voz local, revisión manual o el servicio del dispositivo con consentimiento. Al terminar, revise las palabras y confirme los resultados.
4. En el **expediente** de cada estudiante se conserva el historial y se muestra la evolución reciente. **Seguimiento** gestiona recurrencias por grupo y por persona, citas pendientes, atrasadas y realizadas.
5. En **Informes**, seleccione tipo, estudiante/grupo y período. Guarde PDF o XLSX a través del selector de archivos. En **Configuración** puede guardar o restaurar un respaldo con PDF incluidos.

## Código y dependencias

- `app/`: Android, Compose Material 3, ViewModel, Room/SQLite, WorkManager y adaptadores para documentos, OCR y voz.
- `core/`: JVM/Kotlin; cronómetro, alineación, validación, importación de tablas y escritura XLSX. Utiliza Apache POI HSSF para XLS binario.
- `app/schemas/`: esquemas Room v1 y v2. El repositorio incluye la migración aditiva sin borrado.
- `gradle/libs.versions.toml`: catálogo de dependencias. Visor con `PdfRenderer`, extracción con PDFBox-Android y OCR latino ML Kit con modelo incluido.
- `.github/workflows/build-apk.yml`: GitHub Actions con validación de Wrapper, pruebas, Lint, Debug y firma Release opcional.
- `docs/`: guía de datos, inventario y procedimiento de verificación.

## Privacidad

No hay cuentas, servidor de expedientes, publicidad ni telemetría añadida. El modo manual no accede al micrófono. La voz local usa la API de reconocimiento en dispositivo cuando Android la expone. El proveedor de voz general solo se invoca tras consentimiento explícito para la evaluación y puede procesar audio fuera del teléfono. No se guardan grabaciones. Los documentos quedan en el almacenamiento privado de la aplicación. Los archivos exportados no se cifran; elija un destino de confianza, especialmente si el selector muestra una unidad en la nube. La organización es responsable de las autorizaciones aplicables al manejo de datos de menores.

## Dónde consultar

- [Subir a GitHub y descargar el APK](SUBIR_A_GITHUB.md)
- [Compilación y firma](COMPILACION.md)
- [Arquitectura y fórmulas](ARQUITECTURA.md)
- [Pruebas ejecutadas](PRUEBAS.md)
- [Limitaciones y revisión en dispositivo](LIMITACIONES.md)
