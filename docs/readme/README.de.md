# Little Piano — Klavier üben auf Android, auch offline

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Français](README.fr.md) · Deutsch · [Español](README.es.md)

Little Piano ist eine quelloffene Android-Klavier-App für Anfängerinnen und Anfänger. Sie bietet Notenübungen, ein Rhythmusspiel, freies Spielen und die Aufnahme eigener Darbietungen. Die App läuft ab Android 7.0 (API 24) offline und benötigt weder Konto noch Mikrofonberechtigung.

[Projektseite](https://liuyueyi.github.io/nursery-rhyme-music/) · [APK herunterladen](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [Datenschutz](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![Startbildschirm der App](../home34.png)

## Funktionen

- Zahlen- und Notenschrift Ton für Ton üben, mit Vorspiel und einstellbarer Geschwindigkeit.
- Rhythmusspiel mit drei Geschwindigkeiten und lokal gespeicherten Ergebnissen.
- Mehrere Instrumentenklänge, freies Spielen und Aufzeichnen von Stücken; einzelne `.piano`-Dateien importieren und exportieren (bis 16 MiB pro Datei).
- Nach Titel, Komponist oder Region suchen, Favoriten speichern und lokal gespeicherte Übungen fortsetzen. Die Oberfläche unterstützt acht Sprachen.

## Installation und Build

Die signierte APK von [GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) herunterladen und auf Android 7.0 oder neuer installieren. Das Gerät kann eine Erlaubnis für die gewählte Installationsquelle verlangen.

Für den Build werden JDK 21, Android SDK 36, NDK 28.2.13676358 und CMake 3.22.1 benötigt. `./gradlew assembleDebug testDebugUnitTest lintDebug` ausführen. Details stehen in der [Entwicklungsanleitung](../../README.md#构建和测试).

## Häufige Fragen

**Sind Internet und Konto erforderlich?** Die App selbst funktioniert offline und ohne Konto. Für Download oder Teilen über andere Dienste kann Internet erforderlich sein.

**Nimmt die App über das Mikrofon auf?** Nein. Gespeichert werden Tastenereignisse und deren Zeitpunkte. Beim Deinstallieren oder Löschen der App-Daten werden lokale Werke entfernt; Backups und exportierte Kopien können separat bestehen bleiben.

**Sind alle Lieder und Klänge MIT-lizenziert?** Nein. Die MIT-Lizenz gilt für den Originalcode, soweit die Beitragenden dazu berechtigt sind. Für Noten, Liedtexte, Bearbeitungen, Samples und andere Inhalte Dritter gelten eigene Rechte. Nachweise für die weltweite Verbreitung des aktuellen Repertoires sind unvollständig; siehe [Rechteprüfung](../copyright-review.md) und [Audioquellen](../recordings.md).

Entwickler: yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [Kontakt](mailto:yihuihuiyi@gmail.com) · [MIT-Lizenz](../../LICENSE)
