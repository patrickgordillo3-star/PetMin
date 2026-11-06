# Protocolo MQTT del ESP32

Base: `petmin/v1/devices/esp32-001`. Transporte TLS, puerto 8883, validación de certificado y credenciales diferentes por rol. No publicar credenciales en Git.

| Sufijo | Emisor | Contenido |
| --- | --- | --- |
| `/availability` | ESP32 | `online` retenido; Last Will `offline` retenido |
| `/state` | ESP32 | JSON no retenido: `deviceId`, `wifiRssi`, `uptimeSeconds`, `servoEnabled`, `sessionId`, `servoTarget` |
| `/command` | Android | JSON no retenido, QoS 0: `id` UUID, `action` (`open`/`close`), `sessionId`, `expiresAt` (Unix segundos) |
| `/ack` | ESP32 | JSON no retenido: `deviceId`, `sessionId`, `id`, `action`, `status` (`applied`/`rejected`) |

El ESP32 cambia `sessionId` en cada conexión. Rechaza comandos de otras sesiones o caducados y vencimientos a más de 15 segundos. Android genera órdenes que caducan a los 10 segundos y espera ACK hasta 10 segundos tras publicar. Los relojes deben estar sincronizados; el firmware utiliza NTP. No reintentar automáticamente una operación cuyo resultado sea desconocido. Nunca retener órdenes en el broker.

El firmware registra hasta 32 órdenes aplicadas en RAM y limita aperturas; rechaza nuevas aperturas mientras está abierto y cierres cuando ya está cerrado. La duración máxima y los ángulos se configuran únicamente en firmware. El cierre automático funciona sin instrucciones del teléfono y se comprueba en cada vuelta del loop; las operaciones de red pueden introducir latencia y debe medirse en hardware. Un ACK `applied` confirma la escritura al PWM, sin sensor de posición ni medición de comida.

## Sketch local

El sketch está en la carpeta Arduino del usuario: `sketch_sep26a`. Instalar ESP32 core, ESP32Servo, ArduinoJson 6.21.6 y PubSubClient. `secrets.h` contiene únicamente las credenciales locales, está excluido mediante `.gitignore` y dispone de `secrets.h.example`. `servo_config.h` usa los valores del sketch provisional: GPIO 18, cerrado 0°, abierto 90°, máximo 3000 ms. No se integran RFID, HX711 ni buzzer en este cambio.

## Verificación en el equipo real (pendiente)

1. Confirmar modelo de placa, cableado, alimentación del servo y mecanismo; compilar para la placa real y cargar el sketch actualizado. La compilación genérica `esp32:esp32:esp32` solo comprueba compatibilidad con ESP32 Dev Module.
2. Verificar ACL: Android lee availability/state/ack y escribe command; ESP32 hace lo inverso. No dar al usuario Android permiso para suplantar telemetría ni ACK.
3. Abrir la app, conectar MQTT y esperar telemetría real. Girar y navegar: la sesión debe mantenerse. Cerrar y reabrir: se intenta reconectar con la credencial cifrada.
4. Completar las cinco respuestas del juego de una comida vigente: comprobar movimiento 0°→90° y retorno a 0° aproximadamente a los tres segundos. El control manual fue retirado. Ninguna prueba debe registrar gramos ni alimento entregado en Room.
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

El control manual anterior fue probado satisfactoriamente por el usuario tras corregir las ACL. La app ahora vincula la apertura al cuestionario de una comida. Ver [juego-servo.md](juego-servo.md) para el flujo, la reserva persistente, las pruebas y los archivos de esta actualización. El protocolo del firmware no cambia.
