# Diseño de PetMin para 6 a 12 años

## Revisión y cambios

Se revisaron Inicio, Comidas, Aprender, Juego, Mascota, bienvenida, formularios de programación, selector visual, configuración del dispensador y widget. Se conservaron Room, repositorios, ViewModels, navegación y condiciones para solicitar órdenes reales.

- **Tema:** azul más oscuro para reforzar el contraste de botones con texto blanco; contenedores celeste, menta y lila definidos en Material 3; bordes redondeados consistentes. Texto principal de 16 sp y texto de apoyo de 14 sp con interlineado amplio.
- **Inicio:** bienvenida con el perrito y accesos ilustrados a Aprender y Juego antes de las rutinas. Los datos de próxima comida siguen procediendo de las rutinas reales.
- **Cabeceras:** componente compartido que coloca el personaje debajo del texto en pantallas estrechas o al ampliar la fuente del sistema. Sin texto sobre ilustraciones de fondo.
- **Comidas:** explicación breve del calendario y del reto opcional; se conservan los ajustes de horarios y porciones dentro del área de adultos. La agenda distingue programación de alimento dispensado.
- **Aprender:** respuesta del personaje completa, desplazable al ser larga; se elimina el movimiento de escala de la zona de lectura. Se conserva la animación suave del perrito y los estados reales de carga y error. El formulario se adapta al teclado.
- **Juego:** reto antes que historial; acción principal destacada; respuestas con altura mínima de 60 dp, borde y marca de selección, además del estado semántico seleccionado. Los intentos incorrectos usan tonos cálidos y mensajes de ánimo, sin poner triste al personaje.
- **Mascota:** cabecera adaptable, campos existentes y progreso real con el tema compartido. No se rellenan datos ficticios.
- **Navegación y avisos:** icono de huella para Mascota, secciones con señales visuales, avisos en tarjetas con icono y texto. Calendario con controles de mes compactos y días seleccionados anunciados por accesibilidad.
- **Adultos:** controles de conexión y confirmación del dispensador conservados; usan el tema común. No se enviaron órdenes al ESP32 para revisar el diseño.
- **Bienvenida y widget:** se revisaron; se conservan sus recursos y comportamiento existentes.

## Archivos del ajuste

- `app/src/main/java/com/tecsup/petmin/MainActivity.kt`
- `app/src/main/java/com/tecsup/petmin/ui/components/ChildFriendlyHero.kt`
- `app/src/main/java/com/tecsup/petmin/ui/theme/Color.kt`, `Theme.kt`, `Type.kt`
- `app/src/androidTest/java/com/tecsup/petmin/PetMinNavigationTest.kt` y `ChildFriendlyHeroTest.kt`
- Este documento.

## Verificación

Primera verificación: 101 pruebas unitarias y 38 pruebas instrumentadas aprobadas en Z2469N (Android 15). Se revisaron visualmente seis capturas: Inicio, Comidas, Aprender, Juego, Mascota y configuración para adultos. Tras las capturas se ajustaron también los contenedores Material 3 para evitar el gris/lila predeterminado y se añadió una prueba de cabecera en 320 dp con fuente al 150%. Las capturas son artefactos locales; no constituyen una evaluación de usabilidad con niños. La comprobación física del dispensador sigue siendo independiente del diseño.

Contrastes calculados de las combinaciones principales: blanco sobre azul 5,45:1; texto oscuro sobre celeste 12,22:1; texto secundario sobre blanco 5,82:1. Esto verifica esas combinaciones concretas, no certifica todas las pantallas ni sustituye pruebas con lectores de pantalla y usuarios.

Verificación final: compilación debug correcta, 101 pruebas unitarias y 39 pruebas instrumentadas aprobadas, sin fallos ni omisiones. Incluye persistencia Room, navegación, selección accesible de respuestas, porciones visuales y la cabecera con fuente al 150%. Lint terminó sin errores y con 37 advertencias (entre ellas recursos conservados sin uso); `git diff --check` no detectó errores de formato. La versión final se instaló en el teléfono Z2469N. No se enviaron órdenes físicas. Sigue pendiente evaluar la usabilidad con niños y comprobar otros tamaños de pantalla y lectores de pantalla.
