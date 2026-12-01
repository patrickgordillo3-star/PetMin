# Organización del panel de PetMin Learn

Esta primera reorganización se centra en el panel administrativo y su navegación.

- Navegación lateral en escritorio, con **Inicio**, **Contenido** (Banco de preguntas y Paquetes) y **Gestión educativa** (Docentes, Aulas, Estudiantes y Asignaciones).
- Menú desplegable nativo en pantallas pequeñas. La sección activa se identifica también dentro de formularios de creación/edición. El encabezado muestra la ubicación y el acceso **Ver tienda**, que abre otra pestaña.
- Inicio compacto con cifras reales del banco, accesos para crear preguntas, preparar paquetes y consultar la tienda. Los temas y la gestión educativa quedan en una segunda sección. La tarjeta de preguntas pendientes es informativa: no enlaza a un filtro inexistente.
- Enlace para saltar al contenido, navegación etiquetada y foco de teclado visible.

La tienda pública conserva sus formularios, autenticación Firebase y checkout de prueba. Las preguntas, paquetes, estudiantes y asignaciones siguen usando sus servicios/repositorios actuales. No se cambian las reglas de aprobación, compra, preguntas del juego ni permisos de administración.

## Archivos principales

En PetMin-Learn: `templates/fragments/nav.html`, `templates/inicio.html`, `static/css/workspace.css` y `config/WorkspaceNavigationAdvice.java`. Las demás vistas administrativas incorporan únicamente el estilo compartido y el destino del enlace al contenido; `store/admin.html` añade el destino de Crear paquete. `WorkspaceNavigationAdviceTest.java` comprueba selección de sección en formularios anidados, prefijos de despliegue y rutas desconocidas.

Vista previa local: `http://127.0.0.1:18082/`, con una copia aislada del banco en `PetMin/build/learn-workspace-preview/preview.mv.db`. Escucha solo en loopback, usa el perfil local y no representa una publicación en Internet. La revisión visual se realizó en el navegador en escritorio y a 390 × 844, abriendo el menú móvil y accediendo a Banco y Paquetes. No se enviaron formularios ni se modificaron datos originales o remotos durante la revisión.

## Actualizar la instalación existente

Se dispone de un actualizador separado de la primera instalación. **No utilizar install-server.sh ni --resume sobre el servicio ya publicado.**

Preparar el paquete después de `mvn package`:

```powershell
cd C:\Users\Usuario\Downloads\Petmin-App\PetMin
.\tools\learn\Build-UpdateBundle.ps1
scp -P 2222 "C:\Users\Usuario\Downloads\Petmin-App\PetMin\build\learn-server\petmin-learn-update.tar.gz" patrick@179.66.140.229:~/
```

El paquete contiene únicamente el JAR, el actualizador, las comprobaciones HTTPS y sus sumas de integridad. No contiene una base ni credenciales. En la sesión SSH de Linux:

```sh
mkdir -p ~/petmin-learn-update
tar -xzf ~/petmin-learn-update.tar.gz -C ~/petmin-learn-update
sudo bash ~/petmin-learn-update/update-server.sh petmin-iot.duckdns.org
```

El actualizador detiene brevemente solo Learn, respalda el JAR anterior y su base cerrada bajo `/var/backups/petmin-learn/update-*`, sustituye el JAR y arranca el mismo servicio con sus credenciales y base existentes. Comprueba API, protección administrativa, nuevo CSS y HTTPS. Si falla, repone el JAR anterior y vuelve a iniciar el servicio; no restaura automáticamente una base sobre datos posteriores. No modifica Nginx, Node-RED, MQTT ni el firewall.

Después de publicar, comprobar el panel autenticado y la tienda/app. La copia pública sigue en la versión anterior hasta ejecutar y verificar esa actualización.

## Validación realizada

El 1 de diciembre de 2026 pasaron 40 pruebas Java, sin fallos ni errores. El JAR ejecutable se empaquetó correctamente tras separar el JAR de ejecución de la vista previa del directorio target, evitando el bloqueo de archivos de Windows. Se verificaron la sintaxis Bash del actualizador y las sumas SHA-256 de los tres archivos del paquete. La navegación, el inicio, el banco y el acceso a paquetes se revisaron en el navegador en escritorio y móvil. El panel final quedó abierto en la vista previa local. La actualización remota sigue pendiente de ejecución por el operador.
