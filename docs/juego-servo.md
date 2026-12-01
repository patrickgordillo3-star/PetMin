# Apertura por reto y respaldo por horario

## Funcionamiento

Cada comida programada tiene dos caminos para una sola apertura:

1. Desde la anticipación configurada (30 minutos por defecto), se habilita su reto. Completar las cinco respuestas correctas guarda la misión y sus puntos, y solicita al ESP32 atender esa comida inmediatamente.
2. Si no se atiende por el reto, el ESP32 abre a la hora programada mediante el plan que tenga confirmado en NVS. No requiere que el teléfono esté abierto ni que se complete el cuestionario.

Ambos caminos usan una reserva persistente compartida en la placa. Si ya se abrió por el reto, no vuelve a abrir al llegar la hora. Si el horario abre primero, terminar el reto no causa otra apertura. La IA conversacional no tiene acceso a las órdenes: el disparador es completar el cuestionario validado de una comida concreta. Un reto libre no controla el servo.

La duración usa la porción visual guardada en el plan confirmado. No se convierten gramos ni se inventan cantidades entregadas. Un ACK confirma la orden al PWM, sin sensor de entrega o posición.

## Preparación necesaria

Cargar el APK y el firmware actualizados, conectar MQTT y esperar telemetría real con `supportsChallengeFeeding=true`. En Comidas, una persona adulta confirma la sincronización del plan. Conectar otra instalación no sustituye automáticamente un plan remoto diferente.

La anticipación forma parte del plan: al cambiarla se debe confirmar también en la placa. El firmware anterior conserva la apertura por horario, pero no admite la apertura anticipada segura; la app lo indica y no sustituye `completeMeal` por una orden manual `open`.

## Protocolo

`completeMeal` se publica en `/command`, no retenido, con UUID, sesión, caducidad, `version`, `scheduleId` y `scheduledAt` (segundos Unix de la hora de esa comida). La app no envía una duración arbitraria: el firmware utiliza la de la regla confirmada.

La placa valida versión, regla, fecha, hora y ventana de anticipación. Rechaza fechas alteradas, reglas pausadas/eliminadas del plan y aperturas fuera de la ventana. La tolerancia después del horario se conserva en 30 segundos; completar un reto antiguo sigue siendo educativo y no recupera comidas atrasadas.

`configureSchedule` añade `leadMinutes` por regla, entre 0 y 1440; la interfaz conserva su rango 0–120. El valor anterior por defecto es 30. El hash incluye la anticipación para detectar diferencias. `open` y `openDurationMs` siguen reservados para la prueba manual de configuración.

## Reserva y reinicios

Antes del PWM, la placa guarda en NVS la reserva de la comida. Identifica la rutina y su fecha local, y evita también repetir un instante ya reservado. Editar la hora de la misma rutina no vuelve a atenderla ese día. Una apertura anticipada de otra comida no bloquea las anteriores que sigan pendientes.

El registro mantiene hasta 64 intentos recientes y conserva dos días completos, suficientes para las 16 reglas y la ventana máxima de un día. No elimina reservas vigentes para hacer espacio: ante falta de capacidad no abre. Un retroceso importante del reloj bloquea nuevas ejecuciones hasta recuperar una hora válida. Se importa el último intento del firmware anterior. Datos NVS incompatibles o corruptos deshabilitan la programación en lugar de asumir una lista vacía.

Una reserva con resultado desconocido no se reintenta por ninguno de los dos caminos. Si no se envió el reto por falta de conexión, el horario confirmado permanece en la placa. Si no existe un plan confirmado, no se puede prometer ese respaldo. Si el servo está ocupado o deshabilitado cuando llega el horario, se registra la omisión; no se acumulan aperturas posteriores.

Las escrituras de red se posponen hasta el cierre temporizado. Se conservan GPIO 18, apertura 0°, cierre 90° y máximo 3000 ms; no se modificaron credenciales. Tras reiniciar, la placa necesita hora NTP válida. Con reloj válido y plan guardado puede ejecutar sin MQTT.

## Archivos modificados para este cambio

En `app/src/main/java/com/tecsup/petmin/`: `MainActivity.kt`, `data/MealMissionPolicy.kt`, `data/MealServoRepository.kt`, `data/PetMinReminderScheduler.kt`, `data/esp32/AutomaticFeedingPlan.kt`, `data/esp32/PetMinMqttMonitor.kt`, `data/esp32/MqttTelemetry.kt`, `viewmodel/LearnViewModel.kt`, `viewmodel/PetMinViewModelFactory.kt`, `viewmodel/AutomaticFeedingViewModel.kt`, `ui/components/ChallengeAdvanceSelector.kt`.

