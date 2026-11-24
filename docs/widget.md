# Widget de PetMin

El widget acompaña el diseño infantil de la app: fondo celeste con borde redondeado, perrito, letras de alto contraste y botón «Ver comidas». Todo el widget permite abrir la pestaña Comidas. No inicia una misión ni envía órdenes al dispensador.

## Tamaños y contenido

- Vista compacta para widgets pequeños: nombre y fecha del próximo horario, perrito y botón. A partir de una fuente del sistema superior al 120%, se oculta la cabecera para dejar espacio al contenido. El texto completo sigue disponible en la descripción de accesibilidad.
- Vista amplia desde 280 dp de ancho y 240 dp de alto (ajustado por la escala de fuente): añade la porción guardada. La vista cambia al redimensionar el widget.
- Sin horarios: indica «Aún sin horario» y pide ayuda a un adulto.
- Error al leer Room: indica que no pudo cargar y ofrece abrir la app. No muestra datos simulados ni afirma que se dispensó alimento.

Las rutinas se leen de Room en segundo plano y se usa el planificador existente para elegir la próxima comida activa. Se conserva la actualización al cambiar rutinas desde la app y la actualización periódica solicitada cada 30 minutos. Android puede demorar esa actualización; no es un temporizador exacto ni sustituye las notificaciones de retos.

## Archivos

- `app/src/main/java/com/tecsup/petmin/widget/PetMinHomeWidgetProvider.kt`.
- `app/src/main/java/com/tecsup/petmin/MainActivity.kt`: apertura de Comidas desde el widget y consumo de la solicitud para no repetirla al recrear la Activity.
- `app/src/main/res/layout/widget_petmin_home.xml`, `widget_petmin_compact.xml`.
- `app/src/main/res/drawable/widget_petmin_background.xml`, `widget_petmin_button.xml`.
- `app/src/main/res/xml/petmin_home_widget_info.xml` y `app/src/main/res/values/strings.xml`.
- `app/src/androidTest/java/com/tecsup/petmin/PetMinWidgetTest.kt` y `PetMinNavigationTest.kt`.
- `README.md` y este documento.

## Comprobación

La compilación debug y del APK de pruebas pasó. Las 101 pruebas unitarias pasaron sin fallos ni omisiones; lint terminó sin errores y con 36 advertencias. `git diff --check` pasó. Se añadieron tres pruebas instrumentadas de RemoteViews (contenido guardado, tamaño pequeño con letra grande y error de carga) y una prueba de navegación y recreación al abrir desde el widget. Las pruebas instrumentadas y la revisión visual quedan pendientes por decisión del usuario; no se instalará ni probará en el teléfono en esta tarea. Las capturas de pruebas usan datos ficticios exclusivamente dentro del test, sin insertarlos en Room ni mostrarlos en el widget del usuario.

Para ejecutar las pruebas preparadas cuando haya un dispositivo conectado:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.tecsup.petmin.PetMinWidgetTest,com.tecsup.petmin.PetMinNavigationTest'
```

Prueba manual: añadir o redimensionar el widget, comprobar el estado sin horarios y con una rutina propia, revisar la porción en la vista amplia y tocar «Ver comidas» desde la app cerrada y desde otra pestaña. La apertura debe ir a Comidas y no repetirse al girar el teléfono después de cambiar de pestaña. Las capturas de tests, cuando se ejecuten, se guardan localmente en `widget-review` dentro de los archivos externos de la app.
