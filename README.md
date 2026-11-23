# PetMin

PetMin es una aplicación Android educativa para promover el cuidado responsable de perros y gatos reales. Reúne información básica de una mascota, organización de horarios de alimentación y contenidos educativos en una interfaz en español.

## Funcionalidades disponibles

- **Navegación:** cinco pestañas permanentes: Inicio, Comidas, Aprender, Juego y Mascota. Juego abre el reto libre y conserva el avance al cambiar de pestaña durante la sesión; las misiones de comida se abren desde «¡Reto listo!». El juego libre no envía órdenes al dispensador.

- **Perfil de mascota:** permite guardar, editar y eliminar nombre, especie y edad opcional en el dispositivo.
- **Horarios de alimentación:** el flujo «Plan de alimentación» permite preparar 2, 3 o una cantidad personalizada de comidas en una sola operación, añadir comidas a un plan existente y editar o quitar rutinas. Cada rutina conserva hora, gramos, recurrencia y su cuestionario a la hora de la comida. Los gramos los define la familia; la aplicación no calcula una ración veterinaria.
- **Avisos educativos:** Android programa el aviso 30 minutos antes de la fecha y hora del desafío de alimentación, incluso si el aviso corresponde al día anterior. Si se guarda un horario con menos de 30 minutos de margen, se programa un único aviso inmediato. Tocar el aviso abre el calendario en la fecha del desafío; el reto queda disponible a su hora original. Android puede retrasar estas alarmas inexactas.
- **Widget de pantalla de inicio:** muestra el próximo horario de comida guardado y abre PetMin al tocarlo. Se puede añadir desde el selector de widgets del teléfono.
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

El formulario de configuración Room y su `Esp32Transport` siguen preparatorios. En Configuración, la tarjeta **Estado MQTT del ESP32** usa un repositorio MQTT separado y un ViewModel; permite conectar mediante TLS y consultar la telemetría. El flujo de comidas requiere completar las cinco preguntas de una comida vigente. Configuración también permite una apertura manual únicamente de prueba, con confirmación explícita, telemetría reciente y respuesta del ESP32. Ollama no acciona el dispositivo.

- La sesión sobrevive a navegación y recreación de Activity. Paho reconecta tras una pérdida de red. La contraseña se conserva cifrada con Android Keystore en `noBackupFilesDir` para restablecer la conexión al abrir la app; **Desconectar** la borra. No se promete conexión permanente si Android detiene el proceso.
- Broker conectado y disponibilidad del ESP32 son estados distintos. La apertura requiere `online`, telemetría no retenida de los últimos 65 segundos, sesión del dispositivo y `servoEnabled=true`.
- **Cuestionario de comida:** al guardar la quinta respuesta correcta, `LearnViewModel` solicita la apertura a `MealServoRepository`. Un cuestionario libre o una misión ya completada no envían órdenes. La rutina debe seguir activa, sin cambios de hora/cantidad, en la fecha local actual y no haber sido reemplazada por una comida posterior. Una orden enviada no es una orden confirmada. El ACK solo confirma que el firmware aplicó el objetivo al PWM; no prueba movimiento físico ni alimento entregado. Tras un error/timeout no se reenvía la orden automáticamente.
- El sketch local `sketch_sep26a` incorpora GPIO 18, apertura 90°, cierre 0° y límite de 3000 ms, tomados del código provisional aportado por el usuario. El firmware cierra con temporizador sin `delay(3000)` y también al detectar pérdida de Wi-Fi/MQTT. Estos parámetros viven en `servo_config.h`. Se debe verificar la mecánica y cargar el firmware en la placa antes de probarlo desde la app.

Consulta [el protocolo MQTT](docs/esp32-mqtt.md), [la seguridad y configuración de Mosquitto](docs/seguridad-broker-mqtt.md) y [la integración calendario → juego → servo](docs/juego-servo.md). La organización actual se describe en [pantallas del dispensador y del juego](docs/organizacion-pantallas.md). El broker debe permitir al usuario Android publicar en `/command` y leer `/availability`, `/state`, `/ack`; al dispositivo, leer `/command` y publicar en los otros tres.

