# Porciones visuales ajustables

## Coherencia de tiempos entre juego y comidas (3 de diciembre de 2026)

Se detectó una regresión en el selector compacto del reto libre: enviaba niveles 1, 2 y 3 para Poca, Media y Mucha. La fórmula del dispositivo interpreta niveles de 1 a 100; con un máximo confirmado de 3000 ms, aquellos valores solicitaban solo 30, 60 y 90 ms.

Los dos selectores usan ahora `VisualPortion.Preset`: Poca=25, Media=50 y Mucha=100. Con el mismo máximo de 3000 ms solicitan 750, 1500 y 3000 ms. La fórmula y el límite del firmware no se modificaron. Los ajustes finos conservan su rango y su cálculo; no se convierten automáticamente niveles guardados.

`PortionOpeningTime` muestra el tiempo solicitado usando exactamente `VisualPortion.durationMillis`, igual que MQTT y el plan automático. Solo calcula la vista previa con el límite confirmado en telemetría reciente. Sin esa confirmación, solicita conectar el ESP32. La vista previa aparece en reto libre, prueba manual y editores de comidas y del plan. No afirma que la duración física ni la entrega de alimento hayan sido medidas.

El simulador incorporado por la rama usaba mediciones y una supuesta ración según especie/edad para sugerir niveles al reto real. Se reemplazó por una práctica visual independiente: no determina raciones ni cambia la selección del dispensador. Así se conserva la modalidad exclusivamente visual y se evita que un resultado educativo determine una apertura física.

Archivos de esta corrección: `VisualPortion.kt`, `VisualPortionSelector.kt`, `CompactFreePortionSelector.kt`, `PortionOpeningTime.kt`, `DispenserTestPanel.kt`, `MainActivity.kt`, `VisualPortionTest.kt` y `CompactFreePortionSelectorTest.kt`. El nuevo test de interfaz pulsa los botones reales del selector del juego y comprueba los niveles y tiempos, incluida la ausencia de un límite confirmado.

Verificado: 209 pruebas unitarias aprobadas; APK y pruebas instrumentadas compilados; lint sin errores y con 51 advertencias; migración SQLite verificada. Se instaló `build/apk/PetMin-tiempos-porcion-corregidos-debug.apk` mediante `adb install -r` en el teléfono conectado, con resultado `Success`, conservando sus datos. El usuario indicó «instala pero luego probaré»: no se ejecutaron las pruebas instrumentadas ni pruebas físicas, y no se enviaron órdenes al servo. El firmware y sus parámetros no se modificaron.

## Modalidad única de porciones visuales (2 de diciembre de 2026)

Se retiraron los campos de medición anteriores del modelo, formularios, ViewModels, validaciones, misiones, calendario, notificaciones, intents y widget. Las entidades Room solo conservan `portionLevel` para la porción. La interfaz usa Poca, Media, Mucha y el nivel visual ajustable; el servo continúa controlándose por duración de apertura.

La migración v9→v10 elimina las columnas retiradas, conserva el historial educativo y los intentos del servo y mantiene la secuencia de identificadores incluso si se eliminaron comidas. Las rutinas antiguas sin una porción visual válida quedan pausadas. Para activarlas, hay que editarlas, elegir una porción y revisar la confirmación del plan en el ESP32. No se asignan niveles a partir de las mediciones anteriores. Las referencias al esquema anterior se mantienen únicamente en las migraciones históricas y sus pruebas de actualización.

Archivos principales: `MainActivity.kt`; `FeedingScheduleEntity.kt`, `FeedingOccurrenceEntity.kt`, `PetMinDatabase.kt`; `FeedingScheduleValidator.kt`, `FeedingCalendarPlanner.kt`, `MealMissionPolicy.kt`, `VisualPortion.kt`; `FeedingViewModel.kt`, `LearnViewModel.kt`; `PetMinReminderScheduler.kt`, `AutomaticFeedingPlan.kt` y `PetMinHomeWidget.kt`. Se adaptaron las pruebas unitarias y de persistencia y el comprobador SQLite `tools/validation/check_visual_portion_migration.py`.

La comprobación SQLite valida tanto bases pobladas como vacías, el retiro de columnas, la conservación de porciones y datos, identificadores crecientes, índice único, reservas y progreso. La prueba física y la ejecución de las pruebas instrumentadas requieren un dispositivo; compilar estas pruebas no equivale a ejecutarlas.

