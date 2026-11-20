# Organización de pantallas y prueba del dispensador

## Navegación

- **Alimentación:** Rutinas con cariño, calendario, comidas del día y sus controles de edición/avisos. Se retiraron de esta pantalla MQTT, Mi dispensador, Historial de alimentación y Progreso de misiones.
- **Configuración del dispensador:** acceso mediante el engranaje en la cabecera desde cualquier pestaña. Reúne Mi dispensador, MQTT, prueba de apertura y la configuración local existente. El botón Volver y el botón Atrás del sistema cierran este apartado. La conexión local preparatoria se identifica separadamente del canal MQTT real.
- **Aprender:** chat educativo de Ollama. La barra de pestañas permanece visible; su engranaje permite introducir una dirección de teléfono o preparar la dirección de Ollama para el emulador.
- **Juego → Historial y progreso:** pestaña independiente con el reto libre y el historial desplegable. Cambiar de pestaña conserva el reto de la sesión. «Nuevo reto libre» prepara otro cuestionario; no envía órdenes. Las misiones de comida siguen entrando desde «¡Reto listo!». No se inventan entregas; un ACK del servo sigue sin representar alimento medido.

## Apertura de prueba

El botón **Abrir dispensador (prueba)** solo está en Configuración. Requiere confirmación manual de una persona adulta, MQTT conectado, suscripciones confirmadas y telemetría reciente con ESP32 online y servo habilitado. La función del ViewModel vuelve a validar esas condiciones al confirmar.

La prueba envía una única orden `open` con UUID nuevo. Espera el ACK correlacionado por ID y acción; informa confirmación, rechazo o resultado desconocido. No reintenta automáticamente y no registra una comida entregada ni modifica el progreso del juego. El firmware existente conserva el cierre a los 3 segundos. La prueba puede liberar alimento: verificar el mecanismo antes de confirmar.

Se bloquean pulsaciones repetidas mientras se espera el ACK. No se inicia una prueba si hay guardado/apertura de misión en curso. Mientras hay prueba se detienen nuevas aperturas del cuestionario mediante sus botones de comprobar/reintentar; las notificaciones esperan antes de cargar otra misión. Ollama permanece separado del control físico.

## Archivos modificados

- `app/src/main/java/com/tecsup/petmin/MainActivity.kt`.
- `app/src/main/java/com/tecsup/petmin/viewmodel/MqttViewModel.kt`.
- `app/src/main/java/com/tecsup/petmin/ui/components/DispenserTestPanel.kt` (nuevo).
- `app/src/test/java/com/tecsup/petmin/viewmodel/MqttViewModelTest.kt`.
- `app/src/androidTest/java/com/tecsup/petmin/PetMinNavigationTest.kt`.
- `README.md`, `docs/juego-servo.md` y este archivo.

No se cambia Room, su esquema, el firmware ni las credenciales. Los dos errores de recuperación detectados en la revisión anterior siguen pendientes y quedan fuera de esta reorganización.

## Verificación manual pendiente

1. Abrir Alimentación y comprobar que aparecen las rutinas y el calendario.
2. Abrir el engranaje y verificar MQTT, Mi dispensador y la prueba. Sin telemetría válida el botón permanece deshabilitado.
3. Con telemetría válida, abrir el diálogo y Cancelar: no debe enviarse ninguna orden. Confirmar una prueba únicamente con el mecanismo libre y comprobar el resultado real.
4. Entrar a Juego y desplegar Historial y progreso; comprobar que no se pierde el avance al cambiar de pestaña.
5. Verificar que una apertura de prueba y una misión no envían operaciones simultáneas desde los controles de la app.

## Verificación ejecutada

- `:app:testDebugUnitTest`: 76 pruebas aprobadas, cero fallos/errores; incluye confirmación, conexión/telemetría, misión ocupada, ACK correlacionado, rechazo, timeout sin reintentos y pulsaciones repetidas para el botón de prueba.
- `:app:assembleDebug`, `:app:assembleDebugAndroidTest` y `:app:lintDebug`: completados correctamente. Se corrigió una importación de la prueba de navegación detectada durante la compilación.
- Las pruebas de navegación se actualizaron para el engranaje, la separación de Alimentación y el apartado Historial y progreso. No se ejecutaron en un teléfono: ADB no detectó dispositivos conectados en esta tarea.
- No se accionó físicamente el servo. Quedan pendientes las comprobaciones visuales y físicas listadas arriba, además de los dos fallos de recuperación de misión de la revisión anterior.
- `git diff --check`: sin errores.
