# PetMin Learn conectado con PetMin Android — versión de prueba

El banco web permite publicar paquetes con preguntas aprobadas. La tienda identifica a la misma cuenta de Firebase que usa la app. El checkout **simula** una aprobación o rechazo: no hay tarjetas, cobros, pasarela ni pagos reales.

## Uso por Internet

La tienda está publicada en [https://petmin-iot.duckdns.org/tienda](https://petmin-iot.duckdns.org/tienda). La administración de [paquetes](https://petmin-iot.duckdns.org/paquetes) y [preguntas](https://petmin-iot.duckdns.org/preguntas) requiere las credenciales administrativas definidas en el servidor. La tienda y la app usan la misma cuenta Firebase del comprador.

El APK actualizado usa ese servidor HTTPS por defecto y migra una vez las direcciones antiguas de USB/emulador. En Juego → Conectar con PetMin Learn también puede seleccionarse **Usar servidor en Internet**. Después, Juego → Nuevo reto libre carga preguntas de los paquetes habilitados de la cuenta. Si aún no hay un paquete habilitado, completar una compra simulada en la tienda con la misma cuenta. No hay cobros reales.

Este flujo funciona con Wi-Fi o datos móviles. No necesita túnel USB, emulador ni que la computadora local esté encendida. El servidor debe permanecer encendido y conectado. El banco de la demo local se migró al servidor conservando su base; el perfil público añade contraseña administrativa y mantiene Firebase para la API.

Verificación externa del 1 de diciembre de 2026: tienda, configuración y catálogo HTTP 200; un paquete en el catálogo; API de preguntas sin token y rutas administrativas HTTP 401. Node-RED respondió HTTP 200 y MQTT 8883 completó TLS 1.2 con certificado validado. El APK se actualizó en el teléfono mediante `adb install -r`, sin desinstalación ni limpieza de datos. El usuario confirmó que el juego carga las preguntas después de desconectar el USB.

Detalles de operación y despliegue en [la guía del servidor](petmin-learn-servidor.md).

## Desarrollo local opcional

La demo está preparada en **http://localhost:8081/tienda**. La administración de paquetes está en **http://localhost:8081/paquetes** y el banco de esta demo en **http://localhost:8081/preguntas**.

El perfil `demo` utiliza `petminlearn-demo.mv.db`, separado de `petminlearn.mv.db`. El banco inicial se carga mediante las migraciones existentes; no se crean paquetes con nombres o precios inventados ni compras ficticias atribuidas a usuarios reales. Una base nueva comienza sin paquetes; los creados por el usuario se conservan.

Para iniciar la demo cuando no esté ejecutándose, abre PowerShell en PetMin-Learn:

```powershell
.\tools\Run-Demo.ps1 -Build
```

El script toma la configuración pública del proyecto Firebase desde el archivo local ignorado `../PetMin/app/google-services.json`. La clave se pasa por una variable de entorno al servidor, sin escribirla en el código ni mostrarla en los logs. Usa Java 21 o posterior; el parámetro `-JavaHome` permite elegir su instalación.

## Probar el recorrido local de desarrollo

1. En `/paquetes`, escribe el nombre, descripción, precio de referencia y moneda para la prueba. Selecciona al menos cinco preguntas aprobadas y crea el paquete.
2. En `/tienda`, inicia sesión con **la misma cuenta de Firebase de PetMin Android**. No se envían contraseñas al servidor Learn: el SDK web las tramita con Firebase.
3. Elige **Comprar en modo de prueba** y después **Simular pago aprobado**. Una simulación rechazada no habilita preguntas.
4. Instala el APK actualizado. En **Juego → Conectar con PetMin Learn**, elige el tipo de conexión.
5. Para emulador, guarda `http://10.0.2.2:8081`.
6. Para teléfono físico conectado por USB con depuración habilitada, prepara el túnel:

```powershell
adb reverse tcp:8081 tcp:8081
```

Luego guarda `http://127.0.0.1:8081` mediante **Usar teléfono por USB**.
7. Pulsa **Nuevo reto libre** o reintenta la preparación del reto. El servidor selecciona cinco preguntas de los paquetes habilitados para esa cuenta.
8. Repite la compra con resultado rechazado o usa otra cuenta sin compra aprobada: el servidor debe negar las preguntas. La app muestra el error y no sustituye ese fallo por preguntas locales.

La demo no escucha en la red Wi-Fi. HTTP solo se admite en Android debug para loopback, USB o el alias del emulador. Las conexiones remotas requieren HTTPS. El tutor Ollama sigue usando su configuración independiente.

## Garantías de la implementación

- La API valida la firma del ID token de Firebase con claves públicas de Google, su proyecto, emisor, audiencia, expiración, sujeto y tiempos de autenticación. El proyecto esperado es `petmin-eb99b`; no se necesitan claves privadas de una cuenta de servicio.
- El UID se obtiene del token validado, nunca de un campo enviado para elegir al comprador.
- Crear una orden solo la deja pendiente. La confirmación de prueba y la lectura de preguntas comprueban su propietario.
- Las órdenes guardan modo `DEMO`, importe y moneda del paquete. Repetir el identificador de solicitud no crea otra orden; repetir la misma confirmación es idempotente.
- Deshabilitar `petmin.store.demo-enabled` impide confirmar compras simuladas y excluye sus habilitaciones. No se convierten en pagos reales al cambiar el perfil.
- El catálogo público solo muestra metadatos. Las preguntas y respuestas correctas se entregan únicamente a cuentas habilitadas. Es un juego educativo con corrección en el cliente, no una evaluación académica protegida contra manipulación del dispositivo.
- Publicar un paquete guarda una copia estable del contenido aprobado. Editar o borrar una pregunta del banco después no altera un paquete ya publicado. Publica otro paquete para distribuir una revisión.
- La app usa la API para los retos nuevos, sin fallback local cuando faltan permisos o falla el servidor. Las misiones anteriores conservan sus preguntas guardadas.
- El formato de preguntas guardadas admite ahora tres o cuatro alternativas y sigue leyendo las misiones de formato anterior. Se mantienen Room v9, los puntos únicos, el avance por selección y los sonidos existentes.
- Las compras no envían órdenes al ESP32. Los retos de comida conservan su flujo anterior; el horario confirmado en la placa sigue siendo el respaldo independientemente de las compras o de la disponibilidad de Learn.
- La administración web continúa limitada al equipo local y sus formularios incorporan CSRF. No exponer este prototipo directamente a Internet ni tratar el checkout simulado como una integración de cobro.

## Archivos principales

En PetMin Android:
- `data/learn/LearnStoreConfig.kt`, `LearnStoreRepository.kt`.
- `data/ollama/OllamaChatRepository.kt`, `data/MissionQuestions.kt`, `MainActivity.kt`.
- `ui/components/LearnStoreSettings.kt`.
- `viewmodel/LearnViewModel.kt` y `PetMinViewModelFactory.kt`: inicio sin preguntas de ejemplo antes de validar los paquetes.
- Pruebas: `LearnStoreConfigTest.kt`, `PurchasedQuizSourceTest.kt`, `MissionQuestionsTest.kt`, `LearnStoreRepositoryTest.kt`, `PetMinNavigationTest.kt`.

En PetMin-Learn:
- `store/StorePackage.java`, `PurchaseOrder.java`, sus repositorios, `StoreModels.java`, `StoreService.java`, `StoreApiController.java`, `StoreSecurityConfig.java`, `StoreWebController.java`.
- Plantillas `store/admin.html`, `store/shop.html`, navegación y recursos `static/shop/`.
- `pom.xml`, `application.properties`, `application-demo.properties`, `tools/Run-Demo.ps1`.
- Pruebas: `StoreIntegrationTest.java`, `FirebaseTokenValidationTest.java` y adecuación CSRF de las pruebas MVC existentes.

## Validación

- PetMin-Learn: 33 pruebas correctas y JAR empaquetado. Las pruebas usan H2 en memoria; no generan compras en la base real.
- Android: 177 pruebas unitarias correctas; APK principal e instrumentado compilados. Lint: 0 errores y 33 advertencias.
- Sintaxis del módulo JavaScript verificada con Node.
- Demo real: tienda HTTP 200, configuración Firebase disponible, catálogo inicialmente vacío y API de preguntas HTTP 401 sin autenticación.
- Revisión visual en el navegador de la tienda y del formulario de paquetes. No se introdujeron credenciales ni se crearon compras desde el navegador.
- No había teléfono ni emulador conectado. La compra con una cuenta real de Firebase y el recorrido visual completo en el dispositivo quedan pendientes. No se realizaron cobros ni se enviaron órdenes físicas.

Referencias: [verificación de ID tokens de Firebase](https://firebase.google.com/docs/auth/admin/verify-id-tokens), [JWT en Spring Security](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html), [SDK web de Firebase](https://firebase.google.com/docs/web/setup).
