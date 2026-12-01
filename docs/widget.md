# Widget de PetMin con Jetpack Glance

## Implementación

El widget está implementado con `GlanceAppWidget` y `GlanceAppWidgetReceiver`, usando Jetpack Glance 1.2.0. Sus componentes son los de `androidx.glance`, independientes de los composables Material 3 de la pantalla principal. Se conservan la paleta celeste, el logo oficial, el perrito y el acceso a Comidas.

El nombre del proveedor sigue siendo `PetMinHomeWidgetProvider`; conservar el componente permite mantener los identificadores de widgets ya añadidos. El receptor delega la composición y su ciclo asíncrono en Glance. No se mantienen llamadas manuales a `RemoteViews.setTextViewText` ni `PendingIntent` para el widget.

## Datos reales y actualización

`WidgetMealRepository` observa las rutinas de Room y reutiliza `FeedingReminderPlanner` para elegir la próxima ocurrencia activa por fecha real. Ignora rutinas pausadas o ya finalizadas. No inventa nombres, horarios, porciones ni datos del dispensador. Un error de almacenamiento produce un estado de error distinto de una lista vacía.

Durante la sesión de composición, observa cambios de Room y vuelve a calcular la próxima comida cada 30 segundos. La sesión de Glance es limitada; esto no crea un servicio permanente. Fuera de esa sesión se conserva la actualización del sistema solicitada cada 30 minutos y el aviso de actualización de la app al cambiar rutinas. Android puede demorar las actualizaciones: el widget no sustituye las notificaciones ni promete una cuenta atrás exacta.

## Tamaños y accesibilidad

`SizeMode.Responsive` define tamaños de 180×120, 280×240, 280×360 y 350×480 dp. La composición decide la distribución según el tamaño y la escala de fuente:

- Compacta: nombre y fecha/hora; se muestra primero la hora para que no quede oculta al acortar texto. Con fuente grande se reduce la decoración para dar espacio al contenido.
- Amplia: añade la porción guardada y una ilustración mayor.
- Con tamaños de letra muy altos, se prioriza la información y se mantiene el acceso pulsando todo el widget.
- La descripción de accesibilidad conserva el contenido completo, incluso si una etiqueta visual se acorta.
- Sin horarios y error de Room tienen mensajes propios, sin cantidades simuladas.

Pulsar el widget o «Ver comidas» usa `actionStartActivity` con la misma solicitud de navegación existente. No abre un reto ni envía órdenes al ESP32.

## Recursos XML

`petmin_home_widget_info.xml` conserva el tamaño mínimo, redimensionamiento y periodo de actualización. El estado inicial usa `glance_default_loading_layout`. El diseño `widget_petmin_home.xml` se conserva únicamente como previsualización estática del selector de widgets; la interfaz que se ejecuta se genera en Kotlin con Glance. Se retiró el diseño compacto XML anterior. Se reutilizan los fondos y las ilustraciones existentes.

## Archivos de la migración

- `gradle/libs.versions.toml` y `app/build.gradle.kts`: dependencia Glance.
- `app/src/main/java/com/tecsup/petmin/widget/PetMinHomeWidgetProvider.kt`: receptor Glance con el componente anterior.
- `app/src/main/java/com/tecsup/petmin/widget/PetMinHomeWidget.kt`: composición, adaptación y acceso a Comidas.
- `app/src/main/java/com/tecsup/petmin/widget/WidgetMealRepository.kt`: observación y selección de la próxima comida.
- `app/src/main/res/xml/petmin_home_widget_info.xml`: estado inicial de Glance.
- Eliminado `app/src/main/res/layout/widget_petmin_compact.xml`.
- `app/src/test/java/com/tecsup/petmin/widget/WidgetMealRepositoryTest.kt`: fechas, rutinas pausadas/finalizadas, cambios de Room y errores.
- `app/src/androidTest/java/com/tecsup/petmin/PetMinWidgetTest.kt`: composición Glance real, renderizado, letra grande, error y navegación.
- `README.md` y este documento.

No se cambió el esquema Room, las pantallas, el tutor ni el firmware para esta migración.

## Verificación

Las pruebas instrumentadas componen una instantánea con la API `GlanceAppWidget.compose` y renderizan las vistas generadas; no insertan sus datos de prueba en Room ni publican comandos. Las capturas se guardan en `widget-review` dentro de los archivos externos de la app. La prueba de acceso comprueba que la acción solo solicite abrir Comidas.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

Con un teléfono o emulador conectado, ejecutar solo `com.tecsup.petmin.PetMinWidgetTest` para revisar el widget sin modificar las comidas del usuario. La prueba manual en el launcher incluye añadir/redimensionar el widget, editar una rutina propia y comprobar que tocar el widget abre Comidas.

## Referencias oficiales

[Creación de widgets con Glance](https://developer.android.com/develop/ui/compose/glance/create-app-widget), [diseños adaptables](https://developer.android.com/develop/ui/compose/glance/build-ui), [acciones](https://developer.android.com/develop/ui/compose/glance/user-interaction) y [pruebas](https://developer.android.com/develop/ui/compose/glance/testing).


### Resultado de esta migración

La ejecución final de `testDebugUnitTest`, `assembleDebug`, `assembleDebugAndroidTest` y `lintDebug` terminó correctamente. Pasaron **144 pruebas unitarias**, sin fallos ni errores; lint no encontró errores. En el teléfono conectado se ejecutó únicamente `PetMinWidgetTest`: **4 pruebas instrumentadas aprobadas** (contenido de prueba, tamaño compacto con fuente grande, error de carga y solicitud de navegación). Se revisaron visualmente sus dos capturas de renderizado. Los ejemplos de las capturas son datos del test, sin insertarlos en Room.

Se instaló la actualización con Glance mediante `adb install -r`, conservando los datos del usuario. Las capturas copiadas al proyecto están en `build/widget-review/` y quedan excluidas de Git. El APK está en `app/build/outputs/apk/debug/app-debug.apk`. La prueba del renderizado no automatiza añadir o redimensionar un widget en el launcher; esa interacción puede verificarse desde la pantalla de inicio del teléfono.