Pruebas en `app/src/test/java/com/tecsup/petmin/`: `data/MealServoRepositoryTest.kt`, `data/AutomaticFeedingPlanTest.kt`, `data/VisualPortionTest.kt`, `data/esp32/MqttTelemetryTest.kt`.

Firmware de la carpeta hermana `../Arduino/sketch_sep26a/`: `sketch_sep26a.ino`, `automatic_schedule.h`, `automatic_timing.h`, `automatic_timing_checks.h`.

Documentación: `README.md`, este archivo, `docs/esp32-mqtt.md` y la referencia histórica de `docs/revision-integral-2026-11-24.md`. No se requiere otra migración Room: se reutiliza el estado de apertura ya persistido por ocurrencia.

## Avance automático entre preguntas

Al tocar una opción, el juego evalúa la respuesta directamente, sin botón de comprobación. Si es correcta, muestra la explicación durante dos segundos y pasa a la siguiente pregunta sin un botón adicional. La pantalla vuelve al inicio para mostrar la nueva pregunta. Las respuestas incorrectas mantienen la pregunta y permiten intentarlo de nuevo; el quinto acierto conserva la pantalla de resultado. Las opciones se deshabilitan mientras se guarda una respuesta o hay una operación del dispensador en curso.

En una misión de comida, el avance espera a que el repositorio confirme el progreso guardado. Si falla el guardado, se muestra el error y se permite reintentarlo sin volver a sumar el acierto. Reiniciar o abrir otro reto cancela el avance pendiente. La finalización conserva el flujo existente de puntos y apertura validada del ESP32; el cambio no añade órdenes físicas ni confirmaciones simuladas.

Las pruebas cubren la pausa, los toques repetidos, respuestas incorrectas, reinicio durante la pausa, guardado lento o fallido, restauración de progreso y finalización con puntos únicos. La prueba instrumentada comprueba el avance a la segunda pregunta y la conservación del progreso al cambiar de pestaña; necesita un dispositivo para ejecutarse.

## Sonidos del juego

Al completar las cinco preguntas se reproduce una fanfarria original de 1,66 segundos con notas ascendentes y un acorde final, en lugar del efecto de acierto normal. En las misiones de comida se espera a la confirmación del guardado de la misión antes de celebrar; un error de guardado no reproduce la fanfarria. Esto celebra el reto, no confirma alimento entregado. La selección del efecto está en `ui/components/QuizSoundCue.kt`, con pruebas en `QuizSoundCueTest.kt`, y el nuevo audio en `res/raw/quiz_complete.wav`. También se actualizaron `GameAnswerSounds.kt` y el generador `tools/audio/create_game_sounds.py`.

Cada respuesta evaluada genera un identificador de evento en el ViewModel. La pantalla reproduce un efecto ascendente de acierto o uno suave de error, una vez por evento, mediante SoundPool. Los WAV originales se incluyen en `res/raw` y se pueden regenerar con `python tools/audio/create_game_sounds.py`; no requieren Internet ni permisos adicionales. Se usa el volumen multimedia del teléfono, sin modificarlo.

Las recomposiciones, los reintentos de guardado y la recuperación de una misión no generan sonidos nuevos. Al salir del juego se liberan los recursos; al pasar la app a segundo plano se detiene el efecto. Los resultados anteriores no se reproducen al regresar. Si el audio no está disponible o aún no ha cargado, la respuesta y el avance continúan normalmente, sin reproducir efectos tardíos.

