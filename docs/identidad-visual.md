# Identidad visual de PetMin

## Fuente oficial

El logo proporcionado por el usuario se conserva en `app/src/main/res/drawable-nodpi/petmin_logo.png`, con sus colores, símbolo, nombre y huellita. Es una copia íntegra del PNG de 1254 × 1254 píxeles. SHA-256: `10f491afbd44f6abe26d47cf8014c91bb51e882e6eec3b4dfe72cb5df1bdb866`.

## Aplicaciones

- Cabecera: `PetMinLogo`, componente Compose accesible, con disposición horizontal del símbolo y la palabra PetMin obtenidos de las mismas zonas del PNG. Mantiene sus proporciones y coloca el arte sobre blanco.
- Bienvenida: versión completa del logo. Se conserva la animación del perrito como personaje educativo.
- Iconos normal y redondo: logo oficial sobre blanco, con margen para las máscaras de Android. Se actualizaron recursos legacy y adaptativos. Se retiraron las diez copias WebP del icono anterior y el recurso `ic_launcher_pet_portrait.xml`.
- Iconos temáticos y notificaciones: silueta vectorial del símbolo original, porque Android aplica su propio color en estos contextos. Se obtiene del contorno del PNG, sin modificar el archivo original.
- Widget: logo en la cabecera de ambas variantes, conservando los horarios reales y el personaje decorativo.
- README: utiliza el mismo PNG oficial.

El perrito de las tarjetas, del tutor, del juego y de la animación es un personaje educativo, separado de la identidad de marca. Las imágenes de esos personajes se conservan. No se modifica navegación, Room, horarios, MQTT ni firmware en este cambio.

## Recursos y código

- `app/src/main/java/com/tecsup/petmin/MainActivity.kt`
- `app/src/main/java/com/tecsup/petmin/ui/components/PetMinLogo.kt` y `PetMinWelcome.kt`
- `app/src/main/res/drawable-nodpi/petmin_logo.png`
- `app/src/main/res/drawable/ic_petmin_logo.xml`, `ic_launcher_brand.xml`, `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_notification_petmin.xml`
- `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `ic_launcher_round.xml` y sus variantes de `mipmap-anydpi-v26`
- `app/src/main/res/layout/widget_petmin_home.xml`, `widget_petmin_compact.xml`
- `app/src/main/res/values/strings.xml`
- `tools/branding/Prepare-Logo.ps1`, `trace_logo_symbol.py`
- `README.md` y este documento.

Para reproducir la conversión del símbolo a vector monocromático en Windows:

```powershell
.\tools\branding\Prepare-Logo.ps1
```

El comando usa System.Drawing y Python estándar para convertir la máscara de color del símbolo en un recurso XML de Android. Los intermedios se guardan en `build/branding`, excluido de Git. No requiere paquetes Python adicionales. El archivo original permanece intacto.

## Verificación

Se comprobó la identidad del PNG mediante SHA-256 y se revisó una previsualización de la cabecera horizontal, el icono adaptativo y el símbolo monocromático. Esta previsualización se renderizó a partir de los mismos recursos y coordenadas; no es una captura de una pantalla Android. La revisión en teléfono queda para las pruebas posteriores del usuario.

La compilación debug y del APK de pruebas instrumentadas terminó correctamente. Pasaron 115 pruebas unitarias sin fallos, errores ni omisiones. Lint terminó sin errores y con 34 advertencias. `git diff --check` pasó. El APK actualizado está en `app/build/outputs/apk/debug/app-debug.apk`. No se ejecutaron pruebas en teléfono ni se instaló la app en esta tarea.
