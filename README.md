# PetMin

La entrada a la app incluye **iniciar sesión, crear cuenta y recuperar contraseña** con Firebase Authentication. Una persona adulta administra la cuenta. La sesión se conserva con el SDK y se puede cerrar desde el icono de persona en la cabecera. Los perfiles, horarios y puntos siguen guardados en Room por cuenta y dispositivo; iniciar sesión en otro teléfono no los sincroniza. La primera cuenta que entre conserva los datos anteriores de esta instalación.

Configuración, separación de datos y comprobaciones: [Cuentas de PetMin](docs/autenticacion.md). El repositorio incluye `app/google-services.json`, la configuración de cliente Android del proyecto Firebase `petmin-eb99b`, para que las compilaciones desde GitHub tengan el mismo servicio de cuentas. No contiene claves administrativas ni contraseñas. El proveedor de correo y contraseña debe estar habilitado en Firebase. Descarga el APK actualizado desde **Releases**, no desde una copia anterior compartida fuera de la versión publicada.

<img src="app/src/main/res/drawable-nodpi/petmin_logo.png" alt="Logo oficial de PetMin" width="180" />

PetMin es una aplicación Android educativa para promover el cuidado responsable de perros y gatos reales. Reúne información básica de una mascota, organización de horarios de alimentación y contenidos educativos en una interfaz en español.

## Funcionalidades disponibles

- **Navegación:** cinco pestañas permanentes: Inicio, Comidas, Aprender, Juego y Mascota. Juego abre el reto libre y conserva el avance al cambiar de pestaña durante la sesión; las misiones de comida se abren desde «¡Reto listo!». El juego libre no envía órdenes al dispensador.

- **Perfil de mascota:** permite guardar, editar y eliminar nombre, especie y edad opcional en el dispositivo.
- **Horarios de alimentación:** el flujo «Plan de alimentación» permite preparar 2, 3 o una cantidad personalizada de comidas en una sola operación, añadir comidas a un plan existente y editar o quitar rutinas. Cada rutina conserva hora, porción visual ajustable, recurrencia y su cuestionario a la hora de la comida. La familia elige Poca, Media o Mucha y afina el nivel con un deslizador. El dibujo es orientativo y controla el tiempo de apertura del servo. Las rutinas sin porción visual deben ajustarse antes de activarlas. Consulta [porciones visuales](docs/porciones-visuales.md) para el firmware necesario y la migración Room v9→v10.
- **Avisos y retos anticipados:** por defecto, el aviso y el acceso al reto se habilitan 30 minutos antes de comer. Un adulto puede ajustar la anticipación por comida y habilitar la precisión de alarmas en Android. El aviso incluye acceso directo al reto, caduca y se retira al completarlo o editar la rutina. El ESP32 conserva el horario confirmado como respaldo sin repetir la apertura. Ver [notificaciones](docs/notificaciones.md).
- **Widget de pantalla de inicio:** diseño celeste con el perrito, vista compacta o amplia según el tamaño y la letra del sistema. Muestra el próximo horario guardado y, en la vista amplia, la porción visual o su estado pendiente de ajuste. Abre Comidas al tocarlo, sin iniciar retos ni accionar el dispensador. Se puede añadir desde el selector de widgets del teléfono.
- **Misiones y progreso:** las ideas de cuidado en familia aparecen como recordatorio en Inicio. El reto del horario se puede comenzar o reanudar desde el botón flotante; el avance queda asociado a una ocurrencia y se guarda en Room. Una misión completada suma 10 puntos una sola vez.
- **Historial:** la aplicación distingue misiones educativas de entregas físicas. No registra una entrega como real sin una confirmación válida del ESP32.
- **Aprendizaje:** Pet IA responde con Gemini o Groq mediante sus API por Internet. El juego obtiene preguntas de PetMin Learn con la cuenta de Firebase, registra respuestas y conserva los retos guardados. El tutor no controla el dispensador.
- **Persistencia local:** Room almacena perfil, rutinas, configuración no sensible del dispensador y ocurrencias/misiones mediante DAOs y repositorios, con ViewModels y StateFlow.

La aplicación está construida con Kotlin, Jetpack Compose y Material 3. La arquitectura existente organiza la presentación con MVVM y el acceso a datos y servicios mediante repositorios.

## Paquetes de preguntas de PetMin Learn

El juego obtiene cinco preguntas nuevas de PetMin Learn para la cuenta de Firebase. Cada cuenta empieza con 45 preguntas gratuitas y puede habilitar paquetes de prueba organizados por curso, tema y subtema; los paquetes nuevos requieren 150 preguntas aprobadas del mismo tema. Responder marca una pregunta como usada, sin repetirla en retos nuevos. Las cuatro alternativas se mezclan sin repetir consecutivamente la posición correcta ni usar un ciclo fijo. Las compras siguen siendo **simuladas**, sin cobros reales.

