# Reto anticipado y apertura automática

## Flujo actual

Cada comida conserva su fecha y hora. Por defecto, 30 minutos antes se programa el aviso y se habilita el reto educativo. Una persona adulta puede elegir la anticipación en cada comida, tanto al crear el plan como al editar una rutina. La interfaz ofrece 15, 30 y 60 minutos y un deslizador entre 0 y 120 minutos. Se reutiliza `notificationLeadMinutes` de Room; no hay migración nueva. El valor existente se conserva al editar.

Al tocar la notificación se abre el reto de esa comida si su ventana está disponible y la rutina sigue activa. Un aviso antiguo, una rutina eliminada o una ventana aún cerrada llevan al calendario. El reto se puede realizar antes de comer; completar cinco respuestas guarda la misión y otorga puntos una sola vez, sin enviar órdenes al servo. Ollama y el juego no controlan la compuerta. Android puede retrasar la notificación: se mantiene `setAndAllowWhileIdle`, sin prometer entrega exacta ni abrir pantallas por encima de otras apps.

## Programación autónoma del ESP32

La app sincroniza los horarios activos con el ESP32 cuando hay conexión, sesión y telemetría reciente que confirman soporte de programación automática. La tarjeta **Programación del dispensador** en Comidas distingue pendiente, envío, confirmación y error. Guardar en Room no equivale a guardar en la placa. Pausar, eliminar o editar requiere que el nuevo plan sea confirmado: si no hay comunicación, el dispositivo puede mantener su plan anterior. Un plan vacío confirmado elimina sus horarios automáticos.

El firmware guarda el plan confirmado en NVS. Una vez programado y con reloj válido, abre a la hora de cada comida por la duración de la porción visual, independientemente del reto y de que la app esté abierta. La apertura programada funciona sin conexión MQTT mientras la placa permanezca encendida y su reloj sea válido. Tras reiniciar necesita sincronizar la hora por NTP antes de ejecutar horarios. El cierre temporizado se mantiene local; las llamadas de red se evitan durante la apertura. Las pruebas manuales siguen requiriendo confirmación adulta y conexión real.

Se reserva cada intento en NVS **antes** de aplicar el PWM. Reiniciar, reconectar o reenviar el mismo plan no repite un intento ya reservado. Un resultado desconocido no se repite. Las comidas con más de 30 segundos de retraso se omiten, sin acumular aperturas al recuperar alimentación o conexión. Un plan nuevo no ejecuta comidas cuya hora ya pasó antes de su activación. Si el servo está ocupado o deshabilitado al llegar la hora, se registra un intento omitido; no se abre de nuevo después.

## Límites explícitos

- Hasta 16 rutinas activas, fechas y repeticiones semanales, incluyendo comidas de una sola fecha.
- Todas las rutinas activas necesitan porción visual. Los registros en gramos se conservan, pero deben ajustarse visualmente antes de armar un plan automático; no se inventa una conversión.
- Se rechazan horarios que coinciden en un mismo minuto, día y rango de fechas. No se envía un plan parcial.
- Se admite el desfase horario de zonas sin cambios estacionales, como Lima. Las zonas con horario de verano se rechazan explícitamente, evitando guardar una repetición que se desfase al cambiar la estación. Cambiar la zona del teléfono requiere sincronizar de nuevo el plan.
- La temporización no mide alimento ni posición física. El estado `applied` indica que se aplicó la orden al PWM; no confirma entrega de croquetas. El tiempo y el mecanismo deben verificarse en hardware.

## Protocolo

Se mantienen TLS, ACL por rol, `petmin/v1/devices/esp32-001`, sesión, UUID y caducidad. `configureSchedule` se publica en `/command`, no retenido. Incluye `version` (identidad SHA-256 del plan), `offsetSeconds` y `rules`: `id`, `minute`, `days`, `firstDay`, `lastDay`, `durationMs`. La placa valida el conjunto, límites y coincidencias; persiste atómicamente el plan y responde en `/ack`. No interpreta la configuración como una orden de apertura inmediata. Reenviar un plan idéntico no modifica su activación ni su registro de ejecución.

La telemetría no retenida añade `supportsScheduledFeeding`, `scheduleVersion` y, si hubo intento, `lastAutoAt`/`lastAutoStatus` (`applied`, `skipped`, `unknown`). La app muestra esos datos solo tras recibirlos del dispositivo. Se conserva `openDurationMs` para la prueba manual. El máximo es el límite del firmware, nunca superior a 3000 ms.

## Archivos de esta actualización

Android: `MainActivity.kt`, `data/MealMissionPolicy.kt`, `data/PetMinReminderScheduler.kt`, `data/esp32/AutomaticFeedingPlan.kt`, `data/esp32/PetMinMqttMonitor.kt`, `viewmodel/AutomaticFeedingViewModel.kt`, `viewmodel/FeedingViewModel.kt`, `viewmodel/LearnViewModel.kt`, `viewmodel/PetMinViewModelFactory.kt`, `ui/components/ChallengeAdvanceSelector.kt`, `ui/components/MqttMonitorPanel.kt`. Las vistas observan StateFlow; las operaciones Room y MQTT permanecen asíncronas mediante repositorios.

Firmware en `../Arduino/sketch_sep26a`: `sketch_sep26a.ino`, `automatic_schedule.h`, `automatic_timing.h`, `automatic_timing_checks.h`. Se conservan `servo_config.h` (GPIO y ángulos), las credenciales locales y las librerías. `MealServoRepository` se conserva para compatibilidad con el código histórico, sin dependencia desde LearnViewModel y sin invocación desde el flujo educativo.

Pruebas Android: `ChallengeWindowTest`, `AutomaticFeedingPlanTest`, `AutomaticFeedingViewModelTest`, `MealServoRepositoryTest`, `FeedingViewModelTest` y las pruebas instrumentadas de navegación y anticipo. Herramienta: `tools/firmware/Compile-Esp32.ps1 -VerifyScheduler` añade comprobaciones C++ al compilar sobre el algoritmo real de fecha/hora, medianoche, límites, colisiones y no repetición. No acciona hardware.

## Verificación física pendiente

Cargar el firmware y el APK, conectar y esperar la confirmación del plan. Con una rutina propia futura: comprobar aviso y acceso al reto con la anticipación elegida; terminar antes o no terminar no debe adelantar ni impedir la apertura a la hora programada. Comprobar cierre, duración, app cerrada, pérdida de red con reloj válido, reinicio, edición/pausa/eliminación con confirmación y ausencia de repeticiones. Revisar físicamente que la mascota reciba su alimentación; ninguna prueba de software confirma comida dispensada.

## Resultados de verificación de esta actualización

La compilación debug, las 115 pruebas unitarias y la compilación del APK de pruebas instrumentadas pasaron. Lint terminó sin errores y con 36 advertencias. La primera pasada de lint detectó una lectura no observable del idioma en Compose; se corrigió para usar LocalConfiguration. Durante una pasada intermedia, lint falló internamente al analizar archivos que todavía se estaban modificando; la ejecución final sobre los archivos estables terminó correctamente. `git diff --check` pasó.

El firmware final compiló para `esp32:esp32:esp32` con `-VerifyScheduler`: 1 041 189 bytes de programa (79%) y 49 204 bytes globales (15%). Pasaron 13 comprobaciones C++ al compilar sobre el algoritmo real de fecha/hora. No se cargó el firmware ni se enviaron órdenes al dispositivo. Las pruebas instrumentadas y físicas se dejan para la verificación posterior del usuario; el APK y el firmware están preparados, pero no se afirma conexión ni alimento dispensado.
