# Compilación y publicación

## Herramientas

- JDK 17; Gradle 8.13; Android Gradle Plugin 8.11.1; Kotlin/Compose Compiler 2.1.21; KSP `2.1.21-2.0.1`. El catálogo fija las versiones. Se comprobaron sus publicaciones y la compatibilidad compilando con el SDK 36.
- Gradle Wrapper 8.13 oficial. SHA-256 del JAR: `81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f`. La distribución está fijada con `distributionSha256Sum` en `gradle/wrapper/gradle-wrapper.properties`.
- SDK plataforma API 36, Build Tools 35.0.0. API de destino 36, mínimo 26. Las dependencias se resuelven de Google Maven y Maven Central; los plugins también pueden resolverse de Gradle Plugin Portal.

## En GitHub Actions

`Build Android APK` se inicia por `push` a `main`/`master`, pull request y `workflow_dispatch`. Usa Ubuntu 24.04, JDK Temurin 17, validación oficial del Wrapper y caché de Gradle. Solo pide `contents: read`. Ejecuta las pruebas JVM de ambos módulos, Lint y `assembleDebug`. Luego verifica que el APK exista, supere 10 000 bytes y sea un ZIP íntegro.

| Artefacto | Contenido | Retención |
| --- | --- | --- |
| `Lectorometro-debug-apk` | `app/build/outputs/apk/debug/app-debug.apk` | 30 días |
| `Lectorometro-pruebas` | Informes de `core` y `app` | 14 días |
| `Lectorometro-lint` | Informes Lint Debug | 14 días |
| `Lectorometro-release-apk` | `app/build/outputs/apk/release/app-release.apk` si se firmó | 30 días |

## Release firmado (opcional)

En **Settings → Secrets and variables → Actions** agregue secretos de repositorio:

- `ANDROID_KEYSTORE_BASE64`: contenido binario del keystore codificado en Base64. La codificación no es cifrado.
- `ANDROID_KEYSTORE_PASSWORD`: contraseña del almacén.
- `ANDROID_KEY_ALIAS`: alias de la clave de publicación.
- `ANDROID_KEY_PASSWORD`: contraseña de esa clave.

Cree y conserve su propia clave de publicación en un almacén bajo su control. Mantenga copias cifradas aparte y reutilice la misma clave y el mismo `applicationId` para actualizar instalaciones. Incremente `versionCode` en futuras versiones. Ejecute manualmente el workflow desde la rama principal con `signed_release` marcado. La clave se descodifica en un archivo temporal; el workflow verifica la firma con `apksigner`. Sin los cuatro secretos, se omite Release y Debug se sigue generando. No suba nunca el keystore, contraseñas o su Base64 al repositorio.

## Compilación local opcional para mantenimiento

No es necesaria para usar el flujo en GitHub. Si ya dispone de SDK y JDK compatibles:

```sh
bash gradlew --no-daemon :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
bash gradlew :app:assembleDebugAndroidTest
bash gradlew :app:connectedDebugAndroidTest  # Con emulador o dispositivo conectado
```

En Windows el equivalente es `gradlew.bat`. No se distribuye `local.properties`. La compilación usa `ANDROID_HOME` o la configuración local de Android Studio. Si la carga web no conserva el permiso ejecutable de `gradlew`, el workflow lo invoca con `bash`, por lo que sigue funcionando.
