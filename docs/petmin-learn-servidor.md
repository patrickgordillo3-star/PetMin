# PetMin Learn por Internet

Destino preparado: `https://petmin-iot.duckdns.org`, servidor `179.66.140.229`, SSH `patrick` por puerto `2222`. Se reutiliza el certificado existente de ese dominio. Node-RED conserva `nodered.petmin.store` y MQTT conserva su listener TLS 8883.

El backend usa el perfil `server`, escucha exclusivamente en `127.0.0.1:8081` y se publica mediante un sitio Nginx nuevo para ese hostname. No se abre 8081 al exterior ni se reemplazan los sitios existentes. El servicio systemd se habilita al arrancar y se reinicia si termina. Esto elimina la dependencia del teléfono por USB y de que la computadora de desarrollo permanezca encendida; el servidor y su conexión deben seguir disponibles.

## Datos y autenticación

- El paquete incluye una copia de `PetMin-Learn/petminlearn-demo.mv.db`, la base usada por el juego local. La herramienta exige acceso exclusivo antes de copiarla; si está abierta, debe cerrarse Learn local con Ctrl+C y volver a preparar el paquete.
- Se conservan preguntas, paquetes y compras de prueba de esa base. No se combinan automáticamente con la base independiente de 8080. El parámetro `-DatabasePath` permite elegir otra base cerrada; `-WithoutDatabase` crea explícitamente un banco nuevo.
- La API del juego mantiene la validación de Firebase para `petmin-eb99b` y entrega únicamente preguntas habilitadas para el UID autenticado.
- La administración del banco, estudiantes y paquetes requiere un usuario adulto y una contraseña BCrypt en el perfil público. La dirección loopback del proxy nunca basta para autorizarla. Los formularios mantienen CSRF.
- Las compras siguen siendo simuladas y no cobran dinero. El instalador configura explícitamente ese modo; no agrega una pasarela ni convierte las pruebas en pagos reales.
- La base se guarda en `/var/lib/petmin-learn/petminlearn.mv.db`, separada del JAR y protegida por permisos del usuario de servicio. La configuración administrativa se guarda en `/etc/petmin-learn/server.env`, solo legible por root. No enviar contraseñas al chat ni subir el paquete o la base a Git.

## Preparación local

Tras ejecutar correctamente `mvn package` en PetMin-Learn:

```powershell
cd C:\Users\Usuario\Downloads\Petmin-App\PetMin
.\tools\learn\Build-ServerBundle.ps1
```

Se genera `build/learn-server/petmin-learn-server.tar.gz`. Incluye JAR, base elegida, configuración pública de Firebase y scripts con sumas SHA-256. No incluye contraseñas de administración ni claves privadas de Firebase. La carpeta build está excluida de Git.

## Subir desde PowerShell de Windows

```powershell
scp -P 2222 "C:\Users\Usuario\Downloads\Petmin-App\PetMin\build\learn-server\petmin-learn-server.tar.gz" patrick@179.66.140.229:~/
ssh -p 2222 patrick@179.66.140.229
```

Introducir la contraseña SSH únicamente en el prompt local.

## Instalar dentro de la sesión Linux

El prompt debe ser `patrick@srv2204537:~$`, no `PS C:\...>`:

```sh
sudo apt update
sudo apt install openjdk-21-jre-headless apache2-utils curl
mkdir -p ~/petmin-learn-server
tar -xzf ~/petmin-learn-server.tar.gz -C ~/petmin-learn-server
sudo bash ~/petmin-learn-server/install-server.sh petmin-iot.duckdns.org 179.66.140.229
```

El instalador solicita un usuario administrativo y una contraseña nueva de al menos 12 caracteres. La contraseña se introduce dos veces sin mostrarse; solo se guarda su hash BCrypt. Las credenciales no se pasan como argumentos de procesos ni se imprimen.

Comprueba Java, DNS, certificado, integridad del paquete y que no haya un sitio o instalación previa para el hostname. Rechaza un puerto 8081 ocupado y no sobrescribe bases o instalaciones existentes. Verifica API pública 200 y administración/API de preguntas 401 sin credenciales antes de publicar. Luego valida Nginx, recarga únicamente su configuración y comprueba HTTPS local con SNI y certificado verificado. Instala un hook Certbot para recargar Nginx al renovar ese certificado, conservando el hook existente de MQTT.

Es un instalador de primera publicación: si falla retira solo su configuración nueva y conserva los datos ya creados para inspección. No ejecutarlo a ciegas sobre una instalación existente para actualizarla. Para una actualización futura, planificar respaldo consistente y mantenimiento; nunca copiar o sobrescribir una H2 abierta.

### Reanudar después del fallo HTTPS observado