Consulta [el catálogo completo y el panel de aprendizaje](docs/petmin-learn-catalogo-completo.md) para los once temas de 150 preguntas, el diseño del panel, las pruebas y la publicación de la entrega actual. [La guía del marketplace](docs/petmin-learn-marketplace.md) describe las reglas del juego. Los retos anteriores conservan sus preguntas y la compra no acciona el ESP32. El agotamiento de preguntas no cambia el respaldo por horario confirmado en la placa.

## Pet IA con Gemini o Groq

El tutor usa Gemini si tiene una clave configurada; en caso contrario usa Groq si está configurado. Si no hay una clave disponible, muestra un error de configuración. Ya no conecta con servidores locales de modelos ni necesita la computadora encendida.

Configura en `local.properties` las propiedades `GEMINI_API_KEY` / `GEMINI_MODEL` o `GROQ_API_KEY` / `GROQ_MODEL`. No publiques claves ni el archivo local. El emulador y el teléfono usan Internet. Las preguntas del juego se obtienen de PetMin Learn de forma independiente del chat.

Las claves se incorporan al compilar: después de configurarlas, genera e instala un APK nuevo. La copia de desarrollo revisada el 3 de diciembre de 2026 no tenía claves configuradas; el tutor muestra ese estado en lugar de intentar una conexión local o inventar respuestas.

El módulo compartido se encuentra en `app/src/main/java/com/tecsup/petmin/data/education`: `TutorChatApi.kt` contiene Gemini/Groq y la selección del proveedor; `TutorChatRepository.kt` mantiene el repositorio educativo. Se conservaron los campos de preguntas, los snapshots de misiones y la clave histórica del historial. Se retiraron el cliente y la configuración de Ollama, sus instrucciones de instalación y sus pruebas específicas; se adaptaron ViewModels, navegación, pruebas y documentación. HTTP de desarrollo queda limitado a los servidores locales de Learn y de pruebas.

Verificación de la eliminación: 211 pruebas unitarias aprobadas; APK y pruebas instrumentadas compilados; lint sin errores y con 45 advertencias. El APK se revisó para confirmar que no contiene el cliente retirado, sus campos de configuración ni su endpoint. Entrega: `build/apk/PetMin-Gemini-Groq-debug.apk`. No se probaron respuestas reales de las API porque todavía falta una clave, y no se instaló esta entrega porque el teléfono ya no estaba conectado.

## Requisitos

- Android Studio con soporte para el proyecto Android y Kotlin.
- JDK 17 para ejecutar Gradle 9.5.0.
- Android SDK Platform 37, que es el `compileSdk` del módulo.
- Un emulador o dispositivo Android compatible; el módulo declara `minSdk 24`.
- Para el tutor: Internet y una API configurada de Gemini o Groq. Para el juego: acceso a PetMin Learn y sesión de Firebase.

Las versiones de Android Gradle Plugin, Kotlin, Compose y Room están declaradas en `gradle/libs.versions.toml`; Gradle Wrapper fija Gradle 9.5.0.

## Compilar y ejecutar

Abre el proyecto en Android Studio, espera la sincronización de Gradle, selecciona un emulador o dispositivo y ejecuta la configuración `app`.

Desde PowerShell, en la raíz del repositorio, también puedes compilar la variante debug con:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Pruebas

El repositorio contiene pruebas unitarias y pruebas instrumentadas para validadores, ViewModels, persistencia Room, servicios del tutor y navegación. Puedes ejecutarlas con:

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

El formulario de configuración Room y su `Esp32Transport` siguen preparatorios. En Configuración, la tarjeta **Estado MQTT del ESP32** usa un repositorio MQTT separado y un ViewModel; permite conectar mediante TLS y consultar la telemetría. El reto se habilita con la anticipación elegida (30 minutos por defecto); completar el reto solicita una apertura anticipada de esa comida. El ESP32 usa el horario confirmado como respaldo y evita una segunda apertura. Configuración también permite una apertura manual únicamente de prueba, con confirmación explícita, telemetría reciente y respuesta del ESP32. La IA no acciona el dispositivo.

