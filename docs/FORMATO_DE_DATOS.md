# Datos y planificación

## Ejemplo sin datos reales

```csv
Clave,Nombres,Apellidos,Grado,Sección,Grupo,Observaciones
FIC-001,Nombre de prueba,Apellido ficticio,3,A,Grupo A,Fila de ejemplo
```

Use una clave distinta por estudiante; confirme las columnas asignadas antes de guardar. Si la misma clave aparece dos veces en el archivo, corrija todas las incidencias y vuelva a importarlo. Si aparece en el sistema, decida si quiere actualizar o ignorar claves existentes. Importar un listado no elimina las fichas que no venían en él.

## Exportación

Los informes de tipo **estudiantes** exportan un padrón actual (el período no reconstruye estados históricos del padrón). Para evaluaciones individuales, cronología, historial, resultados grupales y agenda, las fechas son inclusivas y se calculan en el huso horario del dispositivo. Un XLSX exportado es una hoja con números como celdas numéricas y texto como datos, nunca como fórmula.

## Respaldo

Conserve periódicamente copias separadas. «Restaurar» importa el conjunto completo del respaldo, no fusiona dos aulas. Antes de actualizar el APK o moverlo a otro dispositivo, guarde un respaldo y compruebe que está accesible desde el nuevo equipo. No publique respaldos en su repositorio GitHub.
