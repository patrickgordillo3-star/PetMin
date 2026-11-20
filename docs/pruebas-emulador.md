# Pruebas de PetMin en teléfono y emulador

## Alcance

El equipo puede usar el mismo proyecto en un teléfono físico o en un Android Virtual Device (AVD). No se añadió un simulador de ESP32: las pruebas de hardware se harán posteriormente con una placa física. El juego libre funciona con el banco educativo local; el chat requiere respuestas reales de Ollama.

## Preparar Android Studio

1. Abre Tools → Device Manager y crea o inicia un teléfono virtual con una imagen Android compatible con el proyecto (`minSdk 24`). Para Live Edit usa API 30 o posterior.
2. Selecciona la variante `debug` del módulo `app` y el dispositivo virtual en el selector de ejecución.
3. Sincroniza Gradle y pulsa Run. Después de añadir la pestaña Juego se necesita una ejecución completa, porque Live Edit no incorpora cambios estructurales.
4. En el emulador prueba Inicio → Comidas → Aprender → Juego → Mascota. La barra permanece visible y volver a Juego no reinicia el reto de la sesión.

Esta documentación no crea ni instala un AVD automáticamente. Cada integrante debe usar una imagen disponible en su SDK de Android Studio.

## Ollama de la computadora

En Aprender, abre el engranaje y pulsa **Usar emulador de Android Studio**. El campo toma `http://10.0.2.2:11434`; pulsa **Guardar** para aplicarlo o **Cancelar** para conservar la dirección anterior. Esta dirección apunta al anfitrión del emulador, no al ESP32.

Ollama debe estar ejecutándose en la misma computadora y tener instalado el modelo del proyecto. Una dirección guardada no confirma conectividad: el chat muestra carga, respuesta real o error. En un teléfono físico usa la IP real de la computadora y permite el acceso LAN de Ollama. No copies una IP personal ni contraseñas al código fuente.

## ESP32 físico: preparación para la siguiente prueba

El MQTT actual usa TLS y un broker remoto. El emulador y el teléfono usan la misma implementación y las mismas comprobaciones reales de disponibilidad, sesión, suscripciones y telemetría reciente. **No cambies el broker por `10.0.2.2`**: esa dirección corresponde solamente a Ollama en la computadora.

Cuando se realice la prueba física, abre Configuración del dispensador desde el engranaje de la cabecera y usa la credencial MQTT autorizada. Un broker conectado no demuestra que el ESP32 esté disponible. La prueba manual requiere confirmación explícita y puede accionar la placa física; no la uses como comprobación de interfaz.

La pestaña Juego comienza un reto libre que no abre el dispensador. El botón **¡Reto listo!** conserva el flujo separado de una comida vigente: completar sus cinco respuestas puede solicitar una apertura al ESP32 real. El ACK confirma la orden al PWM, no gramos entregados. Evita que varios integrantes prueben órdenes simultáneamente sobre la misma placa.

No se enviaron órdenes físicas como parte de esta modificación.

## Referencias

- [Red del emulador y dirección del anfitrión](https://developer.android.com/studio/run/emulator-networking-address).
- [Requisitos y límites de Live Edit](https://developer.android.com/develop/ui/compose/tooling/iterative-development).
- [Protocolo MQTT de PetMin](esp32-mqtt.md).