- La sesión sobrevive a navegación y recreación de Activity. Paho reconecta tras una pérdida de red. La contraseña se conserva cifrada con Android Keystore en `noBackupFilesDir` para restablecer la conexión al abrir la app; **Desconectar** la borra. No se promete conexión permanente si Android detiene el proceso.
- Broker conectado y disponibilidad del ESP32 son estados distintos. La apertura requiere `online`, telemetría no retenida de los últimos 65 segundos, sesión del dispositivo y `servoEnabled=true`.
- **Dos caminos, una apertura:** cinco respuestas correctas guardan la misión y solicitan atender esa comida. Si aún no se atendió, el firmware abre a su hora programada, incluso con la app cerrada. Ambos caminos comparten la reserva persistente del ESP32. Se guardan horarios e intentos en NVS para no repetirlos tras reiniciar o reconectar. La confirmación de una orden al PWM no equivale a alimento entregado; se debe verificar el mecanismo real. Ver [reto anticipado y apertura automática](docs/juego-servo.md).
- El sketch actual `../Arduino/sketch_sep26a/sketch_sep26a.ino` incorpora GPIO 18, apertura 0°, cierre 90° y límite de 3000 ms, tomados del código provisional aportado por el usuario. El firmware cierra con temporizador sin `delay(3000)`. Las pruebas manuales cierran también ante pérdida de red; la apertura automática usa su temporizador local y no depende de MQTT. Estos parámetros viven en `servo_config.h`. Se debe verificar la mecánica y cargar el firmware en la placa antes de probarlo desde la app.

Consulta [el protocolo MQTT](docs/esp32-mqtt.md), [la seguridad y configuración de Mosquitto](docs/seguridad-broker-mqtt.md) y [la integración calendario → juego → servo](docs/juego-servo.md). La organización actual se describe en [pantallas del dispensador y del juego](docs/organizacion-pantallas.md). El broker debe permitir al usuario Android publicar en `/command` y leer `/availability`, `/state`, `/ack`; al dispositivo, leer `/command` y publicar en los otros tres.

### Rutinas gamificadas — estado actual de las fases A–D

- Alimentación incluye un calendario mensual con selección de fecha, marcadores de comidas y agenda cronológica. Admite rutinas semanales por días elegidos y comidas únicas, fecha inicial/final opcional, edición, pausa y eliminación. La migración Room v6→v7 añade esos campos sin borrar rutinas anteriores; los datos históricos mantienen su recurrencia semanal.
- `FeedingReminderPlanner` calcula comidas según días seleccionados y zona horaria local. Cada rutina y fecha local tiene una identidad de ocurrencia distinta; cada aviso abre su misión, y la finalización otorga puntos una sola vez. Las notificaciones se actualizan al editar o activar, y se cancelan al pausar o borrar.
- Room v2→v3 añade estado activo, asociación opcional con mascota, anticipación del aviso (30 minutos) y marcas de tiempo; v3→v4 crea `feeding_occurrences` con estado de misión, avance, finalización y puntos.
- La alarma usa `setExactAndAllowWhileIdle` cuando está permitido y `setAndAllowWhileIdle` como alternativa. Se calcula con el calendario y la zona local; se restaura tras reinicio, cambios de hora/zona, actualización de la app y concesión del acceso especial. Los ajustes para adultos muestran el estado de notificaciones y precisión. Sin notificaciones o con el canal bloqueado, el horario se guarda pero no se programa el aviso; sin acceso a alarmas exactas, Android puede retrasarlo.
- Al abrir una notificación, PetMin inicia el reto correspondiente si su ventana está disponible. La anticipación es configurable por comida y se guarda en Room. Android puede retrasar los avisos; abrir el reto no acciona el servo; completarlo puede anticipar la apertura de esa comida, con confirmación real del ESP32.
- Inicio y Comidas muestran horarios reales. La sincronización del plan automático tiene estados de pendiente, confirmación y error. Cambiar o eliminar una rutina en la app no modifica la placa hasta que confirme el nuevo plan. Todas las rutinas activas necesitan una porción visual válida para sincronizarse. Se admiten hasta 16 rutinas sin colisiones y zonas sin cambios estacionales como Lima.

### Límites de seguridad y firmware

La IA no accede al control del dispensador. El cuestionario validado puede solicitar la apertura de una comida concreta; el firmware arbitra esa solicitud y el respaldo por horario. Los horarios confirmados quedan en NVS; cada intento se reserva antes del PWM, sin repetirlo al reiniciar o reconectar. Un plan vacío confirmado elimina horarios automáticos. Tras un reinicio, el ESP32 necesita hora válida por NTP; mientras permanece encendido con reloj válido puede ejecutar sin la app y sin MQTT. Se omiten comidas con más de 30 segundos de retraso. La apertura y la cantidad real requieren comprobación física. El método de autenticación adulta verificable sigue pendiente.