El primer intento llegó a iniciar Learn, pero la comprobación HTTPS recibió un certificado para otro hostname y retiró la instalación nueva. Los errores de conexión local durante los primeros segundos correspondían a la espera de arranque; no fueron el error final. La comprobación se realizaba inmediatamente después de señalar la recarga de Nginx, que cambia de trabajadores de forma gradual. Esto permite una respuesta transitoria del sitio anterior; si el problema persiste, también debe revisarse la configuración efectiva de Nginx.

El instalador corregido espera y reintenta con validación completa de certificado y hostname, sin usar `-k`. Además exige la configuración JSON del proyecto Firebase correcto, no solo un HTTP 200. Si no se estabiliza, muestra el certificado público que Nginx está presentando antes de retirar la configuración nueva. La limpieza por ERR solo se ejecuta en el proceso principal, evitando que un fallo dentro de una sustitución de comando la repita dos veces.

Subir el paquete regenerado desde Windows, extraerlo de nuevo en el servidor y ejecutar:

```sh
sudo bash ~/petmin-learn-server/install-server.sh petmin-iot.duckdns.org 179.66.140.229 --resume
```

`--resume` requiere la base conservada y no la reemplaza por la copia del paquete. Antes del arranque hace una copia protegida y comprobada en `/var/backups/petmin-learn/`. Continúa rechazando instalaciones activas o configuraciones previas: este modo solo completa la primera publicación que se retiró tras el fallo. Vuelve a pedir las credenciales administrativas porque el intento fallido retiró su archivo de configuración.

Pruebas locales de esta corrección: `tools/learn/test-deployment.sh`, seis casos correctos: certificado transitorio tras recarga, rechazo persistente de certificado incorrecto, rechazo de otro sitio con HTTP 200, conservación del banco en reanudación, importación solo a un destino nuevo y una única limpieza ante error en un subproceso. No contactan servicios ni bases reales.

## Verificar y conectar Android

```sh
systemctl is-active petmin-learn nginx
sudo journalctl -u petmin-learn -n 40 --no-pager
curl -I https://petmin-iot.duckdns.org/tienda
```

Desde otra red, confirmar tienda/configuración pública accesibles y API `/api/v1/mobile/quiz` con 401 sin token. `/paquetes`, `/preguntas` y `/estudiantes` deben solicitar autenticación. Comprobar también que Node-RED y MQTT siguen disponibles.

Instalar el APK Android actualizado con `adb install -r` cuando el servicio esté verificado. No utilizar el ejecutor de pruebas de Gradle en un teléfono con datos de uso diario sin respaldo, porque su limpieza puede retirar la app. El nuevo cliente usa el servidor HTTPS por defecto; migra una sola vez los antiguos valores USB/emulador por cuenta y conserva las direcciones personalizadas. Las opciones locales quedan disponibles explícitamente en las opciones de desarrollo.

Con Wi-Fi o datos móviles, iniciar sesión en tienda y app con la misma cuenta. Los paquetes habilitados del banco migrado deben cargar cinco preguntas. Una cuenta sin paquete debe recibir el aviso de acceso pendiente; no se generan preguntas de reemplazo cuando falla el servidor. Desconectar el cable USB y repetir la prueba.

## Estado y límites

Publicación completada por el operador el 1 de diciembre de 2026 con `--resume`, conservando la base y creando el respaldo `/var/backups/petmin-learn/20261201-110735-29744`. El instalador confirmó arranque de Learn y HTTPS local. La comprobación externa confirmó `/tienda`, `/api/v1/public/config` y `/api/v1/public/catalog` con HTTP 200, proyecto `petmin-eb99b`, modo simulado y un paquete en el catálogo. `/api/v1/mobile/quiz`, `/paquetes` y `/preguntas` respondieron HTTP 401 sin credenciales. Node-RED respondió HTTP 200 y MQTT 8883 completó TLS 1.2 con certificado verificado.

Validación local: backend con 37 pruebas correctas; Android con 178 pruebas correctas y APK debug compilado; seis pruebas del instalador corregido, sintaxis Bash, finales LF y revisión de espacios correctos. El APK nuevo se instaló en el teléfono mediante `adb install -r`, sin desinstalar ni borrar datos y sin usar el ejecutor conectado de pruebas. El usuario confirmó que las preguntas cargan con el USB desconectado. El despliegue y el recorrido móvil solicitado quedaron verificados; las compras continúan siendo simuladas.

Referencias: [HTTP Basic en Spring Security](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html), [cabeceras de proxy en Spring Boot](https://docs.spring.io/spring-boot/how-to/webserver.html), [proxy HTTP de Nginx](https://nginx.org/en/docs/http/ngx_http_proxy_module.html).

La recarga y transición de trabajadores se documenta en [control de Nginx](https://nginx.org/en/docs/control.html).
