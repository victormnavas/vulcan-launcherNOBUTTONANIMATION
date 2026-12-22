<div align="center">

<img src="docs/icon.svg" width="112" height="112" alt="Vulcan">

# Vulcan Launcher — Edición personal

**SIN ANIMACIÓN AL PULSAR ICONOS · APLICACIONES OCULTAS CON AUTENTICACIÓN BIOMÉTRICA**

Fork personal de Vulcan Launcher. Esta edición conserva la base ligera del proyecto original e incorpora dos cambios propios, probados en un Redmi Note 13 con HyperOS:

[![Versión estable](https://img.shields.io/github/v/release/victormnavaso-afk/vulcan-launcherNOBUTTONANIMATION?label=versi%C3%B3n%20estable&color=2f855a)](https://github.com/victormnavaso-afk/vulcan-launcherNOBUTTONANIMATION/releases/latest)
[![Android 8+](https://img.shields.io/badge/Android-8%2B-4E8F3A?logo=android&logoColor=white)](https://github.com/victormnavaso-afk/vulcan-launcherNOBUTTONANIMATION/releases/latest)
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-595752)](LICENSE)

<a href="https://github.com/victormnavaso-afk/vulcan-launcherNOBUTTONANIMATION/releases/latest/download/vulcan-sin-rebote-apps-ocultas-v1.0.0.apk"><img src="https://img.shields.io/badge/DESCARGAR%20APK%20ESTABLE-v1.0.0-2f855a?style=for-the-badge&logo=android&logoColor=white" alt="Descargar APK estable"></a>

</div>

## Qué cambia en este fork

### 1. Sin animación de rebote al pulsar los iconos

Se eliminó la animación de escala o rebote que se produce al presionar y soltar los iconos. La interacción queda directa, limpia y sin ese movimiento adicional. Se mantienen las demás funciones y animaciones propias del launcher.

### 2. Aplicaciones ocultas protegidas con autenticación del sistema

Se añadió la acción de gesto **«Aplicaciones ocultas»**. Al ejecutarla, Android solicita autenticación antes de revelar la lista:

- Usa la huella cuando el servicio biométrico del dispositivo está disponible.
- Si HyperOS no consigue iniciar la ventana biométrica, recurre a la pantalla segura de Android para solicitar el PIN, patrón o contraseña del dispositivo.
- La lista de aplicaciones ocultas sólo se muestra después de que Android confirma la autenticación.

La función no guarda ni recibe la huella, el PIN ni el patrón: la comprobación la realiza el propio sistema Android.

## Funciones heredadas de Vulcan

- Launcher ligero, con cuadrícula configurable, páginas, widgets y dock.
- Cajón de aplicaciones con búsqueda, pestañas, carpetas y favoritos.
- Gestos personalizables.
- Paquetes, formas y etiquetas de iconos.
- Insignias de notificaciones y página Now.
- Copias de seguridad e importación de diseños.
- Sin permiso de Internet, anuncios ni analítica en esta edición.

## Descargar e instalar

**[Descargar Vulcan Launcher — Sin Rebote + Aplicaciones Ocultas v1.0.0](https://github.com/victormnavaso-afk/vulcan-launcherNOBUTTONANIMATION/releases/latest/download/vulcan-sin-rebote-apps-ocultas-v1.0.0.apk)**

El APK de este fork utiliza un identificador de aplicación independiente del Vulcan original, por lo que puede convivir con él. Para actualizar esta edición en el futuro, instala una APK firmada con la misma clave que esta versión. No desinstales la versión que ya tienes funcionando antes de comprobar la firma de una actualización.

Requisito mínimo: Android 8.0 (API 26).

## Verificación

Cada publicación incluye el archivo SHA-256 correspondiente para comprobar la integridad del APK descargado.

## Proyecto original y licencia

Este trabajo es un fork de [Vulcan Launcher](https://github.com/krishnanunnir/vulcan-launcher), creado por Krishnanunni R. Se conservan los avisos de autoría y la [licencia MIT](LICENSE) del proyecto base. Las modificaciones específicas de esta edición se mantienen en este repositorio.

## Compilar desde el código fuente

Con Android SDK instalado:

```bash
./gradlew testDebugUnitTest assembleRelease
```
