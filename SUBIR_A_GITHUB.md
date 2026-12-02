# Subir a GitHub y obtener el APK

## Desde el navegador

1. En GitHub, seleccione **New repository**. Asigne un nombre (por ejemplo `Lectorometro`) y la privacidad deseada. No agregue README, licencia ni `.gitignore` en el asistente. Cree el repositorio vacío.
2. Extraiga `Lectorometro_GitHub_Ready.zip`. La raíz real es **el contenido** de `Lectorometro/`: en ese nivel están `settings.gradle.kts`, `gradlew`, `app/`, `core/` y `.github/`. No cargue el ZIP ni cree otro nivel `Lectorometro/` dentro del repositorio.
3. En el repositorio vacío pulse **uploading an existing file**. En repositorios con algún commit use **Add file → Upload files**. Abra la carpeta extraída, active «mostrar archivos ocultos» en el explorador e incluya todos sus elementos, sin aplanar carpetas. Arrastre carpetas y archivos al área de carga, revise sus rutas y pulse **Commit changes**. Si el navegador limita la cantidad de archivos, repita por lotes o use GitHub Desktop.
4. Abra la pestaña **Code** de la rama principal (`main`, o `master`) y compruebe estas rutas: `app/build.gradle.kts`, `core/build.gradle.kts`, `gradle/wrapper/gradle-wrapper.jar`, `.gitignore` y **`.github/workflows/build-apk.yml`**. Algunos navegadores omiten ocultos al arrastrar. Para recuperar el workflow, use **Add file → Create new file**, escriba `.github/workflows/build-apk.yml` en el campo de nombre, pegue el contenido del workflow **ya incluido en el ZIP** y confirme el commit en la rama principal. Si faltan otros archivos ocultos o rutas, es preferible GitHub Desktop. No copie y pegue el código de la app.
5. En **Actions** permita la ejecución si GitHub lo pide. Seleccione **Build Android APK → Run workflow**, elija la rama principal y deje desmarcada la firma Release para la primera ejecución. Alternativamente, el push que cargó el proyecto suele iniciar la compilación automáticamente.
6. Abra la ejecución terminada. En **Artifacts**, descargue **Lectorometro-debug-apk**. GitHub entrega ese artefacto comprimido; extráigalo para obtener `app-debug.apk`. Si el trabajo falla, consulte el primer paso fallido en Actions y los artefactos de pruebas o Lint, si están disponibles.
7. Transfiera `app-debug.apk` a un dispositivo Android 8.0 o superior e instálelo. Android puede pedir permiso para instalar desde la aplicación que abre el APK. Si una actualización Debug firmada por otro runner no instala encima, haga respaldo antes de desinstalar, instale la nueva y restaure. Para conservar una firma de publicación, utilice el APK Release firmado.

## Alternativa: GitHub Desktop

1. Cree el repositorio vacío como en el paso 1. Abra GitHub Desktop y elija **File → Clone repository**; seleccione el repositorio nuevo y una carpeta de destino distinta de la carpeta extraída.
2. Abra ambas carpetas. Copie al clon **todos los contenidos** de la raíz extraída, incluyendo `.github/` y `.gitignore`, sin sustituir la carpeta `.git/` creada por Desktop.
3. En **Changes**, compruebe que `.github/workflows/build-apk.yml` aparece entre los archivos. Escriba un resumen de commit y pulse **Commit to main**; después **Push origin** o **Publish branch**.
4. Regrese al navegador y continúe en **Actions**. No necesita Android Studio, JDK, Gradle ni Android SDK en su computadora para este método.
