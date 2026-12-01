# Avisos anticipados de retos

Cada comida conserva su anticipación en Room (`notificationLeadMinutes`): 30 minutos por defecto y ajustable desde la programación. La UI permite 0–120 minutos. Aviso y acceso al reto usan la misma hora calculada; no se cambia la fecha de la comida ni se inventan rutinas.

`PetMinReminderScheduler` utiliza `setExactAndAllowWhileIdle` cuando Android permite alarmas exactas. En Android 12 o posterior comprueba `canScheduleExactAlarms`; si el acceso no está concedido o se produce una `SecurityException`, mantiene el aviso mediante `setAndAllowWhileIdle`. Las alarmas inexactas pueden retrasarse. Las restricciones del sistema y de batería siguen aplicando; no se promete entrega exacta en todos los dispositivos.

## Configurar en el teléfono

En **Comidas → Ajustes para adultos → Avisos de retos**:

1. Activar las notificaciones. En Android 13 o posterior se solicita el permiso de notificaciones; si ya está concedido, el botón abre sus ajustes. También se comprueba si el canal de misiones fue bloqueado.
2. En Android 12 o posterior, **Mejorar precisión de los avisos** abre el acceso especial **Alarmas y recordatorios**. El usuario decide si lo concede; PetMin no lo habilita automáticamente.
3. Al volver de Ajustes, se actualizan los estados y se reprograman las rutinas activas. El sistema también permite restaurarlas al conceder alarmas exactas, reiniciar, cambiar hora/zona o actualizar el paquete.

La app funciona con permiso de alarmas exactas denegado usando su alternativa inexacta. Sin permiso de notificaciones o con el canal bloqueado no se programa un aviso que Android no puede mostrar; los horarios permanecen guardados.

## Contenido y vigencia

- El aviso muestra el nombre real de la comida y su fecha/hora, con icono y color de PetMin y botón **Hacer el reto**. El botón y el aviso abren la misión correspondiente a esa cuenta, rutina y fecha.
- En la pantalla bloqueada se utiliza visibilidad privada. No se muestran gramos o estados de alimentación inventados.
- El aviso caduca 30 segundos después de la hora de la comida, usando la tolerancia ya existente para solicitar la apertura. Una alarma recibida después de esa ventana no anuncia un reto para abrir esa comida.
- No se notifica un reto completado. Al observar su finalización, el ViewModel retira su aviso una sola vez. Pausar, borrar o guardar cambios de una rutina retira su aviso anterior.
- Las alarmas de comidas únicas se consumen sin retirar inmediatamente la notificación recién publicada. Las rutinas recurrentes preparan el siguiente día seleccionado. Las marcas de entrega y las identidades por cuenta evitan avisos duplicados.

Las preguntas siguen obteniéndose de los paquetes habilitados de PetMin Learn. Tocar un aviso no abre el servo. Completar el reto usa el flujo existente de apertura confirmada; si el reto no se hace, el ESP32 mantiene su respaldo por horario únicamente cuando el plan fue confirmado en la placa. La notificación no afirma que hubo alimento dispensado.

## Archivos

- `data/PetMinReminderScheduler.kt`: alarmas, publicación, caducidad y restauración.
- `data/FeedingNotificationAccess.kt`: permisos globales, canal y alarmas exactas.
- `data/FeedingNotificationPolicy.kt`: vigencia e identidad de los avisos.
- `data/FeedingReminderScheduler.kt`, `viewmodel/FeedingViewModel.kt`: retirar avisos obsoletos/completados mediante la abstracción existente.
- `ui/components/FeedingNotificationSettings.kt`, `MainActivity.kt`: ajustes para adultos y recuperación al volver del sistema.
- `AndroidManifest.xml`: permiso especial y acciones de restauración.
- Pruebas: `FeedingNotificationPolicyTest.kt`, `FeedingReminderPlannerTest.kt` y suite existente de ViewModels/misiones.

## Verificación

Ejecutar pruebas unitarias, compilación del APK principal e instrumentado y lint. Instalar únicamente mediante `adb install -r` en un teléfono de uso diario; no utilizar el ejecutor conectado que puede retirar la app. La llegada real bajo bloqueo/Doze, los permisos elegidos por el adulto y el mecanismo ESP32 requieren una prueba con horarios reales definidos por el usuario. No se crean rutinas ficticias ni se envían aperturas para validar esta actualización.

Validación del 1 de diciembre de 2026: 182 pruebas unitarias correctas, cero fallos/errores; APK principal e instrumentado compilados; lint con cero errores y 32 advertencias. La versión final se actualizó en el teléfono con `adb install -r` y resultado Success. No se ejecutaron pruebas conectadas ni se borraron datos. La llegada real de un aviso y el acceso especial elegido por el usuario siguen pendientes de una comprobación con una rutina real.

Referencia: [alarmas y permisos de Android](https://developer.android.com/develop/background-work/services/alarms).
