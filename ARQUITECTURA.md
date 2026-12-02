# Arquitectura

## Capas

- **Compose (`app/ui`)**: siete secciones Material 3, estados vacíos, navegación con menú y accesos, selección de archivos por SAF, formularios y confirmaciones.
- **ViewModel (`SchoolModel`)**: coordina el estado observable de Room, la sesión de cronómetro, resultados de voz provisionales, revisión y operaciones de archivos; las tareas de lectura y exportación salen del hilo de interfaz.
- **Repositorio y Room (`app/data`)**: los estudiantes usan una clave primaria permanente; las relaciones con documentos, evaluaciones, planes y citas se validan por claves foráneas. `@Upsert` actualiza sin borrar/insertar registros existentes. Cada evaluación se agrega como una fila nueva. Se guardan tiempo, texto, título, marcas y métricas revisadas; eliminar un PDF borra la copia y los fragmentos, pero conserva la referencia histórica.
- **Adaptadores (`app/platform`)**: `PdfRenderer` representa páginas, PDFBox extrae texto incrustado, ML Kit OCR interpreta imágenes; son procesos separados. `VoiceProvider` expone eventos parciales, finales y errores; `AndroidVoice` adapta tanto el servicio local como el general de Android. `ReminderWorker` expande calendarios sin alarmas exactas.
- **Dominio (`core`)**: CSV UTF-8 con separador detectado, XLSX estructurado, XLS legado, mapeo y validación; reloj monotónico inyectable, alineación por edición y métricas.

## Evaluaciones

El límite se mide con `SystemClock.elapsedRealtime()`. La actualización visual no gobierna el resultado. Si se agota el tiempo, se guarda para revisión la evidencia disponible hasta el límite, no eventos tardíos. Una salida al segundo plano finaliza la captura y deja abierta la revisión en memoria. Guardar confirma manualmente un resultado; descartar no modifica Room.

El alineador compara la transcripción con un **prefijo** del fragmento por distancia de edición, favorece coincidencias exactas normalizadas y separa sustituciones, posibles omisiones y palabras adicionales. Un sufijo no leído no se cuenta como omisión. Los parciales reemplazan el anterior del mismo segmento y solo una devolución final se agrega por segmento. Se ignoran las diferencias de acentos agudos y mayúsculas, no la diferencia entre `n` y `ñ`. No se guardan ni se reproducen grabaciones.

- **Intentadas** = correctas + omisiones marcadas + sustituciones + adicionales confirmadas.
- **Errores** = intentadas − correctas.
- **PPM** = intentadas × 60 000 / milisegundos efectivos.
- **WCPM** = correctas × 60 000 / milisegundos efectivos.
- **Precisión** = correctas × 100 / intentadas (0 si no hay intentos).

Los resultados se redondean a **dos decimales, HALF_UP**. Los informes grupales promedian las evaluaciones registradas, no la lista de inscritos. La evolución calcula variaciones por estudiante dentro del período elegido.

## Agenda y respaldos

Una cita pertenece a un plan y estudiante para una fecha de calendario; no es un resultado. Al iniciar desde Seguimiento, el docente puede vincular o desvincular esa cita. Solo guardar una evaluación vinculada cierra la cita, con un índice único para no cerrarla dos veces. Trabajo periódico aproximado cada 12 h y expansión al regresar a la app o editar reglas. Se generan fechas dentro de los 60 días anteriores y 35 siguientes, o la siguiente fecha si queda más lejos. Las citas ya generadas se conservan; cancelar la regla retira las pendientes. El ritmo mensual usa el día de anclaje o el último del mes.

SQLite v2 tiene migración aditiva desde v1. El respaldo es un ZIP lógico versionado con filas JSON por tabla, incluyendo fragmentos binarios del PDF. Se restaura en una transacción que verifica referencias, coherencia de métricas, secuencia de partes del PDF e integridad SQLite. Una restauración válida reemplaza el contenido; una inválida revierte los cambios. Las preferencias locales (notificaciones e idioma) no se incluyen.
