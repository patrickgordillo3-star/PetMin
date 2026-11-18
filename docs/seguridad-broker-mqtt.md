# Seguridad del broker MQTT PetMin

## Incidente actual

El servicio Mosquitto ya está activo bajo systemd y escucha en TLS 8883. Sin embargo, la captura de `htop` muestra procesos con nombres de kernel falsificados que ejecutan configuraciones desde `/tmp` y ejecutables ocultos desde `/var/tmp`, usando casi toda la CPU. Esto es un indicador fuerte de que el VPS está comprometido. No uses el host para credenciales nuevas ni confíes en que matar esos procesos lo sanee. Aísla el VPS desde el panel del proveedor, conserva una instantánea si necesitas evidencia y reconstruye el sistema desde una imagen limpia antes de volver a publicar el broker. Cambia desde un equipo limpio las contraseñas de SSH, proveedor y servicios cuyos secretos estaban en el host. La contraseña MQTT recién establecida también debe rotarse después de la reconstrucción.

El proceso antiguo que ocupaba 8883 estaba ejecutando `/etc/mosquitto/petmin/petmin.conf` manualmente; por eso systemd encontró `Address already in use`. Se detuvo el proceso duplicado y systemd levantó el broker con `/etc/mosquitto/conf.d/petmin.conf`. Eso corrige la administración del servicio, pero no elimina el compromiso visible en `htop`.

La salida anterior de `mosquitto_sub -h localhost -t ...` probaba el puerto 1883 predeterminado y no verificaba el listener TLS 8883. `Connection Refused: not authorised` sin credenciales es el rechazo esperado en un listener con autenticación.

Los ejemplos de esta carpeta limitan el broker a TLS en 8883, deshabilitan acceso anónimo y aplican permisos por usuario y tópico. Sus rutas ahora coinciden con la estructura observada en el VPS: `/etc/mosquitto/petmin/passwd`, `/etc/mosquitto/petmin/acl` y `/etc/mosquitto/petmin/certs/`. La app conserva su usuario configurado `petmin-app-test-001`; el ESP32 usa `petmin-device-001`. No hay contraseñas ni claves privadas en los ejemplos.

## Reconstrucción segura en Debian

No copies `/etc`, los binarios, los procesos, el archivo `passwd`, ni claves/certificados privados desde el VPS comprometido. Crea una instalación Debian nueva desde el proveedor. Restringe SSH a tu IP administrativa, usa una clave SSH nueva y conserva acceso a la consola del proveedor durante el cambio.

Instala Mosquitto y prepara directorios con acceso limitado:

```sh
sudo apt update
sudo apt install mosquitto
sudo install -d -o root -g mosquitto -m 750 /etc/mosquitto/petmin/certs
```

Obtén un certificado TLS nuevo para `petmin-iot.duckdns.org` y coloca su cadena y clave privada en las rutas del ejemplo. Deja la clave privada legible solo por root y el grupo `mosquitto`; el directorio debe permitir que el servicio acceda a los archivos. No reutilices certificados privados del VPS comprometido.

Instala `deploy/mosquitto/petmin.conf.example` como `/etc/mosquitto/conf.d/petmin.conf`. No configures un listener público en 1883. Si solo se usa TLS, abre TCP 8883 en el firewall del proveedor y el firewall local; restringe SSH a tu IP y no expongas Node-RED al público.

## Usuarios, contraseñas y ACL

Genera contraseñas largas, únicas y distintas para Android y el ESP32. Estos comandos preguntan la contraseña sin ponerla en el historial. El archivo debe ser nuevo en la instalación limpia; `-c` lo sobrescribe si ya existe:

```sh
sudo mosquitto_passwd -c /etc/mosquitto/petmin/passwd petmin-app-test-001
sudo mosquitto_passwd /etc/mosquitto/petmin/passwd petmin-device-001
sudo install -o root -g mosquitto -m 640 deploy/mosquitto/acl.example /etc/mosquitto/petmin/acl
sudo chown mosquitto:mosquitto /etc/mosquitto/petmin/passwd /etc/mosquitto/petmin/acl
sudo chmod 640 /etc/mosquitto/petmin/passwd /etc/mosquitto/petmin/acl
```

Actualiza la contraseña del ESP32 en su `secrets.h` local (nunca en Git) y la de Android en la app. El usuario de la app puede escribir solo `/command` y leer solo telemetría/confirmaciones; el ESP32 puede leer `/command` y publicar disponibilidad, estado y ACK. Esta separación reduce el daño posible si se filtra una cuenta.

Antes del reinicio, asegúrate de que el servicio puede leer los archivos y certificados. Luego reinicia y comprueba el estado:

```sh
sudo systemctl restart mosquitto
sudo systemctl --no-pager --full status mosquitto
sudo journalctl -u mosquitto -n 50 --no-pager
sudo ss -lntp | grep mosquitto
```

El broker debe escuchar en 8883 y no en 1883. En el firewall del VPS y el firewall del proveedor, permite TCP 8883 y bloquea TCP 1883. No abras otros puertos MQTT sin TLS a Internet. Comprueba desde otro equipo que 8883 acepta al cliente autorizado y que 1883 no es accesible. En el servidor, un `mosquitto_sub -h localhost` sin `-p 8883`, TLS y credenciales solo prueba el listener predeterminado; el rechazo `not authorised` por sí solo no es un fallo.

## Comprobación antes de reconectar clientes

Revisa que el servicio esté activo y que solo escuche en 8883, valida desde fuera que 1883 esté cerrado y que una conexión sin credenciales sea rechazada. Después conecta primero la app con su nueva contraseña y verifica SUBACK/ACL; por último actualiza el `secrets.h` local, carga el firmware y conecta el ESP32. No restaures contraseñas ni archivos de usuarios del host anterior.

Referencias oficiales: [opciones de configuración de Mosquitto](https://mosquitto.org/man/mosquitto-conf-5.html), [autenticación](https://mosquitto.org/documentation/authentication-methods/), [formato de ACL](https://mosquitto.org/documentation/plugins/acl-file/) y [gestión segura del archivo de contraseñas](https://mosquitto.org/man/mosquitto_passwd-1.html).
