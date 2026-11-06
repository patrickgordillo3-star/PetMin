# Revisión de errores de la integración

## Errores corregidos

1. Reiniciar el juego conservaba `missionSaveError`. Después de un fallo Room, la primera respuesta del juego libre podía ser correcta pero `nextQuizQuestion` rechazaba avanzar por un error de la misión anterior. Se confirmó con la prueba `restartingAfterSaveErrorDoesNotBlockFreeQuiz`: falló antes de corregir y pasó después. El reinicio limpia el error anterior. El estado de guardado se libera en `finally` y las cancelaciones no se convierten en errores de Room.
2. Los fallos MQTT se mostraban siempre como un error genérico. Se agregó `MqttDiagnostics` para diferenciar rechazo de acceso, DNS, TLS, timeout y conexión rechazada sin mostrar contraseñas ni mensajes externos. El rechazo `not authorised` mostrado anteriormente en el registro del servidor continúa siendo una cuestión de credenciales/permisos del broker; no se modificó su contraseña en esta revisión.
3. El cliente ignoraba la respuesta SUBACK del broker. Ahora valida todos los QoS concedidos y requiere suscripciones confirmadas antes de habilitar una orden del servo. Una suscripción rechazada o incompleta se informa en pantalla. Esto no sustituye la verificación de las ACL: un broker puede aceptar la suscripción y filtrar mensajes por sus reglas de lectura.
4. Una notificación podía consumirse y marcarse como abierta mientras `startMission` ignoraba la solicitud por otra misión ocupada. La notificación ahora espera a que terminen el guardado y la operación anterior antes de cargar el cuestionario; no pierde esa solicitud ni reenvía la orden anterior.

## Archivos modificados en esta revisión

Producción, bajo `app/src/main/java/com/tecsup/petmin/`:

- `MainActivity.kt`.
- `viewmodel/LearnViewModel.kt`.
- `viewmodel/MqttViewModel.kt`.
- `data/esp32/PetMinMqttMonitor.kt`.
- `data/esp32/MqttDiagnostics.kt` (nuevo).

Pruebas:

- `app/src/test/java/com/tecsup/petmin/data/MealServoRepositoryTest.kt`.
- `app/src/test/java/com/tecsup/petmin/viewmodel/MqttViewModelTest.kt`.
- `app/src/test/java/com/tecsup/petmin/data/esp32/MqttDiagnosticsTest.kt` (nuevo).

Documentación: este archivo y `docs/juego-servo.md`. Se mantuvieron los demás cambios existentes del proyecto. No se modificaron Room, su esquema, el firmware, las ACL ni las credenciales del servidor.

## Verificación

La suite unitaria incluye 71 pruebas, cero fallos y cero errores después de las correcciones. Se ejecutan también compilación debug, Lint y compilación del APK de pruebas instrumentadas. Sin teléfono conectado en esta revisión: no se repitieron las pruebas instrumentadas ni se enviaron órdenes físicas al servo.

Referencias del cliente MQTT: [códigos de error de Paho](https://eclipse.dev/paho/files/javadoc/org/eclipse/paho/client/mqttv3/MqttException.html) y [QoS concedidos en SUBACK](https://eclipse.dev/paho/files/javadoc/org/eclipse/paho/client/mqttv3/IMqttToken.html).

Resultado final: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest` completados correctamente. Lint: 0 errores y 17 advertencias. `git diff --check` sin errores. El APK actualizado está en `app/build/outputs/apk/debug/app-debug.apk`.

## Ajuste de entrada y reemplazo de credencial MQTT

Después del rechazo en Android, el usuario ejecutó una conexión MQTT 3.1.1 independiente por TLS en el servidor y obtuvo ACEPTADO con `petmin-app-test-001`. Esto confirma que el broker acepta la credencial introducida en esa prueba; aún falta confirmar la misma entrada desde el teléfono.

Se ajustó `ui/components/MqttMonitorPanel.kt` para usar teclado de contraseña sin autocorrección ni capitalización, permitir Mostrar/Ocultar y olvidar la credencial MQTT aunque la conexión esté rechazada. La clave se conserva exactamente como se introduce, sin trim ni conversiones de mayúsculas. `viewmodel/MqttViewModel.kt` confirma el borrado de la credencial. Se agregó una prueba en `app/src/test/java/com/tecsup/petmin/viewmodel/MqttViewModelTest.kt` para sustituir una sesión rechazada y pasar la nueva contraseña al repositorio.

El ajuste borra únicamente la credencial MQTT mediante el repositorio existente. No se modificó el firmware, la contraseña del servidor ni las tablas Room. Sin teléfono conectado durante esta verificación: pendiente instalar el APK, olvidar la credencial guardada y probar la contraseña aceptada por el servidor.

Verificación del ajuste de entrada MQTT: 72 pruebas unitarias aprobadas, compilación debug y Lint correctos (0 errores, 17 advertencias). `git diff --check` sin errores.
