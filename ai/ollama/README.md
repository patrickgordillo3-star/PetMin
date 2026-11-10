# Conexión local de Ollama para PetMin

PetMin usa `petmin-educador:latest` mediante `POST /api/chat`. La configuración predeterminada `http://10.0.2.2:11434` sirve para que el emulador Android acceda al equipo anfitrión. En un teléfono físico, abre el engranaje de configuración del chat y guarda la IP local de la computadora, por ejemplo `http://192.168.x.x:11434`.

## Conectar un teléfono físico

1. Conecta el teléfono y la computadora a la misma red Wi-Fi.
2. En Windows, configura `OLLAMA_HOST` como `0.0.0.0:11434` en las variables de entorno del usuario y reinicia Ollama desde el menú Inicio. Ollama escucha solo en `127.0.0.1` por defecto; la variable permite que otros equipos de la red local lleguen al servicio. Consulta la [guía oficial de Ollama para exponer el servicio en la red](https://github.com/ollama/ollama/blob/main/docs/faq.mdx#how-can-i-expose-ollama-on-my-network).
3. Permite el puerto TCP 11434 en el Firewall de Windows para redes privadas. No crees una regla de acceso público ni reenvíes el puerto del router.
4. Averigua la dirección IPv4 de la computadora con `ipconfig` y guárdala en PetMin, en el engranaje del chat, con el formato `http://DIRECCION-IP:11434`.
5. Verifica que el modelo esté instalado con `ollama list` y envía una consulta desde el chat.

La conexión HTTP a IP local se permite solo en la variante debug de Android. La dirección se guarda en preferencias locales del teléfono; no se agrega al código fuente ni se sincroniza.

Para cambiar los valores sin editar el código, agrega estas propiedades a `local.properties` (archivo local ignorado por Git):

```properties
petmin.ollama.baseUrl=http://10.0.2.2:11434
petmin.ollama.model=petmin-educador:latest
```

En Windows, inicia Ollama y confirma el modelo con `ollama list`. La variante debug permite HTTP para el servidor local configurado en `src/debug/res/xml/network_security_config.xml`; la variante release no incluye esa política de tráfico sin cifrar. No uses la configuración de red local en una red pública.
