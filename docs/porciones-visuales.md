# Porciones visuales ajustables

## Uso

En Comidas → Ajustes para adultos → Programar comida, cada comida incluye **Porción de esta comida**. Se puede elegir Poca, Media o Mucha y afinar la selección con el deslizador. El interior del comedero de mascota, con cuerpo celeste y huellita, se sombrea en marrón con textura de croquetas según la selección; ese sombreado también aparece en la tarjeta de la comida guardada en la agenda. Se puede revisar y cambiar al editar la rutina. El plato es una ilustración orientativa: no representa gramos, alimento medido ni una ración veterinaria recomendada.

La porción se guarda con cada rutina. El calendario muestra su etiqueta y nivel; si hay porciones visuales, el resumen no presenta un total de gramos como si todas las comidas estuvieran pesadas. Los registros anteriores en gramos se conservan como registros anteriores y pueden convertirse al elegir una porción visual.

En Configuración del dispensador, **Ajustar la porción a ojo** permite elegir un nivel para una prueba manual. Antes de confirmar, una persona adulta debe comprobar el mecanismo y observar el plato. Guardar un plan o mover el deslizador no envía órdenes. La prueba requiere telemetría real y firmware compatible; no se habilita sin esos datos. Probar un nivel no lo asigna automáticamente a las rutinas: se elige y guarda en cada comida.

## Significado del nivel

El nivel 1–100 regula una fracción del tiempo máximo de apertura informado por la placa, no un porcentaje de alimento ni del plato. Los botones usan niveles 25, 50 y 100; el deslizador permite ajustar los puntos intermedios. La salida real depende del mecanismo y del alimento, por lo que se ajusta observándola. No existe conversión a gramos.

El comando usa `openDurationMs = max(1, floor(maxOpenMs × nivel / 100))`. Android admite un máximo de 3000 ms, que coincide con el límite ya existente en el sketch. La duración enviada es una solicitud de temporización; el movimiento físico y la latencia deben verificarse en la placa. No se modificaron los GPIO ni los ángulos de `servo_config.h`.

## Protocolo y compatibilidad

- La telemetría real añade `supportsTimedOpen: true` y `maxOpenMs`.
- La orden `open` admite `openDurationMs`, un entero positivo que no puede superar `SERVO_MAX_OPEN_MS`. El firmware rechaza tipos y duraciones inválidos. Una orden sin duración conserva el comportamiento anterior.
- Android exige disponibilidad online, sesión, suscripciones y telemetría reciente, además del soporte de apertura temporizada. Si falta la capacidad, no sustituye la porción elegida por una apertura fija.
- Se conservan UUID, sesión, caducidad, QoS 0, órdenes no retenidas y ausencia de reenvíos automáticos. El ACK indica aplicación de la orden al PWM; no confirma peso ni alimento entregado.
- Las misiones guardan el nivel de su comida. Una edición del nivel invalida esa selección anterior para accionar el servo. Los intentos se reservan en Room antes de publicar, como en el flujo existente.
- El firmware cierra por temporizador; una prueba manual también cierra por pérdida de red, mientras la programación autónoma conserva su temporización local. Los pitidos de apertura y cierre se procesan sin `delay` para no bloquear las porciones cortas. No se modificó la melodía de conexión Wi-Fi.

## Persistencia

Room pasa de v7 a v8 mediante migración explícita. Se conserva la información anterior de horarios, recurrencias, puntos, progreso e intentos del servo. `amountGrams` permite NULL y se añade `portionLevel` tanto a rutinas como a ocurrencias. Una porción visual usa `amountGrams = NULL`: no se guarda cero ni un peso calculado como sustituto de una medición.

La verificación SQLite del equipo se ejecuta con:

```powershell
python tools/validation/check_visual_portion_migration.py
```

El script ejecuta la cadena real de migraciones, comprueba registros anteriores y visuales, índice único y puntos, y compara las columnas con el esquema generado por Room. Complementa las pruebas instrumentadas; no sustituye ejecutarlas en Android.

## Archivos modificados

Producción bajo `app/src/main/java/com/tecsup/petmin/`:

- `MainActivity.kt`.
- `data/VisualPortion.kt` (nuevo), `FeedingScheduleEntity.kt`, `FeedingOccurrenceEntity.kt`, `FeedingScheduleValidator.kt`, `FeedingCalendarPlanner.kt`, `PetMinDatabase.kt`, `MealMissionPolicy.kt`, `MealServoRepository.kt`, `PetMinReminderScheduler.kt`.
- `data/esp32/PetMinMqttMonitor.kt`.
- `viewmodel/FeedingViewModel.kt`, `LearnViewModel.kt`, `MqttViewModel.kt`.
- `ui/components/VisualPortionSelector.kt` (nuevo) y `DispenserTestPanel.kt`.

Pruebas y soporte:

- `app/src/test/java/com/tecsup/petmin/data/VisualPortionTest.kt` (nuevo) y `MealServoRepositoryTest.kt`.
- `app/src/test/java/com/tecsup/petmin/viewmodel/FeedingViewModelTest.kt` y `MqttViewModelTest.kt`.
- `app/src/androidTest/java/com/tecsup/petmin/VisualPortionSelectorTest.kt` (nuevo) y `data/PetMinDatabasePersistenceTest.kt`.
- `tools/validation/check_visual_portion_migration.py` (nuevo), `README.md`, `docs/esp32-mqtt.md`, `docs/juego-servo.md` y este documento.
- Sketch externo: `C:\Users\Usuario\Downloads\Petmin-App\Arduino\sketch_sep26a\sketch_sep26a.ino`. Se conservaron las credenciales locales y los GPIO y ángulos. La actualización de ubicación añade en `servo_config.h` una comprobación del máximo compatible con Android.

## Verificación y pendientes

La compilación del firmware para `esp32:esp32:esp32` se completó correctamente: 1 031 257 bytes de programa (78%) y 48 628 bytes globales (14%). No se cargó el firmware ni se accionó la placa.

La verificación de migraciones SQLite pasó, incluido el cotejo con el esquema generado por Room. La compilación Android debug y del APK de pruebas instrumentadas terminó correctamente; las 101 pruebas unitarias pasaron. Lint completó sin errores y `git diff --check` no detectó errores. Durante una ejecución anterior, el analizador de lint falló internamente al analizar una prueba; se repitió la verificación completa sobre los archivos finales y terminó correctamente.

En la revisión del sombreado se ejecutaron las pruebas instrumentadas en el teléfono Z2469N (Android 15): pasaron las verificaciones de selector, navegación y persistencia/migración Room. La prueba del selector compara capturas del plato vacío, poco sombreado y completamente sombreado para comprobar que aumenta la superficie coloreada. La prueba de notificaciones necesitó conservar la identidad del Intent de lanzamiento para que ActivityScenario reconociera el cierre de la Activity; se corrigió y pasó al repetirla por separado. Las otras 17 pruebas habían pasado en la ejecución conjunta.

Quedan pendientes cargar el sketch, comprobar cantidades visualmente y medir el cierre con el mecanismo real. Hasta recibir telemetría del firmware compatible, la nueva prueba de porciones permanece bloqueada. No se enviaron órdenes físicas durante estas verificaciones.

### Ajuste del sombreado en la programación

El selector muestra un comedero de mascota celeste con base ensanchada, huellita frontal y sombreado marrón recortado al interior. Al mover el deslizador se modifica su altura de sombreado; también se ve la selección guardada en cada tarjeta de la agenda. Se usa el mismo valor del formulario al crear y editar comidas, sin cambios adicionales en Room ni MQTT.

El deslizador usa un control circular celeste con borde blanco, centro luminoso y sombra suave. El sombreado combina tonos marrones cálidos, textura decorativa de croquetas y un borde ligeramente curvo que se adapta al nivel seleccionado. La textura no representa unidades de alimento. Estos detalles son ilustrativos y no cambian la porción guardada ni el tiempo solicitado al dispositivo.

La actualización del control circular pasó la prueba instrumentada del selector en el teléfono, incluidas dimensiones del control, ajuste del nivel y comparación del área sombreada. Se verificaron además las 101 pruebas unitarias, la compilación debug y del APK de pruebas, y lint sin errores. Archivos de este cambio visual: `VisualPortionSelector.kt`, `VisualPortionSelectorTest.kt` y este documento.

Archivos de este ajuste: `VisualPortionSelector.kt`, `MainActivity.kt`, `VisualPortionSelectorTest.kt`, `PetMinNavigationTest.kt` y este documento.

### Comedero y apertura del servo

El texto del selector aclara que la porción ajusta el tiempo de apertura del servo. Se conserva el cálculo existente a partir del límite confirmado por la placa y el nivel guardado con cada comida. Mover el control solo actualiza la selección; no acciona el dispositivo. La prueba visual comprueba también que el relleno usa tonos marrones.

Verificación del comedero con huellita: compilación debug y APK de pruebas correctos; 101 pruebas unitarias sin fallos; prueba instrumentada del selector aprobada en Z2469N (Android 15), incluidos tonos marrones, área sombreada creciente y control circular. Lint terminó sin errores, con 36 advertencias existentes. No se modificó ni cargó el firmware en este ajuste visual; la validación física del tiempo de apertura sigue pendiente.

La apertura automática ahora usa la porción del plan confirmado en el ESP32, a la hora guardada de cada comida. El reto abre con anticipación y no solicita ni adelanta la apertura. Consulta [el flujo actualizado](juego-servo.md); los apartados de verificación anteriores corresponden a las etapas históricas del diseño.
