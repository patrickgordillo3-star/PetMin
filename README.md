# PetMin

PetMin es una aplicación Android educativa para promover el cuidado responsable de perros y gatos reales. Reúne información básica de una mascota, organización de horarios de alimentación y contenidos educativos en una interfaz en español.

## Funcionalidades disponibles

- **Perfil de mascota:** permite guardar, editar y eliminar nombre, especie y edad opcional en el dispositivo.
- **Horarios de alimentación:** permite crear, editar y eliminar horarios y cantidades expresadas en gramos. Estos datos son una referencia organizativa; guardar un horario no dispensa alimento.
- **Aprendizaje:** incluye una pregunta educativa, actividades familiares y un tutor conversacional conectado a Ollama. La respuesta del tutor proviene del servicio configurado; la aplicación muestra carga, errores y opción para reintentar.
- **Persistencia local:** Room almacena el perfil y los horarios mediante DAOs y un repositorio, con ViewModels que exponen estado para la interfaz.

La aplicación está construida con Kotlin, Jetpack Compose y Material 3. La arquitectura existente organiza la presentación con MVVM y el acceso a datos y servicios mediante repositorios.

## Ollama

El tutor usa el modelo `petmin-educador:latest` a través de Ollama. En el emulador Android, la URL predeterminada `http://10.0.2.2:11434` apunta al equipo anfitrión. Ollama debe estar ejecutándose allí y el modelo debe estar disponible localmente.

Consulta [`ai/ollama/README.md`](ai/ollama/README.md) para los pasos de configuración y las propiedades locales opcionales. No agregues configuraciones locales ni credenciales al repositorio.

## Requisitos

- Android Studio con soporte para el proyecto Android y Kotlin.
- JDK 17 para ejecutar Gradle 9.5.0.
- Android SDK Platform 37, que es el `compileSdk` del módulo.
- Un emulador o dispositivo Android compatible; el módulo declara `minSdk 24`.
- Para probar el tutor en el emulador, Ollama activo en el equipo anfitrión con el modelo indicado.

Las versiones de Android Gradle Plugin, Kotlin, Compose y Room están declaradas en `gradle/libs.versions.toml`; Gradle Wrapper fija Gradle 9.5.0.

## Compilar y ejecutar

Abre el proyecto en Android Studio, espera la sincronización de Gradle, selecciona un emulador o dispositivo y ejecuta la configuración `app`.

Desde PowerShell, en la raíz del repositorio, también puedes compilar la variante debug con:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Pruebas

El repositorio contiene pruebas unitarias y pruebas instrumentadas para validadores, ViewModels, persistencia Room, API de Ollama y navegación. Puedes ejecutarlas con:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Las pruebas instrumentadas requieren un emulador iniciado o un dispositivo conectado:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Estos son comandos disponibles; no implican que las pruebas se hayan ejecutado ni que hayan pasado en este cambio.

## Estado y pendientes

La integración con ESP32 y el dispensador **no está implementada**. La aplicación no se conecta al dispositivo, no recibe mediciones ni confirma entregas de alimento. El tutor educativo de Ollama no controla ni puede controlar directamente el dispensador.

Para completar la entrega TECSUP queda pendiente preparar un video narrado de 3 a 5 minutos que muestre el funcionamiento real del tutor educativo.
