# PetMin

<img src="app/src/main/res/drawable-nodpi/petmin_logo.png" alt="Logo oficial de PetMin" width="180" />

PetMin es una aplicación Android educativa para promover el cuidado responsable de perros y gatos reales. Reúne información básica de una mascota, organización de horarios de alimentación y contenidos educativos en una interfaz en español.

## Funcionalidades disponibles

- **Navegación:** cinco pestañas permanentes: Inicio, Comidas, Aprender, Juego y Mascota. Juego abre el reto libre y conserva el avance al cambiar de pestaña durante la sesión; las misiones de comida se abren desde «¡Reto listo!». El juego libre no envía órdenes al dispensador.

- **Perfil de mascota:** permite guardar, editar y eliminar nombre, especie y edad opcional en el dispositivo.
- **Horarios de alimentación:** el flujo «Plan de alimentación» permite preparar 2, 3 o una cantidad personalizada de comidas en una sola operación, añadir comidas a un plan existente y editar o quitar rutinas. Cada rutina conserva hora, porción visual ajustable, recurrencia y su cuestionario a la hora de la comida. La familia elige Poca, Media o Mucha y afina el nivel con un deslizador. El dibujo no equivale a gramos ni es una recomendación veterinaria. Los registros anteriores en gramos se conservan. Consulta [porciones visuales](docs/porciones-visuales.md) para el firmware necesario y la migración Room v7→v8.
- **Avisos y retos anticipados:** por defecto, el aviso y el acceso al reto se habilitan 30 minutos antes de comer. Un adulto puede ajustar la anticipación por comida. Tocar el aviso abre el reto disponible; el juego no adelanta ni condiciona la apertura automática del ESP32. Android puede retrasar las alarmas inexactas.
- **Widget de pantalla de inicio:** diseño celeste con el perrito, vista compacta o amplia según el tamaño y la letra del sistema. Muestra el próximo horario guardado y, en la vista amplia, la porción visual o el registro anterior en gramos. Abre Comidas al tocarlo, sin iniciar retos ni accionar el dispensador. Se puede añadir desde el selector de widgets del teléfono.
- **Misiones y progreso:** las ideas de cuidado en familia aparecen como recordatorio en Inicio. El reto del horario se puede comenzar o reanudar desde el botón flotante; el avance queda asociado a una ocurrencia y se guarda en Room. Una misión completada suma 10 puntos una sola vez.
- **Historial:** la aplicación distingue misiones educativas de entregas físicas. No registra una entrega como real sin una confirmación válida del ESP32.
- **Aprendizaje:** incluye un tutor conversacional que responde mediante Ollama y un reto libre que selecciona cinco preguntas aleatorias de un banco local revisado de 50. Las preguntas incluyen tres opciones y explicación; se evitan repeticiones hasta recorrer el banco completo. La selección del reto no depende de la conexión ni del tiempo de generación de Ollama. El chat ofrece un modo de prueba con perrito animado y burbuja, además del modo clásico. Las respuestas se validan y puntúan en la app; las misiones de comidas conservan su progreso local; la conservación de sus preguntas al reabrirlas sigue pendiente.
- **Persistencia local:** Room almacena perfil, rutinas, configuración no sensible del dispensador y ocurrencias/misiones mediante DAOs y repositorios, con ViewModels y StateFlow.

La aplicación está construida con Kotlin, Jetpack Compose y Material 3. La arquitectura existente organiza la presentación con MVVM y el acceso a datos y servicios mediante repositorios.

## Ollama

El tutor usa el modelo `petmin-educador:latest` a través de Ollama. En el emulador Android, la URL predeterminada `http://10.0.2.2:11434` apunta al equipo anfitrión. En un teléfono físico, configura desde el engranaje del chat la dirección IPv4 local de la computadora con Ollama; ambos equipos deben estar en la misma Wi-Fi y Ollama debe aceptar conexiones LAN. Consulta [`ai/ollama/README.md`](ai/ollama/README.md) para configurar Windows y el firewall.

Consulta [`ai/ollama/README.md`](ai/ollama/README.md) para los pasos de configuración y las propiedades locales opcionales. No agregues configuraciones locales ni credenciales al repositorio.

En **Aprender → Configurar Ollama → Usar emulador de Android Studio** puedes preparar `http://10.0.2.2:11434`; pulsa Guardar para aplicarlo. La dirección personalizada del teléfono se conserva hasta que guardes otra. Consulta [las pruebas en emulador](docs/pruebas-emulador.md) para preparar el dispositivo virtual y distinguir esta dirección del broker MQTT real. Las pruebas físicas de ESP32 se realizarán posteriormente.

