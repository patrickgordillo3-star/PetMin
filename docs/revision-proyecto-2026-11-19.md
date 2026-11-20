# Revisión del proyecto y navegación — 19/11/2026

## Alcance revisado

Se revisaron la configuración Gradle/Compose, manifiestos y red, navegación, pantallas principales, DAOs y migraciones de Room, repositorios, ViewModels, calendario y recordatorios, integración Ollama, cliente MQTT, credenciales, widget, documentación y pruebas disponibles. La revisión estática y las pruebas no sustituyen una validación física del ESP32 ni una conversación contra el Ollama real de cada integrante.

Room conserva su esquema v7 y las migraciones explícitas. El acceso a datos se mantiene mediante repositorios y funciones suspendidas/Flow; las pantallas observan StateFlow con ciclo de vida. La credencial MQTT se guarda cifrada fuera de las copias de seguridad. No se encontraron rutas generadas ni archivos de configuración local incluidos entre los archivos versionados buscados. El historial tiene 21 commits; no se crearon commits artificiales para esta tarea.

## Cambios realizados

- Se incorporó Juego a las cinco pestañas y se mantuvo la barra disponible en Aprender. Se eliminó el estado de navegación redundante `isLearningGameOpen`.
- El reto libre se prepara al entrar a Juego; cambiar de pestaña conserva preguntas, selección y avance de la sesión. «Nuevo reto libre» permite iniciar otro reto cuando no hay una misión pendiente ni una operación ocupada.
- «¡Reto listo!» abre la pestaña Juego con la misión existente de una comida. No se cambió la política de apertura ni el protocolo MQTT.
- Se muestra la carga también cuando se preparan preguntas de una misión. Las pruebas de navegación usan identificadores de pestaña y el saludo actual, y abren los controles para adultos antes de buscar el formulario de comidas.
- Los formularios de comida se abren completamente para que su contenido desplazable no quede recortado por la posición parcialmente expandida de la hoja. La prueba de navegación verifica las dos comidas y el acceso a Guardar y a las opciones avanzadas.
- Se agregó el acceso rápido de Ollama para el anfitrión del emulador, con Guardar/Cancelar explícitos. Las pruebas restauran la dirección anterior después de probarla.
- Se documentó el uso de un AVD con el mismo proyecto. El usuario aclaró que el ESP32 será físico y sus pruebas se harán más adelante: no se añadió simulación ni se enviaron órdenes físicas.

## Hallazgos pendientes

1. **Errores de lectura de Room:** `FeedingViewModel` observa horarios/historial y `LearnViewModel` observa totales sin capturar los errores de los Flow. Una excepción puede salir de la coroutine y cerrar la app. Conviene incorporar estados de error y reintento, como ya hace el perfil.
2. **Recuperación de misiones:** `startMission` selecciona cinco preguntas nuevas pero recupera solamente el número de respuestas correctas. Tras volver a abrir una misión puede cambiar el cuestionario. Hace falta una selección estable por ocurrencia o persistir sus preguntas; el esquema actual no las almacena. Cambiar de pestaña en la sesión actual sí conserva las preguntas.
3. **Programación de avisos del plan:** `all { reminderScheduler.schedule(it) }` deja de evaluar cuando una llamada devuelve false. Debe programarse cada rutina antes de agregar los resultados; la reprogramación desde la pantalla reduce el efecto, pero no debe ser la única garantía.
4. **Red de release:** la autorización para HTTP local está en `src/debug`. Antes de distribuir una versión release hay que definir el despliegue de Ollama (por ejemplo, un servicio HTTPS) y verificar esa variante; guardar una URL HTTP no habilita por sí solo el tráfico en release.
5. **Entrega:** quedan pendientes el video narrado de 3–5 minutos, la validación de Ollama real en cada entorno y las pruebas físicas calendario–misión–servo. El ACK sigue sin demostrar entrega medida de alimento.

Estos hallazgos se mantienen separados de la reorganización solicitada para no cambiar persistencia o reglas del hardware sin una validación específica.

## Verificación

- Compilación debug y APK de pruebas instrumentadas: correctos.
- Pruebas instrumentadas en el teléfono Z2469N (Android 15): **15 aprobadas**, cero fallos. Incluyen 8 pruebas de navegación/configuración, 6 de persistencia/migraciones Room y 1 de ViewModels con Room.
- Se corrigieron las pruebas antiguas de navegación detectadas durante la ejecución y se repitieron hasta pasar. Se comprobó el avance del juego al cambiar de pestaña y la dirección de Ollama para emulador guardada/reabierta.
- Código final: **86 pruebas unitarias aprobadas**, cero fallos/errores; lint correcto, **0 errores y 34 advertencias**. `git diff --check` sin errores. La tarea `installDebug` dejó el APK actualizado instalado en el teléfono.
- No se ejecutó un AVD ni una prueba contra el ESP32 físico; tampoco se verificó Live Edit en esta tarea.

## Archivos de esta tarea

- `app/src/main/java/com/tecsup/petmin/MainActivity.kt`.
- `app/src/main/java/com/tecsup/petmin/data/ollama/OllamaConfig.kt`.
- `app/src/androidTest/java/com/tecsup/petmin/PetMinNavigationTest.kt`.
- `README.md`.
- `docs/organizacion-pantallas.md`.
- `docs/pruebas-emulador.md`.
- Este informe.

Se conservaron los cambios previos de `MainActivity.kt` y `MqttViewModel.kt`, incluidos los tipos explícitos añadidos para Live Edit. No se modificaron tablas, migraciones, protocolo MQTT o firmware.
