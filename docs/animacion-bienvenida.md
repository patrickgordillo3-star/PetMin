# Bienvenida a 24 FPS

La bienvenida utiliza el nuevo saludo del personaje generado en Google Flow durante **8 segundos a 24 FPS**: 192 posiciones de reproducción con recursos WebP de 384 × 512 píxeles. Se conservan los 190 fotogramas originales a su velocidad original; la pose final se mantiene durante las dos últimas posiciones para completar exactamente ocho segundos. No se acelera ni interpola el movimiento. Cada imagen tiene canal alfa: el fondo azul y el marco del video se retiran mediante segmentación del personaje.

El contorno se contrae suavemente y se descontamina su franja exterior para eliminar el halo azul/gris. La corrección del color se limita a dos píxeles próximos al interior opaco; no se extienden colores sobre zonas suaves completas de cola, pelaje o pañuelo. Un recorte común mantiene escala y posición. `PetMinWelcome` integra el personaje en un fondo celeste continuo con una sombra de contacto difusa bajo las patitas y el logo oficial horizontal en la parte superior.

La secuencia de imágenes no contiene audio ni utiliza un reproductor multimedia. El original descargado de Flow tenía una pista AAC; `tools/animation/flow/petmin_welcome_silent.mp4` conserva únicamente la pista de video, sin recomprimirla. El archivo animado `petmin_welcome_transparent.webp` sirve de vista previa con transparencia; Android usa los fotogramas individuales.

`PetMinWelcome` elige el fotograma por tiempo transcurrido usando el reloj de renderizado de Compose. La tasa objetivo es 24 FPS: si un dispositivo se retrasa, se saltan los fotogramas vencidos para conservar la duración. La tasa realmente mostrada depende del dispositivo. La decodificación ocurre en segundo plano con una caché de cuatro imágenes. El tiempo se conserva al recrear la actividad y se pausa en segundo plano. Las notificaciones de alimentación omiten la bienvenida.

## Regenerar los recursos

Con Python y las dependencias de procesamiento instaladas en un entorno separado (`imageio-ffmpeg`, `rembg[cpu]`, `Pillow`, `numpy`, `scipy`):

```powershell
python tools/animation/import_flow_welcome.py --preview-only
python tools/animation/import_flow_welcome.py
```

El script lee el MP4 silencioso, mantiene únicamente el componente conectado del personaje y usa un recorte común para todos los fotogramas para evitar cambios de escala. Genera la muestra de revisión en `build/flow-welcome/preview.jpg` y, sin `--preview-only`, reemplaza los WebP y su array de recursos. Guarda los recortes intermedios en `build/flow-welcome/natural-cutouts-v2` para no repetir la inferencia al reexportar. La primera ejecución descarga el modelo `isnet-general-use` a `build/flow-welcome/models`; el procesamiento del video ocurre localmente. Estas herramientas y modelos no se empaquetan en Android. No se necesitan credenciales de Google para regenerar los recursos desde el video ya guardado.

`generate_welcome_animation.py` y las poses de `tools/animation/source` se conservan como fuentes de la animación anterior. No ejecutar ese generador para actualizar la nueva bienvenida porque restauraría las poses antiguas.

## Verificación

Con Pillow disponible, comprobar que los recursos coinciden con la duración de la UI, tienen transparencia real y mantienen el personaje dentro del lienzo:

```powershell
python tools/validation/check_welcome_assets.py
```

```powershell
./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:lintDebug --offline
```

En un emulador o dispositivo dedicado a pruebas (el ejecutor conectado puede retirar la aplicación al finalizar; no usar este flujo con datos de uso diario sin respaldo):

```powershell
./gradlew.bat :app:connectedDebugAndroidTest
```

Las pruebas de temporización cubren la selección a 24 FPS, retrasos de renderizado y límites de la secuencia. Las pruebas instrumentadas de bienvenida cubren finalización, restauración durante y después del saludo y acceso desde notificaciones. Es necesario revisar también la fluidez en un dispositivo real.

La validación comprueba las 192 referencias, transparencia y márgenes de cada imagen. Las pruebas de temporización y restauración se ajustan a ocho segundos. La revisión en un dispositivo conectado debe comprobar el saludo completo, la sombra, la integración del contorno y la restauración al volver desde segundo plano.

Validación del 30 de noviembre de 2026: 177 pruebas unitarias correctas; compilación debug correcta; tres pruebas instrumentadas correctas en el Z2469N con Android 15 después de desbloquearlo. La prueba de captura/finalización también pasó al ejecutarla directamente con AndroidJUnitRunner. La captura revisada quedó en `build/flow-welcome/welcome-natural-device.png`; se verificaron logo, contorno, sombra y texto completos en la pantalla. La vista previa animada codificada dura 7999 ms por redondeo de milisegundos; la reproducción de Compose dura exactamente 8000 ms.

En esta ejecución, la limpieza de Gradle retiró el paquete y la captura del teléfono. Se reinstaló el APK mediante `adb install -r` y se repitió directamente la prueba de captura, sin la limpieza automática del ejecutor conectado. La versión final quedó instalada. No se pudo confirmar la conservación de los ajustes locales de sesión anteriores; se informó al usuario. Para futuras revisiones en un teléfono de uso diario, preparar un respaldo o utilizar un dispositivo separado y no asumir que la tarea conectada conservará la instalación y sus datos.