Verificación de esta entrega: 207 pruebas unitarias aprobadas, APK debug y pruebas instrumentadas compilados; lint sin errores y con 35 advertencias. Migraciones SQLite 1→10 verificadas contra el esquema generado por Room. APK: `build/apk/PetMin-porciones-visuales-debug.apk`. No se instaló en el teléfono ni se enviaron órdenes al servo.

## Uso

En Comidas → Ajustes para adultos → Programar comida, cada comida incluye **Porción de esta comida**. Se puede elegir Poca, Media o Mucha y afinar la selección con el deslizador. El interior del comedero de mascota, con cuerpo celeste y huellita, se sombrea en marrón con textura de croquetas según la selección; ese sombreado también aparece en la tarjeta de la comida guardada en la agenda. Se puede revisar y cambiar al editar la rutina. El plato es una ilustración orientativa: no representa alimento medido ni una ración veterinaria recomendada.

La porción se guarda con cada rutina. El calendario y el widget muestran su etiqueta y nivel. El resumen indica «A ojo» o «Sin ajustar». La app solo admite porciones visuales; una rutina sin ajustar debe editarse antes de activarla.

En Configuración del dispensador, **Ajustar la porción a ojo** permite elegir un nivel para una prueba manual. Antes de confirmar, una persona adulta debe comprobar el mecanismo y observar el plato. Guardar un plan o mover el deslizador no envía órdenes. La prueba requiere telemetría real y firmware compatible; no se habilita sin esos datos. Probar un nivel no lo asigna automáticamente a las rutinas: se elige y guarda en cada comida.

## Significado del nivel

El nivel 1–100 regula una fracción del tiempo máximo de apertura informado por la placa, no un porcentaje de alimento ni del plato. Los botones usan niveles 25, 50 y 100; el deslizador permite ajustar los puntos intermedios. La salida real depende del mecanismo y del alimento, por lo que se ajusta observándola. El nivel no se convierte en una medición de alimento.

El comando usa `openDurationMs = max(1, floor(maxOpenMs × nivel / 100))`. Android admite un máximo de 3000 ms, que coincide con el límite ya existente en el sketch. La duración enviada es una solicitud de temporización; el movimiento físico y la latencia deben verificarse en la placa. No se modificaron los GPIO ni los ángulos de `servo_config.h`.

## Protocolo y compatibilidad

- La telemetría real añade `supportsTimedOpen: true` y `maxOpenMs`.
- La orden `open` admite `openDurationMs`, un entero positivo que no puede superar `SERVO_MAX_OPEN_MS`. El firmware rechaza tipos y duraciones inválidos. Una orden sin duración conserva el comportamiento anterior.
- Android exige disponibilidad online, sesión, suscripciones y telemetría reciente, además del soporte de apertura temporizada. Si falta la capacidad, no sustituye la porción elegida por una apertura fija.
- Se conservan UUID, sesión, caducidad, QoS 0, órdenes no retenidas y ausencia de reenvíos automáticos. El ACK indica aplicación de la orden al PWM; no confirma peso ni alimento entregado.
- Las misiones guardan el nivel de su comida. Una edición del nivel invalida esa selección anterior para accionar el servo. Los intentos se reservan en Room antes de publicar, como en el flujo existente.
- El firmware cierra por temporizador; una prueba manual también cierra por pérdida de red, mientras la programación autónoma conserva su temporización local. Los pitidos de apertura y cierre se procesan sin `delay` para no bloquear las porciones cortas. No se modificó la melodía de conexión Wi-Fi.

## Persistencia

Room v10 retira las columnas antiguas de medición de rutinas y ocurrencias. Las migraciones históricas se conservan para abrir instalaciones anteriores. La actualización mantiene horarios, identificadores, recurrencias, puntos, progreso e intentos del servo. No convierte valores antiguos en porciones: las rutinas sin un nivel visual válido quedan pausadas hasta que una persona adulta las ajuste. Se preserva también la secuencia de identificadores para evitar reutilizar una comida eliminada.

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

La apertura automática ahora usa la porción del plan confirmado en el ESP32, a la hora guardada de cada comida. Completar el reto dentro de su período permitido puede solicitar la apertura anticipada; el respaldo por horario comparte la misma reserva para no repetir esa comida. Consulta [el flujo actualizado](juego-servo.md); los apartados de verificación anteriores corresponden a las etapas históricas del diseño.
