# Protocolo MQTT del ESP32

> Flujo actual: el reto se habilita con anticipación configurable y no abre la compuerta. El ESP32 guarda y ejecuta horarios automáticos confirmados. Consulta [el flujo y protocolo actual](juego-servo.md). Los apartados de pruebas anteriores de este documento son históricos y no significan que el nuevo firmware se haya probado en hardware.

Base: `petmin/v1/devices/esp32-001`. Transporte TLS, puerto 8883, validación de certificado y credenciales diferentes por rol. No publicar credenciales en Git.

| Sufijo | Emisor | Contenido |
| --- | --- | --- |
| `/availability` | ESP32 | `online` retenido; Last Will `offline` retenido |
| `/state` | ESP32 | JSON no retenido: `deviceId`, `wifiRssi`, `uptimeSeconds`, `servoEnabled`, `sessionId`, `servoTarget` |
| `/command` | Android | JSON no retenido, QoS 0: `id` UUID, `action` (`open`/`close`/`configureSchedule`), `sessionId`, `expiresAt` (Unix segundos) |
| `/ack` | ESP32 | JSON no retenido: `deviceId`, `sessionId`, `id`, `action`, `status` (`applied`/`rejected`) |

El ESP32 cambia `sessionId` en cada conexión. Rechaza comandos de otras sesiones o caducados y vencimientos a más de 15 segundos. Android genera órdenes que caducan a los 10 segundos y espera ACK hasta 10 segundos tras publicar. Los relojes deben estar sincronizados; el firmware utiliza NTP. No reintentar automáticamente una operación cuyo resultado sea desconocido. Nunca retener órdenes en el broker.

El firmware registra hasta 32 órdenes aplicadas en RAM y limita aperturas; rechaza nuevas aperturas mientras está abierto y cierres cuando ya está cerrado. La duración máxima y los ángulos se configuran únicamente en firmware. El cierre automático funciona sin instrucciones del teléfono y se comprueba en cada vuelta del loop; las operaciones de red pueden introducir latencia y debe medirse en hardware. Un ACK `applied` confirma la escritura al PWM, sin sensor de posición ni medición de comida.

## Sketch local

El sketch está en `../Arduino/sketch_sep26a/sketch_sep26a.ino`, junto al proyecto `PetMin`; las librerías están en `../Arduino/libraries`. Instalar ESP32 core, ESP32Servo, ArduinoJson 6.21.6 y PubSubClient. `secrets.h` contiene únicamente las credenciales locales, está excluido mediante `.gitignore` y dispone de `secrets.h.example`. `servo_config.h` usa los valores del sketch provisional: GPIO 18, cerrado 90°, abierto 0°, máximo 3000 ms. El firmware actual usa también un buzzer activo en GPIO 4; no integra RFID ni HX711. La prueba independiente `pruebas/hx711_prueba` se eliminó por solicitud del usuario; las librerías se conservan.

## Verificación en el equipo real (pendiente)

1. Confirmar modelo de placa, cableado, alimentación del servo y mecanismo; compilar para la placa real y cargar el sketch actualizado. La compilación genérica `esp32:esp32:esp32` solo comprueba compatibilidad con ESP32 Dev Module.
2. Verificar ACL: Android lee availability/state/ack y escribe command; ESP32 hace lo inverso. No dar al usuario Android permiso para suplantar telemetría ni ACK.
3. Abrir la app, conectar MQTT y esperar telemetría real. Girar y navegar: la sesión debe mantenerse. Cerrar y reabrir: se intenta reconectar con la credencial cifrada.
4. Programar una comida propia futura, confirmar el plan en el ESP32 y comprobar que completar las cinco respuestas abra esa comida una sola vez. En otra prueba, no completar el reto y comprobar la apertura por horario. Comprobar movimiento desde el cierre configurado (90°) hacia la apertura (0°) y retorno a 90° tras la duración solicitada. La porción visual regula esa duración dentro del máximo de 3000 ms. También existe una prueba manual en Configuración, con selección de porción y confirmación de una persona adulta. Ninguna prueba debe registrar gramos ni alimento entregado en Room.
5. Cortar Wi-Fi, apagar ESP32, perder conexión del teléfono y restaurarla: comprobar estados reales, cierre local y reconexión sin repetir órdenes.
6. Probar ACK ausente/incorrecto, comandos duplicados/caducados y mensajes retenidos. La app debe mostrar resultado desconocido o rechazo sin afirmar apertura/entrega.
7. Pulsar Desconectar, cerrar y reabrir: no restaurar la sesión eliminada. Verificar restauración de app sin credenciales desde copias de seguridad.

