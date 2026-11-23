# Calendario → juego → servo

PetMin programa una notificación 30 minutos antes de la fecha y hora de una comida activa, usando `notificationLeadMinutes` (30 por defecto) sin modificar el esquema de Room. El aviso puede caer en el día anterior; tocarlo abre el calendario en la fecha programada. Si se guarda una rutina dentro de esos 30 minutos, se programa un aviso inmediato. Al llegar la hora real aparece «¡Reto listo!» para que el niño decida cuándo comenzar. La notificación anticipada no inicia la misión, no registra entregas ni envía órdenes al servo. Un marcador separado del progreso evita avisos duplicados al reabrir la app. La alarma usa `setAndAllowWhileIdle` y puede retrasarse por Android; no se garantiza entrega exacta. No se intentan saltar las [restricciones de apertura de pantallas de Android](https://developer.android.com/guide/components/activities/background-starts).

## Apertura por misión

- El juego fijo permite reintentar respuestas incorrectas. Solo la quinta respuesta correcta y guardada completa la misión y puede solicitar la apertura. El tutor Ollama no accede a este servicio. El juego libre nunca abre el servo. El botón manual de prueba vive únicamente en Configuración del dispensador y requiere confirmación explícita.
- Se verifica la rutina actual: activa, fecha local de hoy, hora y cantidad coincidentes con la misión, y que su hora haya llegado. Al llegar una comida activa posterior del mismo día, las anteriores dejan de habilitar aperturas. Comidas simultáneas conservan su identidad independiente.
- Completar una misión ya terminada, pulsar repetidamente, girar o reabrir no vuelve a enviar la orden. La solicitud se origina únicamente en la transición nueva a COMPLETED, no por observar el historial ni por reconectar MQTT.
- `MealServoDao.claim` reserva atómicamente `feedingStatus=SERVO_REQUESTED` en el registro existente antes de publicar. Un cierre del proceso conserva la reserva. La orden tiene UUID derivado de la identidad de la comida y usa el protocolo existente con sesión y caducidad. No se reenvían operaciones de resultado desconocido.
- Se requiere MQTT conectado, disponibilidad online, servo habilitado y telemetría no retenida reciente. Si falla esa condición, no se envía una orden ni se programa una apertura tardía al reconectar. La familia debe comprobar que la mascota reciba alimento.
- Se espera ACK hasta 10 segundos tras publicar. Estados persistidos: SERVO_APPLIED, SERVO_REJECTED, SERVO_UNKNOWN y SERVO_NOT_SENT; SERVO_REQUESTED sin finalizar se muestra como resultado sin confirmar. Ninguno representa alimento medido. El firmware conserva cierre automático a los 3 segundos; no necesita cambios en esta actualización.

## Archivos modificados en esta actualización

Bajo `app/src/main/java/com/tecsup/petmin/`: `MainActivity.kt`, `data/MealMissionPolicy.kt` (nuevo), `data/MealServoDao.kt` (nuevo), `data/MealServoRepository.kt` (nuevo), `data/PetMinDatabase.kt`, `data/FeedingReminderPlanner.kt`, `data/PetMinReminderScheduler.kt`, `viewmodel/FeedingViewModel.kt`, `viewmodel/LearnViewModel.kt`, `viewmodel/MqttViewModel.kt`, `viewmodel/PetMinViewModelFactory.kt` y `ui/components/MqttMonitorPanel.kt`.

Pruebas: `app/src/test/java/com/tecsup/petmin/data/MealServoRepositoryTest.kt` (nuevo), `app/src/test/java/com/tecsup/petmin/data/FeedingReminderPlannerTest.kt`, `app/src/test/java/com/tecsup/petmin/viewmodel/MqttViewModelTest.kt` y `app/src/androidTest/java/com/tecsup/petmin/data/PetMinDatabasePersistenceTest.kt`.

Documentación: `README.md`, `docs/esp32-mqtt.md` y este archivo. No se modificó el firmware ni las credenciales del broker en esta actualización.

## Prueba física pendiente

1. Instalar el APK actualizado conservando los datos; conectar MQTT y esperar telemetría.
2. Crear una comida con fecha de hoy y una hora futura elegida por la familia. Verificar que antes de esa hora el juego libre no abre el servo.
3. Con la app visible, esperar el juego. Responder incorrectamente: no debe abrir. Corregir y completar las cinco: debe aparecer el resultado del ACK, y comprobar físicamente apertura y cierre.
4. Reabrir esa misión y volver a jugar: no debe repetirse la orden.
5. Programar otra comida y repetir con app en segundo plano: tocar la notificación para entrar al juego. Requiere permiso de notificaciones; el aviso puede retrasarse.
6. Verificar rutina pausada/editada, fecha anterior, comida posterior y pérdida de red. No deben producirse aperturas pendientes al reconectar ni registrarse gramos entregados.

## Verificación ejecutada

- `:app:testDebugUnitTest`: 66 pruebas aprobadas, cero fallos/errores. Incluyen quinta respuesta, juego libre, respuesta incorrecta, reserva persistente, ACK ausente/rechazado, error de red, rutina pausada/editada, hora futura y día anterior.
- `:app:assembleDebug`, `:app:assembleDebugAndroidTest` y `:app:lintDebug`: correctos. Lint: cero errores y 17 advertencias.
- `:app:connectedDebugAndroidTest` limitado a `PetMinDatabasePersistenceTest` y `PetMinViewModelTest`: 7 pruebas aprobadas en el teléfono Android 15 conectado. Bases de prueba separadas; incluye reserva concurrente única y conservación al reabrir Room. No se enviaron órdenes al servo.
- `git diff --check`: sin errores.

Pendiente: prueba física calendario–cuestionario–apertura, notificaciones con la app en segundo plano y pérdidas de red en el dispositivo real. El control manual anterior sí fue confirmado por el usuario; esta actualización no presupone que el nuevo flujo físico ya se probó.

## Revisión posterior

Se corrigieron el bloqueo tras un error de guardado, el consumo prematuro de una notificación y los diagnósticos/subscripciones MQTT. La apertura requiere también que el broker confirme todas las suscripciones. Ver [revisión de integración](revision-integracion.md) para archivos, pruebas y límites de esta revisión.

## Organización de pantallas

Alimentación muestra rutinas y calendario; el engranaje de la cabecera abre Configuración del dispensador con MQTT, datos locales y prueba de apertura. El juego contiene el apartado desplegable Historial y progreso. Ver [organizacion-pantallas.md](organizacion-pantallas.md).