## Requisitos

- Android Studio con soporte para el proyecto Android y Kotlin.
- JDK 17 para ejecutar Gradle 9.5.0.
- Android SDK Platform 37, que es el `compileSdk` del módulo.
- Un emulador o dispositivo Android compatible; el módulo declara `minSdk 24`.
- Para probar el tutor en el emulador o teléfono, Ollama activo con el modelo indicado; en teléfono también se requiere dirección LAN y acceso permitido en la red privada.

Las versiones de Android Gradle Plugin, Kotlin, Compose y Room están declaradas en `gradle/libs.versions.toml`; Gradle Wrapper fija Gradle 9.5.0.

## Compilar y ejecutar

Abre el proyecto en Android Studio, espera la sincronización de Gradle, selecciona un emulador o dispositivo y ejecuta la configuración `app`.

Desde PowerShell, en la raíz del repositorio, también puedes compilar la variante debug con:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Pruebas

El repositorio contiene pruebas unitarias y pruebas instrumentadas para validadores, ViewModels, persistencia Room, API de Ollama y navegación. Puedes ejecutarlas con:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Las pruebas instrumentadas requieren un emulador iniciado o un dispositivo conectado:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Estos son comandos disponibles; no implican que las pruebas se hayan ejecutado ni que hayan pasado en este cambio.

## Estado y pendientes

### Mi dispensador: preparación de integración

El engranaje de la cabecera abre **Configuración del dispensador**, con MQTT, **Mi dispensador** y una prueba de apertura. Alimentación conserva las rutinas y el calendario. El juego incluye el apartado **Historial y progreso**. La configuración conserva una arquitectura MVVM/StateFlow con repositorio, persistencia Room versionada y una interfaz `Esp32Transport` independiente de la pantalla. La interfaz representa los estados No configurado, Buscando, Conectando, Conectado, Desconectado y Error. La configuración local guarda únicamente un nombre y una dirección; no solicita ni almacena contraseñas Wi-Fi.

El formulario de configuración Room y su `Esp32Transport` siguen preparatorios. En Configuración, la tarjeta **Estado MQTT del ESP32** usa un repositorio MQTT separado y un ViewModel; permite conectar mediante TLS y consultar la telemetría. El reto se habilita con la anticipación elegida (30 minutos por defecto); completar preguntas no controla la apertura. El ESP32 ejecuta el plan automático después de confirmarlo. Configuración también permite una apertura manual únicamente de prueba, con confirmación explícita, telemetría reciente y respuesta del ESP32. Ollama no acciona el dispositivo.

- La sesión sobrevive a navegación y recreación de Activity. Paho reconecta tras una pérdida de red. La contraseña se conserva cifrada con Android Keystore en `noBackupFilesDir` para restablecer la conexión al abrir la app; **Desconectar** la borra. No se promete conexión permanente si Android detiene el proceso.
- Broker conectado y disponibilidad del ESP32 son estados distintos. La apertura requiere `online`, telemetría no retenida de los últimos 65 segundos, sesión del dispositivo y `servoEnabled=true`.
- **Reto y comida independientes:** cinco respuestas guardan la misión y sus puntos, sin enviar órdenes al servo. A la hora de cada comida, el firmware ejecuta la apertura temporizada del plan confirmado, incluso con la app cerrada. Se guardan horarios e intentos en NVS para no repetirlos tras reiniciar o reconectar. La confirmación de una orden al PWM no equivale a alimento entregado; se debe verificar el mecanismo real. Ver [reto anticipado y apertura automática](docs/juego-servo.md).
- El sketch actual `../Arduino/sketch_sep26a/sketch_sep26a.ino` incorpora GPIO 18, apertura 0°, cierre 90° y límite de 3000 ms, tomados del código provisional aportado por el usuario. El firmware cierra con temporizador sin `delay(3000)`. Las pruebas manuales cierran también ante pérdida de red; la apertura automática usa su temporizador local y no depende de MQTT. Estos parámetros viven en `servo_config.h`. Se debe verificar la mecánica y cargar el firmware en la placa antes de probarlo desde la app.

Consulta [el protocolo MQTT](docs/esp32-mqtt.md), [la seguridad y configuración de Mosquitto](docs/seguridad-broker-mqtt.md) y [la integración calendario → juego → servo](docs/juego-servo.md). La organización actual se describe en [pantallas del dispensador y del juego](docs/organizacion-pantallas.md). El broker debe permitir al usuario Android publicar en `/command` y leer `/availability`, `/state`, `/ack`; al dispositivo, leer `/command` y publicar en los otros tres.

