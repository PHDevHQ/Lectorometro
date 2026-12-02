# Validación del proyecto

## Resultados obtenidos

| Comprobación | Resultado |
| --- | --- |
| `:core:test` | 13 pruebas JVM ejecutadas, 0 fallos, 0 omitidas |
| `:app:testDebugUnitTest` | 3 pruebas JVM ejecutadas, 0 fallos, 0 omitidas |
| `:app:lintDebug` | Sin errores. Quedan avisos de versiones más recientes y del componente criptográfico transitivo de PDFBox. La aplicación no configura conexiones TLS ni tiene permiso `INTERNET`. |
| `:app:assembleDebug` | APK Debug generado y verificado como archivo ZIP y como APK firmado. No se incluye el binario en el ZIP fuente. |
| `:app:assembleDebugAndroidTest` | APK de instrumentación compilado. Las pruebas instrumentadas no se ejecutaron: no había dispositivo ni emulador operativo. |
| SQLite en el entorno de compilación | Se aplicó el SQL de la migración v1→v2 a un esquema exportado. El historial permaneció, SQLite rechazó una referencia inválida y el esquema resultante coincidió con v2 en columnas, índices y relaciones. No sustituye la prueba Room en Android. |
| Workflow | `actionlint` no encontró errores. No se ejecutó en GitHub; falta comprobarlo al cargar el repositorio propio. |
| Release firmado | Configurado; no se probó con secretos de un repositorio ni con una clave de publicación del usuario. |

La compilación usó JDK 17, Android SDK 36 y el Gradle Wrapper oficial del proyecto. Se emplearon espejos locales para resolver artefactos oficiales debido a restricciones de red del entorno; esos espejos no están configurados en los archivos entregados. El workflow resuelve de los repositorios declarados.

## Cobertura

- JVM: fórmulas y redondeo, tiempo fraccionario, cronómetro y límites, parciales/finales, alineación y discrepancias, importación CSV/XLS/XLSX, encabezados/asignación manual/duplicados, datos de informes y escritura de Excel.
- Instrumentación incluida: migración Room, referencias, actualización sin pérdida de historial, agenda mensual, restauración y reversión de respaldo incompleto, PDF y navegación básica en Compose.
- No se ha validado en hardware el reconocimiento de voz en español, el OCR sobre escaneos reales ni la entrega de recordatorios con restricciones de batería. Consulte [LIMITACIONES.md](LIMITACIONES.md) antes de desplegar con datos reales.
