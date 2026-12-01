# Cuentas de PetMin

PetMin utiliza Firebase Authentication para iniciar sesión, crear cuentas por correo y contraseña, recuperar el acceso mediante correo y conservar la sesión con el SDK oficial. La cuenta la administra una persona adulta. No se crean usuarios simulados ni se guardan contraseñas en Room, preferencias o archivos propios de la app.

## Configuración

La aplicación Android registrada es `com.tecsup.petmin` y el proyecto de Firebase es `petmin-eb99b`. El repositorio incluye `app/google-services.json` para que una descarga o clonación incorpore la misma configuración Android. Firebase documenta que este archivo contiene identificadores de cliente no secretos; no es una cuenta de servicio y no concede permisos administrativos. Solo se permite versionar este archivo de cliente: contraseñas, cuentas de servicio, tokens administrativos y claves privadas siguen fuera de Git.

En Firebase Console, Authentication debe estar inicializado y el proveedor **Correo electrónico/contraseña** habilitado. La consulta pública al servicio respondió inicialmente `CONFIGURATION_NOT_FOUND`; después de que el usuario habilitó Authentication, respondió correctamente para el número de proyecto `192680153136`. La consulta no crea cuentas ni comprueba contraseñas. No demuestra por sí sola un registro o inicio de sesión de extremo a extremo.

La configuración Gradle usa una sola declaración de Google Services y Firebase BoM 34.7.0, compatible con el Kotlin 2.2 del proyecto. La primera compilación con BoM 35.2.0 detectó metadatos Kotlin 2.4 incompatibles. Se conservó el compilador del proyecto. Se utilizan los módulos principales del SDK, sin las antiguas dependencias KTX ni Analytics.

El plugin Google Services se aplica siempre. Si falta `app/google-services.json`, la compilación falla con un mensaje explícito en vez de generar un APK sin Firebase. `python tools/validation/check_firebase_config.py` comprueba el proyecto, el paquete Android y la ausencia de campos administrativos antes de publicar. Las llamadas Firebase requieren Internet para registrar, iniciar sesión por primera vez o solicitar un correo de recuperación.

La versión 1.1.0 (versionCode 2) incorpora esta configuración y la mejora del registro. Los APK antiguos no se actualizan por cambiar el repositorio: hay que instalar el APK de la nueva versión en GitHub Releases. Los perfiles, horarios y progreso siguen siendo locales por cuenta; Firebase Authentication no los sincroniza ni configura automáticamente la conexión MQTT. Las actualizaciones requieren la misma firma que la instalación existente; no se debe desinstalar la app como método de actualización si se quieren conservar sus datos.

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

## Mejora del registro y recuperación de sesión

La pantalla inicial ofrece accesos visibles a **Iniciar sesión** y **Crear cuenta**. El registro explica la contraseña mínima y permite avanzar y enviar el formulario desde el teclado, con autocorrección y mayúsculas automáticas desactivadas. Se aclara que crear una cuenta y aprender no requiere tener un dispensador. Firebase sigue siendo el servicio real de cuentas; iniciar sesión no configura MQTT ni vincula automáticamente una placa.

Si Firebase autentica a la persona pero falla la preparación de sus datos locales, aparece **Reintentar acceso**. Ese reintento vuelve a preparar la sesión actual, sin crear otra cuenta ni volver a enviar sus credenciales. La pantalla principal permanece oculta hasta que los datos de la cuenta estén preparados; se siguen observando los cambios de cuenta después de un fallo. Las entradas demasiado largas se rechazan en lugar de truncar silenciosamente una contraseña o un correo a un valor válido diferente.

El aviso sobre conservar datos anteriores se muestra solo si hay una base local antigua sin cuenta vinculada. Las instalaciones nuevas reciben una explicación de conservación de sesión. Los mensajes del servicio distinguen registro, acceso y recuperación. Los errores de red o configuración siguen siendo errores reales y se muestran en español.

Archivos de esta mejora: `ui/auth/AuthenticationScreen.kt`, `ui/auth/AuthenticationGate.kt`, `viewmodel/AuthViewModel.kt`, `data/auth/FirebaseAuthRepository.kt`, `AuthViewModelTest.kt`, `AuthenticationScreenTest.kt` y este documento. Al cerrar sesión se vuelve al formulario de acceso, incluso si la cuenta se creó desde el formulario de registro.

## Archivos de esta implementación

- Gradle: `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`.
- Datos: `data/auth/AuthRepository.kt`, `FirebaseAuthRepository.kt`, `AccountStorage.kt`, `AccountStorageNames.kt`; selección de base en `data/PetMinDatabase.kt`.
- Presentación: `viewmodel/AuthViewModel.kt`, `ui/auth/AuthenticationGate.kt`, `ui/auth/AuthenticationScreen.kt` y `MainActivity.kt`.
- Integraciones: `data/esp32/MqttCredentialStore.kt`, `data/FeedingReminderDeliveryStore.kt`, `data/PetMinReminderScheduler.kt`, `widget/WidgetMealRepository.kt`, `widget/PetMinHomeWidget.kt`.
- Pruebas: `AuthViewModelTest.kt`, `AccountStorageNamesTest.kt`, `AuthenticationScreenTest.kt` y ajustes de `PetMinNavigationTest.kt` y `FeedingReminderDeliveryStoreTest.kt`.
- Documentación: este archivo y `README.md`.

## Verificación y límites

Verificación de la versión 1.1.0 del 1 de diciembre de 2026: se exportó una copia limpia del índice revisado, sin los cambios pendientes ajenos a esta entrega. `:app:processDebugGoogleServices :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` terminó correctamente: 198 pruebas unitarias, incluidas 12 de `AuthViewModelTest`, sin fallos ni errores. Lint finalizó sin errores después de corregir la ruta del SDK en el archivo local de esa copia y regenerar su análisis. El APK principal y el instrumentado compilaron. Se comprobó dentro del APK la versión 1.1.0, versionCode 2 y los recursos reales de Firebase; su certificado de firma coincide con el APK local anterior. No se crean usuarios reales durante estas pruebas.

El validador aceptó la configuración Android del proyecto y rechazó tres casos incorrectos (otro proyecto, cliente Android ausente y clave privada). También se retiró temporalmente el JSON solo en la copia de prueba para confirmar que Gradle falla con un mensaje explícito; se restauró inmediatamente. `git diff --check` no detectó errores de formato. No se versionaron contraseñas, archivos de cuenta de servicio ni claves de firma.

No había teléfono ni emulador conectado por ADB. No se ejecutaron las pruebas instrumentadas ni se registraron usuarios reales durante esta entrega. La comprobación de red fue de solo lectura sobre la configuración pública de Authentication.

Las pruebas unitarias usan un repositorio de prueba que no se conecta a Firebase. Comprueban validación, registro, acceso, errores de red, recuperación, bloqueo de envíos repetidos, restauración, cierre de sesión, eliminación de ViewModels y separación de nombres de bases por UID. Las pruebas instrumentadas de la pantalla no crean usuarios ni envían correos; las pruebas de navegación posteriores requieren una cuenta de prueba previamente autenticada y se omiten si falta esa condición.

Para verificar el servicio real, una persona adulta debe registrar una cuenta propia en la app, cerrar sesión, volver a entrar, reiniciar la app y probar la recuperación del correo. Comprobar también que una segunda cuenta no vea sus mascotas, comidas o puntos, y que el widget se oculte al cerrar sesión. No usar credenciales reales en comandos de prueba ni adjuntarlas a informes.
