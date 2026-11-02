# Conexión local de Ollama para PetMin

PetMin usa `petmin-educador:latest` mediante `POST /api/chat`. La configuración de desarrollo predeterminada apunta a `http://10.0.2.2:11434`, la dirección de acceso del emulador Android al equipo anfitrión.

Para cambiar los valores sin editar el código, agrega estas propiedades a `local.properties` (archivo local ignorado por Git):

```properties
petmin.ollama.baseUrl=http://10.0.2.2:11434
petmin.ollama.model=petmin-educador:latest
```

En Windows, inicia Ollama y confirma el modelo con `ollama list`. La variante debug permite HTTP sin cifrar únicamente a `10.0.2.2`, `localhost` y `127.0.0.1` mediante `src/debug/res/xml/network_security_config.xml`; el acceso HTTP general está deshabilitado y la configuración no se incluye en la variante release. No se configura conexión a ESP32 ni funciones de control del dispensador.