El brief aporta una propuesta de conexiones (SG90 GPIO 18, HX711 DT 21/SCK 22, RC522 SPI y buzzer GPIO 15), pero el modelo de placa y el montaje eléctrico no se verificaron en el dispositivo físico. Antes de energizarlo, confirmar placa, fuente del servo, tierra común, niveles eléctricos, calibración de balanza y cableado. La integración juego–MQTT descrita arriba solo acciona el servo; no mide una entrega ni integra balanza, RFID o buzzer.

El usuario confirmó que el control manual anterior funcionó tras corregir las ACL. Falta verificar físicamente el nuevo flujo de reto anticipado y apertura automática por horario confirmado. Sigue pendiente un método de emparejamiento/autenticación adulta verificable. Para F hacen falta pruebas físicas de sensor, reinicio, desconexión, operación duplicada, atasco y confirmación de entrega. El simulador de transporte sigue solo en pruebas.

Las migraciones Room v1→v2→v3→v4 son explícitas y no usan fallback destructivo. Para completar la entrega TECSUP queda pendiente preparar un video narrado de 3 a 5 minutos que muestre el funcionamiento real del tutor educativo.

### Firmware junto al proyecto

La carpeta `Arduino` es hermana de `PetMin`: contiene `sketch_sep26a` y `libraries`. La prueba independiente del sensor HX711 se retiro; las librerias se conservan. Para compilar desde PetMin:

```powershell
.\tools\firmware\Compile-Esp32.ps1
```

El comando usa las librerias de esa carpeta y genera los binarios en `PetMin/build/esp32`, excluido de Git. No carga el firmware ni acciona la placa. Consulta [integracion del ESP32](docs/esp32-mqtt.md). No incluyas `secrets.h` al compartir el codigo.


## Revisión integral del 24 de noviembre de 2026

Se resolvieron conflictos de integración que impedían compilar, errores de guardado y recuperación del reto, manejo de fallos de Room y sincronización de horarios. Room v9 añade una copia de las preguntas de cada misión sin borrar registros: al reabrir conserva preguntas y avance. Los retos antiguos en progreso sin preguntas guardadas se reinician con un aviso explícito; los completados conservan sus puntos.

Conectar una instalación nueva no reemplaza automáticamente los horarios que tenga el ESP32. Si el plan local difiere, una persona adulta usa **Confirmar y sincronizar horarios** en Comidas. Los cambios guardados durante la sesión intentan sincronizarse cuando hay comunicación válida. Si la app se cierra antes de confirmarlos, al volver se debe comprobar y confirmar la sincronización. Un plan vacío requiere la misma confirmación para quitar los horarios de la placa.

La revisión también endurece la validación y caducidad de telemetría, permite cancelar peticiones del tutor, limita respuestas excesivas y mejora el espacio del chat y del widget compacto. El firmware conserva la activación de rutinas sin cambios y pospone publicaciones MQTT durante aperturas temporizadas. El informe con archivos modificados, pruebas y límites está en [revisión integral](docs/revision-integral-2026-11-24.md).


## Dos métodos de apertura de cada comida

El reto programado completado puede abrir la compuerta antes de la hora. Si no se realiza o no se envía la orden, el ESP32 conserva el respaldo a la hora programada. El firmware comparte una reserva persistente para no abrir dos veces, incluso tras reiniciar o editar la hora de la misma rutina. Se requiere cargar el firmware actualizado y confirmar el plan en Comidas; un reto libre no acciona el dispensador. Consulta [el flujo vigente, archivos y pruebas](docs/juego-servo.md).


## Widget con Jetpack Glance

El widget de inicio utiliza Jetpack Glance, con tamaños adaptables, logo oficial y la próxima comida real observada desde Room. Mantiene estados vacío y de error y permite abrir Comidas. Conserva el componente del proveedor para los widgets ya añadidos. La única vista XML restante se usa como previsualización del selector; la interfaz se compone en Kotlin. Ver [implementación y comprobaciones](docs/widget.md).


## Wi-Fi del ESP32 con WiFiManager

Al arrancar, intenta la red guardada durante 30 segundos y abre automáticamente un portal protegido si no conecta. Si el portal termina sin configuración, vuelve a intentar y reabrir automáticamente; no requiere Arduino IDE. La clave propia de la placa se conserva en NVS para guardar la red en el teléfono. El acceso de desarrollo se entrega en un archivo local `.env.wifi-portal.local`, excluido de Git. Se mantienen MQTT, los horarios y el cierre temporizado. Ver [uso y comprobaciones](docs/wifi-manager.md).
