# WiFiManager: conexión automática y portal de PetMin

## Uso sin Arduino IDE

Al encenderse, el ESP32 intenta conectarse a la red conocida durante **30 segundos**, en segundo plano. Si consigue conexión, continúa con NTP y MQTT. Si no conecta, abre automáticamente la red protegida **PetMin-Config-XXXXXX**. No hace falta un comando serie para abrirla.

Conecta el teléfono a esa red y abre `http://192.168.4.1` (o la dirección que indica el portal). Selecciona tu red Wi-Fi de 2.4 GHz e introduce su contraseña. Los datos se guardan en NVS para los siguientes arranques. La configuración de MQTT sigue fuera del portal.

El punto de acceso mantiene una **clave propia de la placa**, generada aleatoriamente una sola vez y guardada en el espacio `petmin-wifi` de NVS. No cambia al abrir de nuevo el portal ni al reiniciar. Guarda la red en el teléfono para reutilizarla sin consultar Arduino IDE. La clave no es la del router ni la de MQTT; el portal sigue protegido.

Durante la comprobación de esta placa se puede guardar el acceso en `.env.wifi-portal.local`, un archivo privado excluido por `.gitignore`. No debe añadirse al repositorio ni incluirse en documentación pública. El firmware también puede mostrarlo localmente mediante WIFI, pero ese comando es opcional para diagnóstico.

## Ciclo automático

1. Intento de conexión con la red guardada: 30 segundos, sin bloquear el loop.
2. Si no conecta, portal protegido durante aproximadamente tres minutos.
3. Si termina el portal sin conexión, nuevo intento de 30 segundos con la red guardada.
4. Si sigue sin conectar, el portal se abre otra vez automáticamente con la misma clave.

También se aplica una espera de 30 segundos ante pérdida sostenida de una conexión. Al recuperar una red conocida, no se abre un portal innecesario. Las solicitudes de guardado desde WiFiManager tienen su propia espera limitada a 10 segundos.

`WIFI?` es una consulta opcional de solo lectura: indica conexión, portal activo, tiempo del portal y tiempo restante del intento de red guardada. No revela nombres de red ni contraseñas. WIFI sigue disponible como apertura manual, pero no es necesario para el ciclo automático.

## Control y persistencia

WiFiManager 2.0.17 funciona en modo de portal no bloqueante. El primer intento comienza con `WiFi.begin()` sobre la red guardada; no se usa el fallback inmediato de `autoConnect`, que podía abrir el portal antes de cumplir los 30 segundos si no había credenciales.

El loop atiende el portal después de comprobar horarios, cierre del servo y ACK pendientes. No entra en procesamiento de red durante una apertura temporizada. Antes de configurar Wi-Fi se cierra la sesión MQTT; después se negocia una sesión nueva y se espera telemetría real.

Se conservan `petmin-auto`, los intentos y horarios, el archivo real `secrets.h` y los parámetros de `servo_config.h`. No se utilizan los antiguos defines Wi-Fi del código. La clave de acceso se mantiene con contraseña; si no puede cargarse o guardarse correctamente, no se degrada a un portal sin protección. No se llama a `resetSettings` ni a un borrado global de NVS.

## Archivos de esta actualización

En `../Arduino/sketch_sep26a/`: `wifi_provisioning.h`, `wifi_portal_policy.h` y `sketch_sep26a.ino` (identificación `petmin-dual-wm-2`). Documentación: `README.md`, `docs/esp32-mqtt.md` y este documento. El archivo privado de acceso no se versiona. No se modifica Android, Room, Glance, Ollama ni la credencial MQTT.

## Verificación

```powershell
.\tools\firmware\Compile-Esp32.ps1 -VerifyScheduler
```

La versión compila para `esp32:esp32:esp32` con **40 comprobaciones C++**: 28 de los horarios y 12 del portal, plazo de 30 segundos, red saludable, portal ya abierto y desbordamiento de millis. Programa: **1 159 969 bytes (88%)**; globales: **52 364 bytes (15%)**. Se mantiene la partición actual.

La prueba física consulta el estado mediante WIFI?, sin usar WIFI para activar el portal, y comprueba espera inicial, apertura automática y recuperación tras expirar. No introduce contraseñas nuevas, no borra redes ni solicita alimento. La conexión a una red nueva requiere que el propietario introduzca sus datos desde el teléfono.

Referencias: [WiFiManager](https://github.com/tzapu/WiFiManager) y [ejemplo oficial de portal no bloqueante](https://github.com/tzapu/WiFiManager/blob/master/examples/NonBlocking/AutoConnectNonBlocking/AutoConnectNonBlocking.ino).


### Resultado físico de esta versión

Se cargó y verificó por hash en el ESP32 de COM4. Tras corregir la conexión USB, la carga se realizó a 115200 baudios. La comprobación con reinicio normal observó el plazo de conexión guardada y la apertura automática a los 32,1 segundos del reinicio, incluyendo el arranque y la creación del punto de acceso; no se envió WIFI para abrirlo.

También se observó el cierre del portal, un nuevo intento de conexión de 30 segundos y la reapertura automática. La clave fue la misma entre las sesiones. El acceso quedó en `.env.wifi-portal.local`; se comprobó que Git lo excluye y no se publicaron sus valores. Con guardar esa red y su clave en el teléfono, no hace falta consultar Arduino IDE en cada configuración.

En esta prueba no hubo conexión a una red conocida disponible (`knownNetworkConnected=false`); queda introducir una red propia desde el portal para recuperar NTP y MQTT. No se enviaron órdenes de alimento ni se modificaron SSID, contraseña del router, credenciales MQTT o parámetros del servo. `git diff --check` pasó. La compilación con 40 comprobaciones no dejó errores de código pendientes.
