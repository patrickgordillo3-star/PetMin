# Comidas independientes y aperturas consecutivas

## Problema revisado

Al crear otra comida, el ESP32 podía encontrar el intento de una rutina anterior usando únicamente la fecha y hora programadas. Aunque la rutina nueva tuviera otro identificador, `indiceIntento` la trataba como atendida. Esto afecta especialmente las demostraciones en las que se reemplaza una comida por otra con la misma hora, dentro de la ventana de anticipación.

La corrección distingue los identificadores de rutinas conocidas en ese instante y conserva registros independientes. La actualización y lectura del historial usan la misma regla. Las entradas antiguas sin identificador mantienen su protección conservadora. Se conserva el formato de almacenamiento; no es necesario borrar la memoria de la placa ni sus credenciales.

Crear dos comidas activas coincidentes sigue siendo un error del plan: sus horarios deben separarse. Cambiar la hora de una misma rutina ya atendida tampoco permite otra apertura de esa rutina ese día. Crear una comida cuando su hora ya pasó no la arma retroactivamente. Para comprobar dos comidas programadas, crea dos horarios futuros distintos, espera la confirmación del plan y completa sus retos en el período habilitado.

## Mensajes de diagnóstico

El firmware `petmin-dual-wm-3` incluye el motivo de rechazo de `completeMeal`: plan diferente, comida ausente, hora fuera del período, intento anterior, almacenamiento, reloj inválido o servo ocupado/deshabilitado. La app valida esos códigos y muestra instrucciones en español; las versiones anteriores que no incluyen motivo conservan un mensaje genérico. Los mensajes no equivalen a una medición de alimento.

## Archivos

- Arduino: `sketch_sep26a.ino`, `automatic_timing.h`, `automatic_timing_checks.h`, `automatic_schedule.h`.
- Android: `MealServoRepository.kt`, `PetMinMqttMonitor.kt`, `MqttTelemetry.kt`, `MqttDiagnostics.kt` y sus pruebas correspondientes.

## Verificación

Las comprobaciones C++ cubren comidas con identificadores distintos en el mismo instante, una comida posterior, persistencia de los registros tras reiniciar y compatibilidad con registros antiguos. Conservan las verificaciones anteriores de apertura única por reto/horario, reloj y capacidad del historial. La prueba de comidas independientes falla al restituir la comparación anterior y pasa con la corrección.

El firmware completo se compiló para `esp32:esp32:esp32` con `-VerifyScheduler`, sin cargarlo. Ocupa 1 160 453 bytes de programa y 52 364 bytes de variables globales. La compilación no mueve el servo.

Android: **206 pruebas aprobadas**, cero fallos, errores u omisiones, y APK generado correctamente. La primera compilación incremental no resolvió una extensión Kotlin existente; la recompilación completa pasó. Las pruebas y el APK se generan con:

```powershell
./gradlew.bat :app:testDebugUnitTest :app:assembleDebug --offline '-Pkotlin.incremental=false'
```

APK preparado: `build/apk/PetMin-servo-comidas-independientes-debug.apk`. El sketch actualizado está en `C:\Users\Usuario\Downloads\Petmin-App\Arduino\sketch_sep26a\sketch_sep26a.ino`. El usuario indicó que lo cargará después: no se instaló ni cargó nada en dispositivos.

La comprobación física sigue pendiente: no hay teléfono ni puerto serie conectados. Se requiere cargar el firmware e instalar el APK para observar dos aperturas independientes con sus cierres automáticos. El bloqueo específico identificado está cubierto por pruebas; otros rechazos a una hora posterior requieren el mensaje real o los registros de la placa para confirmar su causa. No se ha afirmado que el dispensador entregó alimento.