Referencias de implementación: [PubSubClient](https://pubsubclient.knolleary.net/api), [ArduinoJson](https://arduinojson.org/v6/api/json/deserializejson/) y [ESP32Servo](https://github.com/madhephaestus/ESP32Servo).

## Archivos de este cambio

Aplicación: `MainActivity.kt`, `data/esp32/PetMinMqttMonitor.kt`, `data/esp32/MqttCredentialStore.kt`, `viewmodel/MqttViewModel.kt`, `ui/components/MqttMonitorPanel.kt` y `src/test/java/com/tecsup/petmin/viewmodel/MqttViewModelTest.kt`. Los archivos de producción están bajo `app/src/main/java/com/tecsup/petmin/`.

Documentación: `README.md` y `docs/esp32-mqtt.md`. Se conservaron las modificaciones previas del usuario en dependencias y catálogo Gradle.

Arduino local: `sketch_sep26a.ino`, `servo_config.h`, `secrets.h` (local, excluido), `secrets.h.example` y `.gitignore`. La compilación genera únicamente archivos excluidos dentro de `build/`.

Verificación Android: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug` completados; 63 pruebas, cero fallos y cero errores. Lint: cero errores y 17 advertencias. `git diff --check` sin errores. Sin dispositivo Android conectado para pruebas instrumentadas; falta verificar almacenamiento Keystore, reconexión y UI en Android real, ACL del broker y movimiento físico del servo.

Verificación firmware: compilación correcta para `esp32:esp32:esp32` con core 3.3.11, ArduinoJson 6.21.6 y ESP32Servo 3.2.1. Programa: 1 027 481 bytes (78%); RAM global: 48 612 bytes (14%). No se cargó el firmware ni se accionó el servo durante esta tarea.

## Integración actual

### Porciones visuales

El firmware actualizado añade `supportsTimedOpen` y `maxOpenMs` al estado. `open` admite el campo opcional `openDurationMs`: entero positivo, máximo `SERVO_MAX_OPEN_MS`. Si se omite, se mantiene la duración anterior; un valor inválido se rechaza. La app usa ese campo únicamente después de recibir la capacidad en telemetría real. Consulta [porciones visuales ajustables](porciones-visuales.md) para el uso, la migración Room y los pendientes de verificación física.

El control manual anterior fue probado satisfactoriamente por el usuario tras corregir las ACL. El flujo vigente permite apertura por reto completado y respaldo por horario confirmado, con una reserva compartida para evitar duplicados. Ver [juego-servo.md](juego-servo.md) para el flujo, la reserva persistente, las pruebas y los archivos de esta actualización. El protocolo del firmware no cambia.

## Compilación desde PetMin y ubicación actual

```powershell
.\tools\firmware\Compile-Esp32.ps1
```

El script resuelve la carpeta hermana `Arduino`, usa sus librerías y compila para `esp32:esp32:esp32`. Puede indicarse otra placa con `-Fqbn`, otra ubicación con `-ArduinoRoot` y un ejecutable/configuración con `-CliPath` y `-ConfigFile`. Usa la configuración local de Arduino IDE cuando existe. Genera la salida en `PetMin/build/esp32`; no incluye una operación de carga. `secrets.h` permanece local y excluido por el `.gitignore` del sketch.

El firmware ya admite `supportsTimedOpen`, `maxOpenMs` y `openDurationMs`, como espera la app. `servo_config.h` ahora comprueba al compilar que el máximo esté entre 1 y 3000 ms, compatible con Android. Se conservan GPIO 18, apertura 0°, cierre 90°, buzzer y protocolo MQTT. No es necesaria una migración Room ni cambios en los ViewModels para usar esta ubicación. La compilación no confirma el funcionamiento físico del mecanismo.

### Verificación de la actualización de carpeta

La compilación desde `tools/firmware/Compile-Esp32.ps1` pasó usando las librerías de `../Arduino/libraries`: 1 031 257 bytes de programa (78%) y 48 628 bytes globales (14%). Android `:app:testDebugUnitTest :app:assembleDebug` terminó correctamente; sus resultados vigentes contienen 101 pruebas, cero fallos y cero errores. Se comprobó que la prueba HX711 no existe, que el sketch principal no incluye el sensor, que el protocolo conserva los tres campos de apertura temporizada y que GPIO/ángulos permanecen sin cambios. `git diff --check` pasó y los binarios en `build/esp32` están excluidos de Git.

Archivos de esta actualización: eliminado `../Arduino/sketch_sep26a/pruebas/hx711_prueba/hx711_prueba.ino`; actualizado `../Arduino/sketch_sep26a/servo_config.h`; añadido `tools/firmware/Compile-Esp32.ps1`; actualizados `README.md`, `docs/esp32-mqtt.md` y `docs/porciones-visuales.md`. El `.ino` principal ya contenía la apertura temporizada compatible y no necesitó cambios. No se leyó ni modificó `secrets.h`. No se cargó el firmware ni se accionó la placa; sigue pendiente comprobar en hardware el tiempo de apertura y el mecanismo real.

## Si Arduino IDE no encuentra PubSubClient.h

Al mover el proyecto, Arduino IDE puede conservar el sketchbook anterior. Las librerías incluidas están en `C:\Users\Usuario\Downloads\Petmin-App\Arduino\libraries`, por lo que el directorio de sketchbook debe ser `C:\Users\Usuario\Downloads\Petmin-App\Arduino` (sin añadir `libraries` ni `sketch_sep26a`). En este equipo se corrigió `directories.user` en `C:\Users\Usuario\.arduinoIDE\arduino-cli.yaml`, conservando copia de la configuración anterior. Si el IDE estaba abierto, cerrarlo y abrirlo de nuevo para recargar esa configuración. En Preferencias se puede comprobar la ubicación del sketchbook.

El comando `Compile-Esp32.ps1` ya indicaba las librerías explícitamente; por eso compilaba aunque el IDE tuviera una ruta antigua. La comprobación de esta corrección compila usando únicamente la configuración del IDE, sin `--libraries`.

Resultado: compilación correcta para `esp32:esp32:esp32` sin `--libraries`, usando la configuración corregida del IDE: 1 031 257 bytes de programa (78%) y 48 628 bytes globales (14%). No fue necesario modificar los includes ni instalar otra copia de las librerías.

## Programación automática actual

La acción `configureSchedule`, no retenida, valida y sustituye el conjunto de rutinas guardado en NVS. Incluye UUID, sesión, caducidad, identidad del plan, desfase horario y reglas. El ACK confirma la persistencia del conjunto, no una apertura inmediata. La telemetría añade `supportsScheduledFeeding`, `scheduleVersion`, `lastAutoAt` y `lastAutoStatus`. El dispositivo reserva cada intento antes del PWM, no reintenta resultados desconocidos y no acumula comidas perdidas. Las zonas con horario estacional y los planes de más de 16 rutinas o con colisiones se rechazan en Android. El firmware valida también límites, formato y colisiones.

`automatic_schedule.h` gestiona persistencia; `automatic_timing.h` contiene el cálculo real de fechas y ventanas. `automatic_timing_checks.h` verifica ese cálculo al compilar con `.\tools\firmware\Compile-Esp32.ps1 -VerifyScheduler`. Las llamadas de red se evitan mientras hay una apertura temporizada; conexión TLS y lectura MQTT tienen esperas acotadas. La latencia real debe medirse en la placa.


## Revisión integral del 24 de noviembre de 2026

La conexión inicial no sobrescribe un plan remoto diferente: un adulto confirma la sincronización en Comidas. El firmware conserva la activación de cada regla sin cambios cuando se sustituye otra, mediante `armedAt` interno en NVS; el protocolo enviado por Android no añade ese campo. Los planes anteriores usan su fecha global de activación como compatibilidad.

Las respuestas MQTT de una apertura manual se posponen hasta el cierre temporizado para evitar escrituras de red mientras el servo está abierto. Un ACK `applied` confirma la orden aplicada previamente al PWM, sin afirmar que siga abierto ni que haya entregado alimento. No se reintenta una apertura sin confirmación. Los resultados vigentes y los archivos modificados figuran en [el informe de revisión](revision-integral-2026-11-24.md).


## Apertura por reto y respaldo: protocolo vigente

El firmware añade `supportsChallengeFeeding`. La app usa `completeMeal` con `scheduleId`, `scheduledAt` en segundos Unix y `version`, además de UUID, sesión y caducidad. El ACK corresponde a la acción `completeMeal`. Las reglas incluyen `leadMinutes` y su hash cambia al editar la anticipación. La placa conserva una reserva por rutina y fecha compartida con el horario; no admite una segunda apertura por completar el reto o por reiniciar. No se envía una orden manual como sustitución si el firmware no confirma esta capacidad. Ver [flujo y límites](juego-servo.md).


## Configuración Wi-Fi con portal

El Wi-Fi del firmware actual se gestiona con WiFiManager y la configuración guardada en NVS. `secrets.h` conserva la credencial MQTT, pero sus antiguos defines de red Wi-Fi ya no se utilizan. El portal no expone la credencial MQTT ni cambia los horarios. Ver [WiFiManager en PetMin](wifi-manager.md).


### Portal automático a los 30 segundos

La versión `petmin-dual-wm-2` inicia la conexión guardada en segundo plano y abre el portal después de 30 segundos de fallo. Repite automáticamente el ciclo de intento y portal hasta conectar. Conserva una clave de acceso por placa en NVS, para usarla desde el teléfono sin Arduino IDE; la clave no se cambia al reiniciar y no se publica en el repositorio. Ver [la configuración vigente](wifi-manager.md).