Archivos de esta mejora: `MainActivity.kt`, `viewmodel/LearnViewModel.kt`, `ui/components/GameAnswerSounds.kt`, `res/raw/quiz_correct.wav`, `res/raw/quiz_incorrect.wav`, `tools/audio/create_game_sounds.py`, las pruebas `LearnViewModelTest.kt` y `LearnMissionAdvanceTest.kt`, y este documento. Reproducción basada en [SoundPool de Android](https://developer.android.com/reference/android/media/SoundPool).

## Comprobación física pendiente

Probar con una comida propia futura: completar el reto antes, comprobar cierre y ausencia de una segunda apertura al horario; no hacer el reto y comprobar la apertura puntual; terminarlo después sin segunda apertura; reiniciar tras una apertura temprana; editar la hora de una comida ya atendida; desconectar teléfono y MQTT; comprobar duración y mecanismo reales. Las pruebas de software no confirman alimento dispensado.


## Verificación de esta implementación

- `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`: ejecución final correcta, 136 pruebas unitarias sin fallos ni errores y lint sin errores. Incluye apertura al quinto acierto, puntos únicos, ventana anticipada, plan sin confirmar, firmware anterior, falta de conexión y ausencia de reintentos tras resultado desconocido. Se actualizó una prueba de porciones que usaba una comida de medianoche como vigente durante todo el día, incompatible con la nueva ventana de apertura.
- `.\tools\firmware\Compile-Esp32.ps1 -VerifyScheduler`: compilación correcta para `esp32:esp32:esp32` y 28 comprobaciones C++ sobre las funciones reales. Cubren reto antes del horario, horario antes del reto, reserva desconocida, copia del registro tras reinicio, ventana de anticipación, otra comida futura, capacidad completa, retroceso de reloj y edición de hora sin repetir la comida del día.
- Firmware: 1 045 013 bytes de programa (79%) y 51 276 bytes globales (15%). No se cargó en la placa ni se enviaron comandos físicos. El APK instrumentado compila; las pruebas instrumentadas y físicas siguen pendientes por falta de dispositivo disponible.


## Recuperación del aviso de compatibilidad

La app distingue ahora una porción ausente, la falta de apertura temporizada y la falta de soporte de reto en el firmware. Instalar el APK no cambia el programa de la placa. En Configuración se muestra si el ESP32 anunció la apertura por reto.

Una misión completada cuyo intento siga en `PLANNED` muestra **Reconectar y solicitar apertura**. Tras actualizar la placa y confirmar el plan, permite comprobar y enviar esa primera apertura sin repetir preguntas ni puntos. `SERVO_REQUESTED`, `SERVO_UNKNOWN` y los intentos ya resueltos no habilitan una segunda orden. Se mantienen las comprobaciones de fecha, rutina y plan; un reto antiguo no se convierte en una apertura manual.

Archivos de esta corrección: `data/MealServoRepository.kt`, `viewmodel/LearnViewModel.kt`, `MainActivity.kt`, `ui/components/MqttMonitorPanel.kt`, `data/MealServoRepositoryTest.kt` y el diagnóstico instrumentado optativo `data/esp32/DispenserReadinessTest.kt`. El diagnóstico consulta datos y telemetría, sin borrar la base ni publicar órdenes. Solo se ejecuta con el argumento `petmin.readiness=true`. La herramienta `tools/firmware/Read-Esp32State.ps1 -Port COM4` lee estados y errores públicos por serie con salida acotada.

La comprobación Android pasó con **138 pruebas unitarias, cero fallos y lint sin errores**. La lectura del teléfono confirmó porciones visuales en su rutina activa y misiones completadas; no se corrigieron cantidades ni datos del usuario mediante valores inventados.


### Activación en el equipo del usuario

La placa ESP32-D0WD-V3 se actualizó por COM4 y esptool verificó los hashes escritos, sin borrar la partición NVS. Después de detectar errores de transporte MQTT se ampliaron la espera TCP a 5000 ms y el handshake TLS a 5 s, manteniendo la validación del certificado. Se añadió un diagnóstico público del error TLS y `firmwareVersion=petmin-dual-1`. El broker se comprobó con TLS 1.2 y el certificado público del firmware, sin consultar credenciales.

La lectura serie posterior confirmó `MQTT conectado correctamente`, `servoEnabled=true`, `supportsTimedOpen=true`, `supportsScheduledFeeding=true`, `supportsChallengeFeeding=true` y `maxOpenMs=3000`. El APK corregido se instaló con actualización conservando datos y se abrió correctamente en el teléfono. No se publicó ninguna apertura manual ni se afirmó entrega de alimento. El movimiento y la cantidad real se verifican con una comida vigente, sin recuperar comidas antiguas por la fuerza.

El firmware final compiló con 28 comprobaciones C++: 1 045 477 bytes de programa (79%) y 51 276 bytes globales (15%). Las pruebas instrumentadas ejecutadas aquí fueron únicamente el diagnóstico optativo de lectura; no se ejecutó la suite completa que modifica la base de pruebas sobre los datos del teléfono.

## Recuperación de conexión al terminar un reto (2026-12-01)

La apertura por reto intentaba usar el estado MQTT inmediatamente. Si todavía no había conexión o no había llegado la siguiente telemetría no retenida (el firmware publica cada 30 segundos), devolvía un aviso genérico de indisponibilidad. El botón de comprobación tampoco restablecía una sesión cuyo intento inicial había fallado.

Ahora se intenta restaurar la credencial cifrada cuando no hay sesión y se espera hasta 35 segundos por disponibilidad y telemetría recientes. Las restauraciones simultáneas se serializan con un mutex para no crear dos clientes. La fecha y la rutina se vuelven a validar después de esperar, antes de reservar la orden; se conservan el plan confirmado, la validación de sesión y la reserva persistente contra duplicados. Un resultado físico desconocido no se reenvía.

El aviso distingue servidor desconectado, suscripciones sin confirmar, placa sin conexión, telemetría ausente y servo deshabilitado. El botón **Reconectar y solicitar apertura** expresa que puede enviar la primera orden de una comida vigente que todavía no tenga intento registrado.

El diagnóstico optativo de lectura en el teléfono recibió telemetría real unos 12 segundos después de iniciar la conexión: disponibilidad `online`, servo habilitado, soporte de porciones temporizadas, horarios y reto, límite de 3000 ms y una versión de plan anunciada. Esto no prueba por sí solo que el plan coincida con las rutinas del teléfono ni que haya movimiento o alimento entregado. No se publicaron órdenes físicas durante ese diagnóstico.

Verificación posterior: 187 pruebas unitarias sin fallos y APK debug instalado mediante `adb install -r`, conservando los datos. El diagnóstico ampliado compiló y se ejecutó correctamente; al repetirlo con la app actualizada, confirmó `broker=true`, `subscriptions=true` y `availability=offline`, sin telemetría reciente. En ese momento el bloqueo restante era la desconexión anunciada de la placa, no una contraseña rechazada de Android. Queda recuperar su alimentación/Wi-Fi/MQTT y comprobar la apertura con una comida vigente. El diagnóstico no publica órdenes ni modifica el plan.

La ejecución final de `testDebugUnitTest assembleDebug lintDebug --offline` terminó correctamente: 187 pruebas, cero fallos; lint con cero errores y 32 advertencias. `assembleDebugAndroidTest --offline` y `git diff --check` también pasaron. Se dejó abierta la app actualizada.

Archivos de este ajuste: `MainActivity.kt`, `data/MealServoRepository.kt`, `data/esp32/PetMinMqttMonitor.kt`, `data/esp32/MqttDiagnostics.kt`, `viewmodel/LearnViewModel.kt`, las pruebas `MealServoRepositoryTest.kt`, `MqttDiagnosticsTest.kt` y `DispenserReadinessTest.kt`, y este documento. No se modificó el firmware ni la base de datos del usuario.

## Apertura al completar el reto libre

Por solicitud del usuario, completar las cinco respuestas correctas de un reto libre también solicita una apertura. La pantalla permite elegir previamente una porción visual, sin inventar gramos ni una cantidad predeterminada. Esta apertura es adicional a las comidas programadas y así se indica antes de responder. No modifica ni cancela su respaldo por horario.

Si se termina sin porción, se conserva el resultado del cuestionario y se pide elegirla y pulsar **Solicitar apertura del reto libre**. Si la placa no está disponible, el mismo botón permite recuperar un intento que todavía no fue enviado, sin repetir las preguntas. Un cuestionario incompleto o con la pregunta actual incorrecta no habilita ninguna orden.

Cada nuevo reto libre tiene un UUID propio. Antes de publicar se crea una reserva atómica en el almacenamiento privado de la cuenta, excluido de copias de seguridad (`noBackupFilesDir`). Dos repositorios no pueden reservar el mismo reto. Si la reserva falla, no se publica; después de reservar no se reenvía el intento, incluso ante rechazo, excepción, cancelación o ausencia de ACK. No se afirma que se entregó alimento.

Se reutiliza el comando temporizado `open` que el firmware ya admite, con la porción elegida, sesión MQTT vigente y cierre automático local. Se espera su ACK correlacionado durante 10 segundos. La lógica del juego y el repositorio deciden la apertura; el servicio educativo no recibe acceso al dispensador. No se necesita cambiar el firmware para este flujo.

Archivos: `data/FreeQuizOpeningClaims.kt`, `data/esp32/MqttReadiness.kt`, `data/MealServoRepository.kt`, `viewmodel/LearnViewModel.kt`, `MainActivity.kt`, `data/MealServoRepositoryTest.kt` y este documento. La espera por conexión y telemetría se comparte con la apertura por comida.

También se ajustó `data/esp32/MqttDiagnostics.kt` para no afirmar que un reto libre se guardó como misión de comida, y se añadió `androidTest/data/FreeQuizOpeningClaimsTest.kt`, que usa exclusivamente los archivos de la aplicación de pruebas para comprobar reservas simultáneas y nuevas instancias.

Validación: `testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug --offline` finalizó correctamente, con 194 pruebas unitarias sin fallos. El APK para instalar posteriormente está en `build/apk/PetMin-reto-libre-debug.apk`, copiado de la salida debug y verificado mediante SHA-256. El usuario indicó que lo instalará después; no se instaló esta versión ni se ejecutaron la nueva prueba instrumentada o aperturas reales. Queda verificar el registro en Android y el movimiento con el ESP32 conectado.
