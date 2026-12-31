# Little Piano — practica piano en Android sin conexión

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · Español

Little Piano es una aplicación de piano de código abierto para principiantes en Android. Permite practicar con partituras, jugar a un juego de ritmo, tocar libremente y registrar interpretaciones. Funciona sin conexión en Android 7.0 (API 24) o posterior, sin cuenta ni permiso de micrófono.

[Web del proyecto](https://liuyueyi.github.io/nursery-rhyme-music/) · [Descargar APK](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [Privacidad](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![Pantalla principal de la aplicación](../home34.png)

## Funciones

- Practicar nota a nota con notación numérica o pentagrama, reproducción de ejemplo y velocidad ajustable.
- Juego de ritmo con tres velocidades y puntuaciones guardadas en el dispositivo.
- Varios sonidos de instrumentos, interpretación libre y grabación de piezas; importación y exportación individual de archivos `.piano` de hasta 16 MiB cada uno.
- Buscar por título, compositor o región, guardar favoritos y retomar el progreso local. La interfaz admite ocho idiomas.

## Instalación y compilación

Descarga el APK firmado desde [GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) e instálalo en Android 7.0 o posterior. El dispositivo puede solicitar permiso para instalar desde esa fuente.

Para compilar se necesitan JDK 21, Android SDK 36, NDK 28.2.13676358 y CMake 3.22.1. Ejecuta `./gradlew assembleDebug testDebugUnitTest lintDebug`. Consulta la [guía de desarrollo](../../README.md#构建和测试).

## Preguntas frecuentes

**¿Necesito Internet o una cuenta?** La aplicación funciona sin conexión y sin cuenta. La descarga o el uso de servicios externos para compartir pueden necesitar Internet.

**¿Se usa el micrófono para grabar?** No. Se registran las pulsaciones y sus tiempos. Al desinstalar o borrar los datos se eliminan las obras locales; las copias de seguridad y los archivos exportados pueden conservarse por separado.

**¿Todas las canciones y sonidos tienen licencia MIT?** No. La licencia MIT cubre el código original que sus colaboradores están autorizados a licenciar. Las partituras, letras, arreglos, muestras y otros contenidos de terceros tienen derechos independientes. Faltan pruebas completas de autorización mundial para el repertorio actual; consulta la [revisión de derechos](../copyright-review.md) y las [fuentes de audio](../recordings.md).

Desarrollador: yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [Contacto](mailto:yihuihuiyi@gmail.com) · [Licencia MIT](../../LICENSE)
