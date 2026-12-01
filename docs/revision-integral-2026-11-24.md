# Revisión integral de PetMin — 24 de noviembre de 2026

> Informe histórico de la revisión anterior. El requisito de apertura cambió después: ahora se admite reto completado y respaldo por horario, con una reserva compartida. Consulta el [flujo vigente](juego-servo.md).

## Resultado

Se corrigieron defectos de compilación, persistencia, concurrencia, avisos, comunicación y temporización. Se conservaron Room, MVVM, repositorios, navegación, Material 3, las preguntas locales del juego, el tutor real de Ollama y el logo oficial. No se cargó firmware, no se publicaron órdenes MQTT y no se accionó ningún dispositivo.

## Errores corregidos

1. **Proyecto sin compilar:** `MainActivity.kt` contenía siete conflictos de integración sin resolver. Se conservaron el diseño nuevo del cuestionario y las funciones existentes de logo, calendario, juego e historial.
2. **Preguntas distintas al volver a un reto:** el avance persistido se aplicaba a preguntas nuevas. Room v9 guarda una copia validada de las cinco preguntas y sus opciones. La migración v8→v9 añade una columna nullable, sin borrar datos. Los retos antiguos en progreso sin copia recuperable reinician el avance con aviso; los completados mantienen puntos y estado.
3. **Interrupciones y escrituras concurrentes:** inicio y preguntas usan actualizaciones condicionales; el avance no retrocede; completar no duplica puntos. Se recupera el cierre del proceso entre guardar el quinto acierto y completar la misión. El cuestionario libre pendiente se cancela al abrir una misión programada.
4. **Guardados repetidos:** pulsaciones rápidas podían insertar la misma comida o plan más de una vez. Los guardados se bloquean antes de iniciar la coroutine y las acciones incompatibles esperan su finalización.
5. **Avisos omitidos:** comprobar permisos con `all` interrumpía la programación al primer fallo. Ahora se intenta programar cada comida y se informa el resultado conjunto. Una excepción al programar un aviso no hace pasar por fallido un guardado que Room ya confirmó. Los receptores finalizan correctamente ante errores de almacenamiento.
6. **Fecha inicial ignorada:** los nuevos planes semanales podían aplicar su recurrencia antes de la fecha seleccionada. Ahora conservan esa fecha como inicio.
7. **Fallos de Room sin estado de error:** se manejan errores de carga de horarios, historial y progreso. La pantalla de comidas permite reintentar; no se permite reemplazar un plan mientras su lectura ha fallado. La pantalla de inicio distingue carga y fallo de una lista realmente vacía.
8. **Reemplazo involuntario del ESP32:** una instalación con base vacía podía enviar un plan vacío al conectar y eliminar horarios remotos. Una conexión inicial con planes diferentes ahora requiere la acción adulta **Confirmar y sincronizar horarios**. Los cambios locales durante la sesión intentan sincronizarse, con confirmación real. No se envía un plan vacío como consecuencia de un error de Room.
9. **Confirmaciones interrumpidas por telemetría periódica:** RSSI, tiempo de actividad o fecha de recepción podían cancelar la espera de ACK. La sincronización observa cambios pertinentes y conserva la espera ante mensajes periódicos equivalentes. Un plan vacío puede confirmarse incluso en una zona con horario estacional, para permitir desarmar horarios.
10. **Control con telemetría caducada o malformada:** se validan tipos, rangos, sesión, capacidades y ACK. Un watchdog invalida el control tras 65 segundos sin telemetría válida y ante cambios incompatibles del reloj. Mensajes retenidos no confirman disponibilidad de control. Una conexión antigua que falla no elimina el estado de otra más reciente.
11. **Peticiones Ollama que continuaban tras cancelación:** las llamadas OkHttp ahora se cancelan junto a la coroutine, incluso durante la lectura del cuerpo, y cierran la respuesta. Se limita el cuerpo exitoso a 512 KiB. El historial enviado evita comenzar con una respuesta huérfana y el historial visible queda acotado. No se sustituyen errores del tutor por respuestas inventadas.
12. **Rutina que podía omitirse al editar otra:** el ESP32 conserva en NVS la activación individual de reglas sin cambios. Las reglas nuevas o modificadas se arman con su fecha nueva. Los planes NVS anteriores conservan compatibilidad.
13. **Red durante apertura manual:** publicar ACK y estado dentro del callback podía retrasar el cierre temporizado. Las publicaciones se posponen hasta cerrar; tampoco se publican estados periódicos después de abrir dentro de `mqtt.loop`. Se mantienen GPIO 18, apertura 0°, cierre 90° y máximo 3000 ms.
14. **Espacio reducido:** el widget compacto evita que su cabecera se parta por una etiqueta adicional. El chat permite desplazar el contenido y reduce la ilustración cuando falta altura. Los controles adultos de cada comida se distribuyen en dos filas. Se adaptó la prueba de selección al diseño con letras separadas de las opciones.

## Pruebas unitarias

` .\gradlew.bat :app:testDebugUnitTest ` terminó con **132 pruebas, cero fallos, cero errores y cero omitidas**. Incluye regresiones para doble guardado, fechas futuras, fallo de almacenamiento, programación de todos los avisos, recuperación de preguntas y avance, quinto acierto interrumpido, sincronización inicial vacía, espera de ACK y telemetría inválida/caducada.

## Compilación Android y lint

La ejecución final conjunta de `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :app:assembleRelease` terminó correctamente.