### Rutinas gamificadas — estado actual de las fases A–D

- Alimentación incluye un calendario mensual con selección de fecha, marcadores de comidas y agenda cronológica. Admite rutinas semanales por días elegidos y comidas únicas, fecha inicial/final opcional, edición, pausa y eliminación. La migración Room v6→v7 añade esos campos sin borrar rutinas anteriores; los datos históricos mantienen su recurrencia semanal.
- `FeedingReminderPlanner` calcula comidas según días seleccionados y zona horaria local. Cada rutina y fecha local tiene una identidad de ocurrencia distinta; cada aviso abre su misión, y la finalización otorga puntos una sola vez. Las notificaciones se actualizan al editar o activar, y se cancelan al pausar o borrar.
- Room v2→v3 añade estado activo, asociación opcional con mascota, anticipación del aviso (30 minutos) y marcas de tiempo; v3→v4 crea `feeding_occurrences` con estado de misión, avance, finalización y puntos.
- La alarma usa `AlarmManager.setAndAllowWhileIdle`, que no requiere permiso de alarmas exactas. El aviso se calcula con el calendario y la zona horaria local; se reprograma al añadir, editar, pausar o eliminar una rutina y tras `BOOT_COMPLETED`, `TIME_SET` y `TIMEZONE_CHANGED`. Permiso denegado significa que el horario se guarda, pero el aviso no se programa. Android puede retrasar alarmas inexactas.
- Al abrir una notificación, PetMin navega a Comidas y selecciona la fecha del desafío. El aviso no crea ni inicia una misión por adelantado. A la hora programada, «¡Reto listo!» permite comenzar o recuperar la misión. La misión registra cada respuesta correcta para recuperar el avance tras cerrar la app. La finalización con cinco respuestas correctas otorga 10 puntos solo en la primera finalización. Los avisos entregados se identifican por rutina y fecha/hora para evitar repeticiones al reabrir la app; las rutinas recurrentes programan después su siguiente aviso.
- Inicio y Alimentación muestran la próxima comida activa real. El historial diferencia el progreso de misiones de entregas físicas; no inventa ninguna entrega. La misión de la comida vigente solicita una apertura solo después de cinco respuestas correctas. La familia debe comprobar la alimentación de la mascota si el juego no se completa o falla MQTT.

### Límites de seguridad y firmware

La integración usa preguntas del banco educativo local para habilitar una comida; el tutor de IA no controla el dispositivo. Room reserva atómicamente un único intento antes de publicar. Una interrupción o un ACK ausente no provoca reenvíos automáticos. El estado `SERVO_APPLIED` confirma la orden al PWM, sin demostrar gramos dispensados ni movimiento mediante sensor. No se implementó autenticación adulta verificable en este cambio. Android y el teléfono no garantizan alimentación si están apagados, sin permisos, sin red o si el juego no se completa. La [revisión del proyecto](docs/revision-proyecto-2026-11-19.md) detalla los pendientes, incluida la conservación de las preguntas al reabrir una misión.

El brief aporta una propuesta de conexiones (SG90 GPIO 18, HX711 DT 21/SCK 22, RC522 SPI y buzzer GPIO 15), pero el modelo de placa y el montaje eléctrico no se verificaron en el dispositivo físico. Antes de energizarlo, confirmar placa, fuente del servo, tierra común, niveles eléctricos, calibración de balanza y cableado. La integración juego–MQTT descrita arriba solo acciona el servo; no mide una entrega ni integra balanza, RFID o buzzer.

El usuario confirmó que el control manual anterior funcionó tras corregir las ACL. Falta verificar físicamente el nuevo flujo completo calendario–juego–servo. Sigue pendiente un método de emparejamiento/autenticación adulta verificable. Para F hacen falta pruebas físicas de sensor, reinicio, desconexión, operación duplicada, atasco y confirmación de entrega. El simulador de transporte sigue solo en pruebas.

Las migraciones Room v1→v2→v3→v4 son explícitas y no usan fallback destructivo. Para completar la entrega TECSUP queda pendiente preparar un video narrado de 3 a 5 minutos que muestre el funcionamiento real del tutor educativo.
