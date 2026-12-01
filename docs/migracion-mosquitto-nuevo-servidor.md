# Migración al nuevo servidor Mosquitto

Servidor indicado por el usuario: `179.66.140.229`, SSH por `2222`, usuario SSH `patrick`. El usuario confirmó Mosquitto activo y mostró un listener `1883` en `0.0.0.0`, definido en `/etc/mosquitto/conf.d/esp32.conf`, con `allow_anonymous false` y `password_file /etc/mosquitto/passwd`. No se mostraron certificados ni ACL en esa configuración.

La consulta DNS pública mediante `1.1.1.1`, después del cambio realizado por el usuario el 28 de noviembre de 2026, confirmó `petmin-iot.duckdns.org` en `179.66.140.229`. El usuario también mostró la emisión correcta del certificado mediante Certbot con Nginx, con vencimiento el 26 de febrero de 2027. El intento SSH del agente no disponía de autenticación por clave; la instalación remota la ejecuta el operador.

Esta preparación conserva el dominio actual. Si se usará otro, revisar el nombre de servidor en Android y firmware antes de ejecutar estos pasos. El puerto SSH 2222 no es un puerto MQTT.

## 1. Dominio y certificado

En DuckDNS, actualizar el registro A de `petmin-iot.duckdns.org` a `179.66.140.229`. Comprobar y retirar un registro AAAA antiguo si no se configuró IPv6 en el nuevo servidor. No publicar el token de DuckDNS.

Permitir TCP 8883 en el firewall del proveedor y del servidor. Para la validación HTTP de Certbot, TCP 80 debe poder llegar al nuevo servidor. Conservar el acceso SSH existente; no reinicializar las reglas del firewall.

Si la dirección pública utiliza NAT o reenvío de puertos, también deben reenviarse 80 y 8883 al equipo Debian. Que funcione SSH por 2222 no demuestra que estos dos puertos lleguen a ese equipo.

Comprobar primero si otro servicio usa 80:

```sh
sudo ss -lntp | grep ':80 '
```

El usuario confirmó que Nginx ocupa 80 y completó estos pasos para obtener el certificado:

```sh
sudo nginx -t
sudo cp -a /etc/nginx "/etc/nginx.backup-$(date +%Y%m%d-%H%M%S)"
sudo apt update
sudo apt install certbot python3-certbot-nginx
sudo certbot certonly --nginx --key-type rsa --rsa-key-size 2048 --preferred-chain "ISRG Root X1" -d petmin-iot.duckdns.org
```

Certbot solicita los datos y aceptación que correspondan de forma interactiva. No se inventa un correo ni se aceptan acuerdos automáticamente. La cadena ISRG Root X1 mantiene compatibilidad con la CA pública incluida en el firmware actual; el instalador verifica esa cadena y el nombre del certificado.

## 2. Copiar los archivos preparados

En una consola PowerShell de la computadora, no dentro del prompt Linux:

```powershell
scp -P 2222 -r "C:\Users\Usuario\Downloads\Petmin-App\PetMin\deploy\mosquitto" patrick@179.66.140.229:~/petmin-mosquitto
```

La contraseña SSH se introduce únicamente en el prompt local. En la sesión SSH del servidor:

```sh
sudo bash ~/petmin-mosquitto/migrate-new-server.sh petmin-iot.duckdns.org 179.66.140.229
```

El instalador se detiene antes de modificar Mosquitto si el DNS, los archivos esperados, el certificado, su cadena o la clave no corresponden. No instala paquetes ni solicita certificados. Antes de cambiar la configuración, guarda copias locales protegidas bajo `/var/backups/petmin-mqtt/`.

Solicita contraseñas nuevas y distintas para los usuarios que ya utiliza el proyecto:

- Android: `petmin-app-test-001`.
- ESP32: `petmin-device-001`.

No usa `mosquitto_passwd -c`, por lo que no vacía el archivo de usuarios existente. La ACL permite únicamente los topics que requiere cada rol; otros usuarios del archivo no reciben permisos implícitos.

Sustituye el listener de `esp32.conf` por TLS 8883, conserva persistencia y logs de la configuración principal de Debian, copia el certificado con permisos restringidos y comprueba el arranque y un handshake TLS local. Ante un fallo de la migración restaura la configuración y las credenciales anteriores. No modifica el firewall ni publica órdenes MQTT.

## 3. Renovación y clientes

El script instala un hook Certbot que vuelve a comprobar la cadena y copia los certificados renovados antes de recargar Mosquitto. Verificar en el servidor:

```sh
systemctl status certbot.timer --no-pager
sudo certbot renew --dry-run
sudo ss -lntp | grep -E ':1883|:8883'
```

Si no existe o no está activo el temporizador, revisar el mecanismo de renovación de la instalación concreta de Certbot. La prueba `--dry-run` no ejecuta los hooks de despliegue salvo que se lo pida explícitamente; no demuestra por sí sola que el broker haya recibido un certificado renovado.

Android y ESP32 ya usan `petmin-iot.duckdns.org:8883` con TLS, así que conservar ese dominio no requiere cambiar el host en su código. Introducir la nueva contraseña Android desde la configuración de la app. La nueva contraseña del ESP32 se guarda en su `secrets.h` local excluido de Git y después se compila/carga el firmware; no enviar el secreto al chat.

No conectar por IP omitiendo la validación del certificado ni utilizar `setInsecure()`. Conexión del broker, disponibilidad del ESP32 y confirmación física son estados distintos.

## Archivos y validación

- `deploy/mosquitto/new-server.conf.example`: listener para la instalación nueva que mostró el usuario.
- `deploy/mosquitto/migrate-new-server.sh`: comprobaciones, instalación y rollback.
- `deploy/mosquitto/renew-petmin.sh.example`: hook de renovación.
- `deploy/mosquitto/petmin.conf.example`: evita duplicar la persistencia de Debian.
- `.gitattributes`: conserva los archivos de despliegue con finales de línea Linux.

El DNS está confirmado y el operador mostró la emisión del certificado. Falta ejecutar la migración de Mosquitto, comprobar el firewall y TLS desde fuera, verificar autenticación/ACL de ambos clientes y realizar pruebas con telemetría real. No se envió una apertura del servo.

Verificaciones locales realizadas: `bash -n` del instalador y del hook con Git Bash, finales de línea LF y `git diff --check`, correctos. No se ejecutaron los scripts de instalación ni renovación en el servidor. La validación de la cadena también exige el hostname antes de instalar o renovar certificados.

Referencias: [configuración Mosquitto](https://mosquitto.org/man/mosquitto-conf-5.html), [Certbot](https://certbot.eff.org/instructions), [cadenas de confianza Let's Encrypt](https://letsencrypt.org/certificates/).