### Rutinas gamificadas — estado actual de las fases A–D

- Alimentación incluye un calendario mensual con selección de fecha, marcadores de comidas y agenda cronológica. Admite rutinas semanales por días elegidos y comidas únicas, fecha inicial/final opcional, edición, pausa y eliminación. La migración Room v6→v7 añade esos campos sin borrar rutinas anteriores; los datos históricos mantienen su recurrencia semanal.
- `FeedingReminderPlanner` calcula comidas según días seleccionados y zona horaria local. Cada rutina y fecha local tiene una identidad de ocurrencia distinta; cada aviso abre su misión, y la finalización otorga puntos una sola vez. Las notificaciones se actualizan al editar o activar, y se cancelan al pausar o borrar.
- Room v2→v3 añade estado activo, asociación opcional con mascota, anticipación del aviso (30 minutos) y marcas de tiempo; v3→v4 crea `feeding_occurrences` con estado de misión, avance, finalización y puntos.
- La alarma usa `AlarmManager.setAndAllowWhileIdle`, que no requiere permiso de alarmas exactas. El aviso se calcula con el calendario y la zona horaria local; se reprograma al añadir, editar, pausar o eliminar una rutina y tras `BOOT_COMPLETED`, `TIME_SET` y `TIMEZONE_CHANGED`. Permiso denegado significa que el horario se guarda, pero el aviso no se programa. Android puede retrasar alarmas inexactas.
- Al abrir una notificación, PetMin inicia el reto correspondiente si su ventana está disponible. La anticipación es configurable por comida y se guarda en Room. Android puede retrasar los avisos; abrir el reto no adelanta la hora de comida.
- Inicio y Comidas muestran horarios reales. La sincronización del plan automático tiene estados de pendiente, confirmación y error. Cambiar o eliminar una rutina en la app no modifica la placa hasta que confirme el nuevo plan. Las rutinas en gramos requieren elegir una porción visual para sincronizarse. Se admiten hasta 16 rutinas sin colisiones y zonas sin cambios estacionales como Lima.

### Límites de seguridad y firmware

La IA y el reto no acceden al control del dispensador. Los horarios confirmados quedan en NVS; cada intento se reserva antes del PWM, sin repetirlo al reiniciar o reconectar. Un plan vacío confirmado elimina horarios automáticos. Tras un reinicio, el ESP32 necesita hora válida por NTP; mientras permanece encendido con reloj válido puede ejecutar sin la app y sin MQTT. Se omiten comidas con más de 30 segundos de retraso. La apertura y la cantidad real requieren comprobación física. El método de autenticación adulta verificable sigue pendiente.

El brief aporta una propuesta de conexiones (SG90 GPIO 18, HX711 DT 21/SCK 22, RC522 SPI y buzzer GPIO 15), pero el modelo de placa y el montaje eléctrico no se verificaron en el dispositivo físico. Antes de energizarlo, confirmar placa, fuente del servo, tierra común, niveles eléctricos, calibración de balanza y cableado. La integración juego–MQTT descrita arriba solo acciona el servo; no mide una entrega ni integra balanza, RFID o buzzer.

El usuario confirmó que el control manual anterior funcionó tras corregir las ACL. Falta verificar físicamente el nuevo flujo de reto anticipado y apertura automática por horario confirmado. Sigue pendiente un método de emparejamiento/autenticación adulta verificable. Para F hacen falta pruebas físicas de sensor, reinicio, desconexión, operación duplicada, atasco y confirmación de entrega. El simulador de transporte sigue solo en pruebas.

Las migraciones Room v1→v2→v3→v4 son explícitas y no usan fallback destructivo. Para completar la entrega TECSUP queda pendiente preparar un video narrado de 3 a 5 minutos que muestre el funcionamiento real del tutor educativo.

### Firmware junto al proyecto

La carpeta `Arduino` es hermana de `PetMin`: contiene `sketch_sep26a` y `libraries`. La prueba independiente del sensor HX711 se retiro; las librerias se conservan. Para compilar desde PetMin:

```powershell
.\tools\firmware\Compile-Esp32.ps1
```

El comando usa las librerias de esa carpeta y genera los binarios en `PetMin/build/esp32`, excluido de Git. No carga el firmware ni acciona la placa. Consulta [integracion del ESP32](docs/esp32-mqtt.md). No incluyas `secrets.h` al compartir el codigo.