- APK para pruebas: `app/build/outputs/apk/debug/app-debug.apk`.
- APK release sin firmar: `app/build/outputs/apk/release/app-release-unsigned.apk`; compilarlo no equivale a publicarlo ni habilitar HTTP de desarrollo en release.
- APK instrumentado: `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`.
- Lint: **cero errores y 33 advertencias**. Permanecen recomendaciones de dependencias, recursos sin usar, extensiones KTX, jerarquía del widget, animación y atributos compatibles. HTTP en la configuración debug permite Ollama local durante desarrollo. `commit()` en el marcador de avisos es intencional: persiste antes de terminar el receptor y se ejecuta en IO. No se ocultaron advertencias mediante un baseline ni se actualizaron dependencias en bloque.
- Se corrigió la indentación que detectó una pasada intermedia de lint y se repitió la ejecución sobre los archivos finales.

## Migraciones y SQL real

`python tools/validation/check_visual_portion_migration.py` pasó. Ejecuta las migraciones reales v1→v9 en SQLite, compara las tablas migradas con el esquema generado por Room y comprueba datos históricos, cantidades nullable, porciones, puntos e índice único. También ejecuta las sentencias reales del DAO para inicio condicional, cambio de preguntas por comparación, avance que no retrocede y finalización sin puntos duplicados.

## Firmware

`.\tools\firmware\Compile-Esp32.ps1 -VerifyScheduler` pasó para `esp32:esp32:esp32`, con **17 comprobaciones C++ al compilar** sobre las funciones reales de horario, colisiones, ventana de ejecución, no repetición y activación por regla.

Programa: **1 041 481 bytes (79%)**. Variables globales: **49 588 bytes (15%)**. Binarios en `build/esp32`. No se leyó ni modificó `secrets.h`; no se cargó el resultado en una placa. La compilación genérica no sustituye la prueba con la placa y el montaje reales.

## Integridad del cambio

`git diff --check` pasó. No quedan marcadores de conflicto en código, herramientas ni documentación. El logo mantiene SHA-256 `10f491afbd44f6abe26d47cf8014c91bb51e882e6eec3b4dfe72cb5df1bdb866`. Las salidas están excluidas por `.gitignore`. No se crearon commits ni se alteraron credenciales.

## Pendientes y límites comprobables

- ADB no tiene dispositivos conectados. No hay emulador ejecutable y AVD configurado en este equipo. Las pruebas instrumentadas están compiladas, pero **no se ejecutaron**: quedan pendientes Room en Android, navegación, widget con distintas fuentes, cancelación HTTP y Keystore en dispositivo real o virtual. No se afirma una revisión visual ejecutada en teléfono.
- Queda pendiente comprobar Ollama real en la red de los usuarios, notificaciones bajo restricciones de batería y el ESP32 físico: hora NTP, cierre, porciones, desconexión, reinicio, edición y ausencia de repetición. Ningún resultado de software confirma entrega de alimento.
- Si el proceso termina antes de confirmar un cambio de horarios, al volver se debe confirmar la sincronización. Mientras no llegue confirmación, la placa puede mantener su plan anterior.
- Se mantienen los límites existentes: hasta 16 reglas, sin colisiones, porciones visuales, zonas sin cambios estacionales para armar planes, omisión de comidas con más de 30 segundos de retraso y ausencia de recuperación automática de entregas desconocidas.
- Siguen pendientes el mecanismo verificable de autenticación adulta y el video narrado de entrega. No se inventaron cuentas, medidas ni estados para suplirlos.

## Archivos modificados

Producción Android, bajo `app/src/main/java/com/tecsup/petmin/`:

- `MainActivity.kt`.
- `data/FeedingMissionRepository.kt`, `data/FeedingOccurrenceDao.kt`, `data/FeedingOccurrenceEntity.kt`, `data/MissionQuestions.kt`, `data/PetMinDatabase.kt`, `data/PetMinReminderScheduler.kt`.
- `data/esp32/AutomaticFeedingPlan.kt`, `data/esp32/MqttTelemetry.kt`, `data/esp32/PetMinMqttMonitor.kt`.
- `data/ollama/OllamaChatApi.kt`, `data/ollama/OllamaChatRepository.kt`.
- `viewmodel/AutomaticFeedingViewModel.kt`, `viewmodel/FeedingViewModel.kt`, `viewmodel/LearnViewModel.kt`.

Recursos: `app/src/main/res/layout/widget_petmin_compact.xml`.

Pruebas unitarias, bajo `app/src/test/java/com/tecsup/petmin/`:

- `data/AutomaticFeedingPlanTest.kt`, `data/FeedingMissionRepositoryTest.kt`, `data/MealServoRepositoryTest.kt`, `data/MissionQuestionsTest.kt`, `data/esp32/MqttTelemetryTest.kt`.
- `viewmodel/AutomaticFeedingViewModelTest.kt`, `viewmodel/FeedingViewModelTest.kt`.

Pruebas instrumentadas, bajo `app/src/androidTest/java/com/tecsup/petmin/`: `PetMinNavigationTest.kt`, `data/PetMinDatabasePersistenceTest.kt`, `data/ollama/OllamaChatApiTest.kt`.

Herramientas y documentación: `tools/validation/check_visual_portion_migration.py`, `README.md`, `docs/juego-servo.md`, `docs/esp32-mqtt.md` y este informe.

Firmware en la carpeta hermana `../Arduino/sketch_sep26a/`: `sketch_sep26a.ino`, `automatic_schedule.h`, `automatic_timing.h`, `automatic_timing_checks.h`.
