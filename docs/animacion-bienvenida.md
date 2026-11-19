# Bienvenida a 24 FPS

La bienvenida utiliza 68 fotogramas a 24 FPS y dura aproximadamente 2,83 segundos. Los recursos WebP tienen 384 × 512 píxeles y se generan directamente desde las poses originales con calidad 95, evitando la compresión H.264 intermedia que tenía la versión a 30 FPS. El MP4 de vista previa se genera después a partir de esos mismos WebP. Los fotogramas intermedios usan interpolación de movimiento de FFmpeg; las pausas inicial y final se conservan. Bajar los FPS no elimina las deformaciones de interpolación en ojos y patita; siguen siendo una limitación de las ocho poses originales.

`PetMinWelcome` elige el fotograma por tiempo transcurrido usando el reloj de renderizado de Compose. La tasa objetivo es 24 FPS: si un dispositivo se retrasa, se saltan los fotogramas vencidos para conservar la duración. La tasa realmente mostrada depende del dispositivo. La decodificación ocurre en segundo plano con una caché de cuatro imágenes. El tiempo se conserva al recrear la actividad y se pausa en segundo plano. Las notificaciones de alimentación omiten la bienvenida.

## Regenerar los recursos

Con Python y un ejecutable de FFmpeg que incluya `minterpolate`, `libx264` y `libwebp`:

```powershell
python tools/animation/generate_welcome_animation.py --ffmpeg "RUTA/ffmpeg.exe"
```

El script utiliza los PNG originales de `tools/animation/source`, genera los WebP y su array de recursos y guarda `petmin_bienvenida_24fps.mp4` en `build/welcome-animation`. Las pausas reutilizan imágenes idénticas para evitar duplicados. No instala dependencias ni necesita credenciales. Los originales permanecen disponibles fuera de los recursos de Android para no aumentar el APK.

## Verificación

```powershell
./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:lintDebug --offline
```

Con un dispositivo Android conectado:

```powershell
./gradlew.bat :app:connectedDebugAndroidTest
```

Las pruebas de temporización cubren la selección a 24 FPS, retrasos de renderizado y límites de la secuencia. Las pruebas instrumentadas de bienvenida cubren finalización, restauración durante y después del saludo y acceso desde notificaciones. Es necesario revisar también la fluidez en un dispositivo real.
