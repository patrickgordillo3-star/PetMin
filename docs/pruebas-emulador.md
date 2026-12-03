# Pruebas de PetMin en teléfono y emulador

## Alcance

El equipo puede usar el mismo proyecto en un teléfono físico o en un Android Virtual Device (AVD). No se añadió un simulador de ESP32: las pruebas de hardware se harán posteriormente con una placa física. El juego obtiene las preguntas de PetMin Learn; el tutor usa respuestas reales de Gemini o Groq por Internet.

## Preparar Android Studio

1. Abre Tools → Device Manager y crea o inicia un teléfono virtual con una imagen Android compatible con el proyecto (`minSdk 24`). Para Live Edit usa API 30 o posterior.
2. Selecciona la variante `debug` del módulo `app` y el dispositivo virtual en el selector de ejecución.
3. Sincroniza Gradle y pulsa Run. Después de añadir la pestaña Juego se necesita una ejecución completa, porque Live Edit no incorpora cambios estructurales.
4. En el emulador prueba Inicio → Comidas → Aprender → Juego → Mascota. La barra permanece visible y volver a Juego no reinicia el reto de la sesión.

Esta documentación no crea ni instala un AVD automáticamente. Cada integrante debe usar una imagen disponible en su SDK de Android Studio.

## Servicios por Internet

Pet IA usa Gemini o Groq según las claves configuradas localmente al compilar. No necesita una dirección LAN ni un servidor de modelos en la computadora. Sin una API configurada, el chat muestra el error correspondiente. El banco de preguntas de PetMin Learn usa su propia dirección y la cuenta de Firebase.

## ESP32 físico: preparación para la siguiente prueba

El MQTT actual usa TLS y un broker remoto. El emulador y el teléfono usan la misma implementación y las mismas comprobaciones reales de disponibilidad, sesión, suscripciones y telemetría reciente. Conserva la dirección del broker MQTT real. La dirección del banco educativo y los proveedores del chat son configuraciones independientes.

Cuando se realice la prueba física, abre Configuración del dispensador desde el engranaje de la cabecera y usa la credencial MQTT autorizada. Un broker conectado no demuestra que el ESP32 esté disponible. La prueba manual requiere confirmación explícita y puede accionar la placa física; no la uses como comprobación de interfaz.

La pestaña Juego comienza un reto libre que no abre el dispensador. El botón **¡Reto listo!** conserva el flujo separado de una comida vigente: completar sus cinco respuestas puede solicitar una apertura al ESP32 real. El ACK confirma la orden al PWM, no gramos entregados. Evita que varios integrantes prueben órdenes simultáneamente sobre la misma placa.

No se enviaron órdenes físicas como parte de esta modificación.

## Referencias

- [Red del emulador y dirección del anfitrión](https://developer.android.com/studio/run/emulator-networking-address).
- [Requisitos y límites de Live Edit](https://developer.android.com/develop/ui/compose/tooling/iterative-development).
- [Protocolo MQTT de PetMin](esp32-mqtt.md).
