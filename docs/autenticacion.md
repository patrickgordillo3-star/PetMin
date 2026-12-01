# Cuentas de PetMin

PetMin utiliza Firebase Authentication para iniciar sesión, crear cuentas por correo y contraseña, recuperar el acceso mediante correo y conservar la sesión con el SDK oficial. La cuenta la administra una persona adulta. No se crean usuarios simulados ni se guardan contraseñas en Room, preferencias o archivos propios de la app.

## Configuración

La aplicación Android registrada es `com.tecsup.petmin` y el proyecto configurado localmente es `petmin-eb99b`. `app/google-services.json` permanece excluido de Git. No compartir archivos de cuentas de servicio ni claves privadas para esta integración: el cliente Android usa la configuración de aplicación de Firebase.

En Firebase Console, Authentication debe estar inicializado y el proveedor **Correo electrónico/contraseña** habilitado. La consulta pública al servicio respondió inicialmente `CONFIGURATION_NOT_FOUND`; después de que el usuario habilitó Authentication, respondió correctamente para el número de proyecto `192680153136`. La consulta no crea cuentas ni comprueba contraseñas. No demuestra por sí sola un registro o inicio de sesión de extremo a extremo.

La configuración Gradle usa una sola declaración de Google Services y Firebase BoM 34.7.0, compatible con el Kotlin 2.2 del proyecto. La primera compilación con BoM 35.2.0 detectó metadatos Kotlin 2.4 incompatibles. Se conservó el compilador del proyecto. Se utilizan los módulos principales del SDK, sin las antiguas dependencias KTX ni Analytics.

Si falta `google-services.json`, el proyecto puede compilar y muestra un error explícito de configuración; no simula que una cuenta esté conectada. Las llamadas Firebase requieren Internet para registrar, iniciar sesión por primera vez o solicitar un correo de recuperación.

Referencias: [configuración Android](https://firebase.google.com/docs/android/setup), [correo y contraseña](https://firebase.google.com/docs/auth/android/password-auth) y [versiones del SDK](https://firebase.google.com/support/release-notes/android).

## Uso

1. Al abrir PetMin, iniciar sesión o tocar **Soy nuevo · Crear cuenta**.
2. El registro requiere un correo válido, contraseña de al menos ocho caracteres y confirmación coincidente. Firebase también aplica la política del proyecto.
3. **Olvidé mi contraseña** solicita al servicio un enlace. La pantalla usa un mensaje genérico para no confirmar si un correo tiene cuenta.
4. El icono de persona de la cabecera abre **Cuenta de la familia**, con el correo y **Cerrar sesión**. Se bloquea el cierre manual durante el guardado de la misión o una operación MQTT en curso.

No hay acceso como invitado ni un botón que salte la autenticación. Las notificaciones y el widget abren el mismo acceso protegido. No se implementó acceso con Google, sincronización en la nube de Room, eliminación de cuenta ni un sistema de roles verificados.

## Datos locales y dispositivo

- Los datos de mascotas, comidas, retos y puntos siguen siendo locales. Autenticarse desde otro teléfono no los copia automáticamente: Firebase Authentication identifica cuentas, no sincroniza Room.
- La primera cuenta autenticada conserva la base `petmin.db` si ya existía. La pantalla avisa de esta vinculación antes de entrar. Esa base queda asociada a su UID.
- Otras cuentas usan bases independientes, con nombres derivados del hash del UID. La sesión cerrada usa un espacio vacío distinto; las migraciones de Room existentes se conservan sin borrado destructivo.
- Los ViewModels de cada cuenta conservan el progreso durante la recreación de Activity, pero se eliminan al cerrar o cambiar sesión. Esto también cierra la conexión MQTT anterior y descarta las conversaciones en memoria.
- Las credenciales MQTT continúan cifradas con Android Keystore, ahora en archivos por cuenta. La cuenta que hereda la base anterior conserva también su archivo MQTT anterior. Firebase no concede por sí solo acceso al broker ni al ESP32.
- Los identificadores de alarmas, sus marcas de entrega y sus enlaces de apertura están asociados a la cuenta. Al cambiar sesión se cancelan los avisos locales anteriores. Un enlace de otra cuenta no inicia su misión.
- El widget observa la cuenta activa y oculta sus comidas al cerrar sesión. Iniciar sesión vuelve a programar los avisos locales de esa cuenta mediante el flujo existente.
- Cerrar sesión no borra ni cambia el plan ya confirmado en el ESP32 y no envía una apertura, cierre ni resincronización física. El control por reto mantiene sus validaciones anteriores.

## Archivos de esta implementación

- Gradle: `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`.
- Datos: `data/auth/AuthRepository.kt`, `FirebaseAuthRepository.kt`, `AccountStorage.kt`, `AccountStorageNames.kt`; selección de base en `data/PetMinDatabase.kt`.
- Presentación: `viewmodel/AuthViewModel.kt`, `ui/auth/AuthenticationGate.kt`, `ui/auth/AuthenticationScreen.kt` y `MainActivity.kt`.
- Integraciones: `data/esp32/MqttCredentialStore.kt`, `data/FeedingReminderDeliveryStore.kt`, `data/PetMinReminderScheduler.kt`, `widget/WidgetMealRepository.kt`, `widget/PetMinHomeWidget.kt`.
- Pruebas: `AuthViewModelTest.kt`, `AccountStorageNamesTest.kt`, `AuthenticationScreenTest.kt` y ajustes de `PetMinNavigationTest.kt` y `FeedingReminderDeliveryStoreTest.kt`.
- Documentación: este archivo y `README.md`.

## Verificación y límites

Verificación de esta entrega: `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --max-workers=1 --no-configuration-cache`, correcta. Se ejecutaron 170 pruebas unitarias, sin fallos ni errores; lint terminó con 0 errores y 32 advertencias. El APK principal y el instrumentado compilaron. La ejecución en serie completó el análisis después de cancelar una ejecución en paralelo que estaba tardando de forma excesiva. `git diff --check` no detectó errores de formato y `google-services.json` sigue ignorado por Git.

No había teléfono ni emulador conectado por ADB. No se ejecutaron las pruebas instrumentadas ni se registraron usuarios reales durante esta entrega. La comprobación de red fue de solo lectura sobre la configuración pública de Authentication.

Las pruebas unitarias usan un repositorio de prueba que no se conecta a Firebase. Comprueban validación, registro, acceso, errores de red, recuperación, bloqueo de envíos repetidos, restauración, cierre de sesión, eliminación de ViewModels y separación de nombres de bases por UID. Las pruebas instrumentadas de la pantalla no crean usuarios ni envían correos; las pruebas de navegación posteriores requieren una cuenta de prueba previamente autenticada y se omiten si falta esa condición.

Para verificar el servicio real, una persona adulta debe registrar una cuenta propia en la app, cerrar sesión, volver a entrar, reiniciar la app y probar la recuperación del correo. Comprobar también que una segunda cuenta no vea sus mascotas, comidas o puntos, y que el widget se oculte al cerrar sesión. No usar credenciales reales en comandos de prueba ni adjuntarlas a informes.
